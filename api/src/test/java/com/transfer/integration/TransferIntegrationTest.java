package com.transfer.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.transfer.dto.request.CreateAccountRequest;
import com.transfer.dto.request.DepositRequest;
import com.transfer.dto.request.TransferRequest;
import com.transfer.dto.request.WithdrawRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@Transactional
class TransferIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private static final String ACC_A = "INTEG-A001";
    private static final String ACC_B = "INTEG-B002";

    @Test
    @Order(1)
    @DisplayName("통합: 계좌 등록 → 입금 → 출금 → 이체 → 거래내역 조회")
    void fullFlow() throws Exception {
        // 1. 계좌 A 등록
        mockMvc.perform(post("/api/v1/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateAccountRequest("홍길동", ACC_A, new BigDecimal("1000000")))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accountNumber").value(ACC_A));

        // 2. 계좌 B 등록
        mockMvc.perform(post("/api/v1/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateAccountRequest("김철수", ACC_B, new BigDecimal("500000")))))
                .andExpect(status().isCreated());

        // 3. 계좌 A 입금 200,000원
        mockMvc.perform(post("/api/v1/transfers/deposit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new DepositRequest(ACC_A, new BigDecimal("200000"), "용돈 입금"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.balanceAfter").value(1200000));

        // 4. 계좌 A 출금 100,000원
        mockMvc.perform(post("/api/v1/transfers/withdraw")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new WithdrawRequest(ACC_A, new BigDecimal("100000"), "ATM 출금"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.balanceAfter").value(1100000));

        // 5. A → B 이체 100,000원 (수수료 1% = 1,000원)
        mockMvc.perform(post("/api/v1/transfers/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new TransferRequest(ACC_A, ACC_B, new BigDecimal("100000"), "월세 송금"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fee").value(1000.00))
                .andExpect(jsonPath("$.data.senderTransaction.balanceAfter").value(999000.00));

        // 6. 거래내역 조회 (최신순, 계좌 A: 입금1 + 출금1 + 이체1 = 3건)
        mockMvc.perform(get("/api/v1/transactions")
                        .param("accountNumber", ACC_A)
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(3))
                .andExpect(jsonPath("$.data.content[0].type").value("TRANSFER_OUT"));
    }

    @Test
    @Order(2)
    @DisplayName("통합: 출금 한도 초과 시 422 반환")
    void withdraw_dailyLimitExceeded_returns422() throws Exception {
        mockMvc.perform(post("/api/v1/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateAccountRequest("한도테스터", "LIMIT-001", new BigDecimal("5000000")))))
                .andExpect(status().isCreated());

        // 900,000원 출금 성공
        mockMvc.perform(post("/api/v1/transfers/withdraw")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new WithdrawRequest("LIMIT-001", new BigDecimal("900000"), null))))
                .andExpect(status().isOk());

        // 추가 200,000원 → 한도 초과
        mockMvc.perform(post("/api/v1/transfers/withdraw")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new WithdrawRequest("LIMIT-001", new BigDecimal("200000"), null))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value(containsString("일일 출금 한도")));
    }

    @Test
    @Order(3)
    @DisplayName("통합: 잔액 부족 이체 시 422 반환")
    void transfer_insufficientBalance_returns422() throws Exception {
        mockMvc.perform(post("/api/v1/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateAccountRequest("빈털터리", "POOR-001", new BigDecimal("100")))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateAccountRequest("수취자", "RICH-001", BigDecimal.ZERO))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/transfers/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new TransferRequest("POOR-001", "RICH-001", new BigDecimal("10000"), null))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(containsString("잔액이 부족")));
    }

    @Test
    @Order(4)
    @DisplayName("통합: 계좌 삭제 후 거래 시도 시 404 반환")
    void deletedAccount_transaction_returns404() throws Exception {
        mockMvc.perform(post("/api/v1/accounts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateAccountRequest("삭제예정", "DEL-001", new BigDecimal("100000")))))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/v1/accounts/DEL-001"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/transfers/deposit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new DepositRequest("DEL-001", new BigDecimal("1000"), null))))
                .andExpect(status().isNotFound());
    }
}
