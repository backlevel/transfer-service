package com.transfer.dto.response;

import com.transfer.port.in.TransferUseCase;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "이체 결과 응답")
public record TransferResponse(
        @Schema(description = "송신자 거래내역") TransactionResponse senderTransaction,
        @Schema(description = "수신자 거래내역") TransactionResponse receiverTransaction,
        @Schema(description = "부과된 수수료") BigDecimal fee
) {
    public static TransferResponse from(TransferUseCase.TransferResult result) {
        return new TransferResponse(
                TransactionResponse.from(result.senderTransaction()),
                TransactionResponse.from(result.receiverTransaction()),
                result.fee()
        );
    }
}
