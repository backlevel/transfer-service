# 💸 Transfer Service

계좌 간 송금 시스템 — Spring Boot 멀티모듈 + JPA + Docker

---

## 📐 아키텍처

### 멀티모듈 구조 (Hexagonal Architecture)

```
transfer-service/
├── domain/          # 핵심 비즈니스 로직, 도메인 엔티티, Repository 인터페이스
├── application/     # UseCase 인터페이스(Port), Service 구현체
├── infrastructure/  # JPA 어댑터, DB 설정
└── api/             # Spring MVC 컨트롤러, DTO, 예외 처리, 진입점
```

### 의존성 방향

```
api → application → domain ← infrastructure
```

- **domain**: 외부 의존성 없음. 순수 비즈니스 규칙만 보유
- **application**: domain의 Repository 인터페이스에만 의존 (DIP 적용)
- **infrastructure**: domain 인터페이스를 JPA로 구현 (어댑터 패턴)
- **api**: 웹 레이어, 조립 지점

---

## 🗄️ 테이블 설계

### accounts

| 컬럼           | 타입            | 설명              |
|----------------|-----------------|-------------------|
| id             | BIGINT (PK)     | 자동 증가         |
| account_number | VARCHAR(20)     | 계좌번호 (UNIQUE) |
| owner_name     | VARCHAR(50)     | 예금주명          |
| balance        | DECIMAL(19,2)   | 현재 잔액         |
| created_at     | DATETIME        | 생성일시          |
| deleted_at     | DATETIME (NULL) | 삭제일시 (소프트 삭제) |

### transactions

| 컬럼                  | 타입           | 설명                                         |
|-----------------------|----------------|----------------------------------------------|
| id                    | BIGINT (PK)    | 자동 증가                                    |
| account_id            | BIGINT         | 계좌 ID (FK 없음, 성능상 의도적 비정규화)    |
| type                  | VARCHAR(20)    | DEPOSIT / WITHDRAWAL / TRANSFER_OUT / TRANSFER_IN |
| amount                | DECIMAL(19,2)  | 거래 금액                                    |
| fee                   | DECIMAL(19,2)  | 수수료 (이체 시 1%)                          |
| balance_after         | DECIMAL(19,2)  | 거래 후 잔액                                 |
| counterpart_account_id| BIGINT (NULL)  | 이체 상대 계좌 ID                            |
| description           | VARCHAR(255)   | 적요                                         |
| created_at            | DATETIME       | 거래일시                                     |

---

## 🚀 실행 방법

### 사전 요구사항
- Docker Desktop 설치

### Docker Compose로 실행

```bash
# 1. 저장소 클론
git clone <repository-url>
cd transfer-service

# 2. 실행 (최초 빌드 포함)
docker compose up --build -d

# 3. 로그 확인
docker compose logs -f app

# 4. 종료
docker compose down
```

앱 기동 확인: http://localhost:8080/swagger-ui.html

---

## 📋 API 명세

Swagger UI: http://localhost:8080/swagger-ui.html

### 1. 계좌 등록

```
POST /api/v1/accounts
```

**Request Body**
```json
{
  "ownerName": "홍길동",
  "accountNumber": "1234567890",   // 선택 (미입력 시 자동 생성)
  "initialBalance": 100000          // 선택 (기본값: 0)
}
```

**Response (201)**
```json
{
  "success": true,
  "data": {
    "id": 1,
    "accountNumber": "1234567890",
    "ownerName": "홍길동",
    "balance": 100000,
    "createdAt": "2024-03-18T10:00:00"
  }
}
```

---

### 2. 계좌 삭제

```
DELETE /api/v1/accounts/{accountNumber}
```

---

### 3. 계좌 조회

```
GET /api/v1/accounts/{accountNumber}
```

---

### 4. 입금

```
POST /api/v1/transfers/deposit
```

```json
{
  "accountNumber": "1234567890",
  "amount": 50000,
  "description": "용돈 입금"
}
```

---

### 5. 출금

```
POST /api/v1/transfers/withdraw
```

```json
{
  "accountNumber": "1234567890",
  "amount": 30000,
  "description": "ATM 출금"
}
```

> ⚠️ 일 출금 한도: **1,000,000원**

---

### 6. 이체

```
POST /api/v1/transfers/transfer
```

```json
{
  "fromAccountNumber": "1234567890",
  "toAccountNumber": "0987654321",
  "amount": 100000,
  "description": "월세 송금"
}
```

> ⚠️ 수수료 **1%** 별도 부과 / 일 이체 한도: **3,000,000원**

**Response**
```json
{
  "success": true,
  "data": {
    "senderTransaction": { "balanceAfter": 898000, "fee": 1000, ... },
    "receiverTransaction": { "balanceAfter": 1100000, ... },
    "fee": 1000.00
  }
}
```

---

### 7. 거래내역 조회

```
GET /api/v1/transactions?accountNumber={accountNumber}&page=0&size=20
```

---

## 🧪 테스트 실행

```bash
# 전체 테스트 (H2 인메모리 DB 사용)
./gradlew test

# 특정 모듈만
./gradlew :domain:test
./gradlew :application:test
./gradlew :api:test
```

### 테스트 구성

| 구분 | 위치 | 내용 |
|------|------|------|
| 도메인 단위 테스트 | `domain/.../AccountTest` | Account 엔티티 비즈니스 로직 |
| UseCase 단위 테스트 | `application/.../AccountServiceTest` | 계좌 서비스 Mockito |
| UseCase 단위 테스트 | `application/.../TransferServiceTest` | 입출금/이체/한도 검증 |
| 통합 테스트 | `api/.../TransferIntegrationTest` | E2E 흐름, 예외 케이스 |
| 동시성 테스트 | `api/.../ConcurrencyTest` | 비관적 락, 데드락 방지 |

---

## 🔒 동시성 처리

### 비관적 락 (Pessimistic Write Lock)

출금/이체 시 `SELECT ... FOR UPDATE` 적용:
```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("SELECT a FROM Account a WHERE a.id = :id")
Optional<Account> findByIdWithLock(@Param("id") Long id);
```

### 데드락 방지

이체 시 두 계좌 락 획득 순서를 **계좌번호 사전순**으로 고정:
```java
if (fromAccountNumber.compareTo(toAccountNumber) < 0) {
    fromAccount = lock(fromAccountNumber);
    toAccount   = lock(toAccountNumber);
} else {
    toAccount   = lock(toAccountNumber);
    fromAccount = lock(fromAccountNumber);
}
```

---

## 📦 외부 라이브러리 목록

| 라이브러리 | 목적 |
|------------|------|
| `springdoc-openapi-starter-webmvc-ui:2.3.0` | Swagger UI 자동 생성으로 API 명세 제공 |
| `Lombok` | 보일러플레이트 코드 제거 |
| `Mockito` (spring-boot-starter-test 포함) | 단위 테스트 Mock 처리 |
| `H2 Database` | 테스트 환경 인메모리 DB |

---

## 💡 설계 결정 사항

### 소프트 삭제 (Soft Delete)
계좌 삭제 시 `deleted_at` 컬럼에 시각을 기록. 거래내역 보존 및 복구 가능성 확보.

### Transaction 분리 저장
이체 1건당 송신자/수신자 각각 Transaction 레코드 생성. 각 계좌의 거래내역 독립 조회 지원.

### Repository 인터페이스 분리
`domain`에 Repository 인터페이스 정의, `infrastructure`에서 JPA로 구현.
DB 기술 변경 시 infrastructure 모듈만 교체하면 domain/application 코드 무수정.

### 일 한도 체크
당일 00:00~23:59:59 구간 집계 쿼리로 실시간 합산. 애플리케이션 레벨에서 처리.
