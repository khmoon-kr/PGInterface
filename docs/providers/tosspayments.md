# 토스페이먼츠(TossPayments) 프로바이더 사용 설명서

`com.nebp.pginterface.v2.provider.tosspayments` 패키지는 **토스페이먼츠(TossPayments) 백엔드 REST API**를 1:1로 호출하기 위한 프로바이더 구현체입니다.  
토스페이(`TOSSPAY`), 퀵계좌이체(`QUICK_TRANSFER`), 카드·빌링 정기결제 등 결제수단 분기와 원장 금액 검증은 상위 애플리케이션에서 수행하고, 본 프로바이더는 **일반결제·취소·조회(`TossPaymentsPaymentClient`)** 와 **빌링키 발급·자동결제·삭제(`TossPaymentsBillingClient`)** 2개 클라이언트로 나뉘어 순수 API 호출·DTO 매핑·마스킹·예외 변환을 담당합니다.

- 공통 인증·예외·대사 규칙: [공통 사용 설명서](../common-usage-guide.md)
- 토스페이먼츠 공식 개발자센터: https://docs.tosspayments.com/reference

---

## 1. Spring Bean 구성 및 설정 프로퍼티

### 1.1 등록 Bean 이름 (단일 파사드 없이 역할별 2분할)
| Bean 이름 | 타입 | 역할 |
|---|---|---|
| `tossPaymentsPaymentClient` | `TossPaymentsPaymentClient` | 일반결제 승인, 결제 취소, `paymentKey`·`orderId` 단건 조회 (4개 API) |
| `tossPaymentsBillingClient` | `TossPaymentsBillingClient` | 빌링키 발급, 빌링키 자동결제 과금, 빌링키 삭제 (3개 API) |
| `tossPaymentsRestClient` | `RestClient` | 타임아웃·JSON 헤더·마스킹 로깅 인터셉터가 적용된 기반 `RestClient` (`@Qualifier("tossPaymentsRestClient")`) |

### 1.2 `application.yml` 프로퍼티 (`nebp.pg.v2.tosspayments`)
가맹점별 `secretKey`는 `application.yml`에 두지 않고 요청 시 `BasicAuth.of(secretKey)`로 전달합니다.

| 프로퍼티 키 | 기본값 | 설명 |
|---|---|---|
| `nebp.pg.v2.tosspayments.base-url` | `https://api.tosspayments.com` | 토스페이먼츠 API 기본 URL (`http`/`https` 및 호스트 필수) |
| `nebp.pg.v2.tosspayments.connect-timeout` | `5s` | TCP 연결 타임아웃 (양수 필수) |
| `nebp.pg.v2.tosspayments.read-timeout` | `60s` | HTTP 응답 읽기 타임아웃 (자동결제 최대 소요 60초 공식 권고치 반영) |

---

## 2. 지원 API 및 DTO 매핑 표 (총 7개 엔드포인트)

### 2.1 [`TossPaymentsPaymentClient`](../../src/main/java/com/nebp/pginterface/v2/provider/tosspayments/client/TossPaymentsPaymentClient.java)

| 메서드 | HTTP 메서드 & 경로 | 요청 DTO | 응답 DTO | `Idempotency-Key` | 공식 API 문서 |
|---|---|---|---|---|---|
| `confirm` | `POST /v1/payments/confirm` | `TossPaymentsConfirmRequest` | `TossPaymentsPaymentResponse` | 선택 지원 | [결제 승인](https://docs.tosspayments.com/reference#%EA%B2%B0%EC%A0%9C-%EC%8A%B9%EC%9D%B8) |
| `cancel` | `POST /v1/payments/{paymentKey}/cancel` | `TossPaymentsCancelRequest` | `TossPaymentsPaymentResponse` | 선택 지원 | [결제 취소](https://docs.tosspayments.com/reference#%EA%B2%B0%EC%A0%9C-%EC%B7%A8%EC%86%8C) |
| `getPaymentByPaymentKey` | `GET /v1/payments/{paymentKey}` | 없음 (`paymentKey` 경로) | `TossPaymentsPaymentResponse` | 미사용 | [`paymentKey`로 결제 조회](https://docs.tosspayments.com/reference#paymentkey%EB%A1%9C-%EA%B2%B0%EC%A0%9C-%EC%A1%B0%ED%9A%8C) |
| `getPaymentByOrderId` | `GET /v1/payments/orders/{orderId}` | 없음 (`orderId` 경로) | `TossPaymentsPaymentResponse` | 미사용 | [`orderId`로 결제 조회](https://docs.tosspayments.com/reference#orderid%EB%A1%9C-%EA%B2%B0%EC%A0%9C-%EC%A1%B0%ED%9A%8C) |

### 2.2 [`TossPaymentsBillingClient`](../../src/main/java/com/nebp/pginterface/v2/provider/tosspayments/client/TossPaymentsBillingClient.java)

| 메서드 | HTTP 메서드 & 경로 | 요청 DTO | 응답 DTO | `Idempotency-Key` | 공식 API 문서 |
|---|---|---|---|---|---|
| `issueBillingKey` | `POST /v1/billing/authorizations/issue` | `TossPaymentsBillingIssueRequest` | `TossPaymentsBillingIssueResponse` | 선택 지원 (오버로드) | [인증 정보(authKey)로 빌링키 발급](https://docs.tosspayments.com/reference#%EC%9D%B8%EC%A6%9D-%EC%A0%95%EB%B3%B4authkey%EB%A1%9C-%EB%B9%8C%EB%A7%81%ED%82%A4-%EB%B0%9C%EA%B8%89) |
| `chargeBilling` | `POST /v1/billing/{billingKey}` | `TossPaymentsBillingChargeRequest` | `TossPaymentsPaymentResponse` | 선택 지원 | [자동결제 승인](https://docs.tosspayments.com/reference#%EC%9E%90%EB%8F%99%EA%B2%B0%EC%A0%9C-%EC%8A%B9%EC%9D%B8) |
| `deleteBillingKey` | `DELETE /v1/billing/{billingKey}` | 없음 (`billingKey` 경로) | `TossPaymentsBillingDeleteResponse` | 미사용 | [빌링키 삭제](https://docs.tosspayments.com/reference#%EB%B9%8C%EB%A7%81%ED%82%A4-%EC%82%AD%EC%A0%9C) |

---

## 3. API별 Java 호출 예제

모든 예제에서 `storeAuth`는 스토어별 시크릿 키로 생성한 `BasicAuth.of(storeSecretKey)`를 사용합니다 (`secretKey + ":"` UTF-8 Base64 자동 인코딩).

### 3.1 단건 결제 승인 (`TossPaymentsPaymentClient#confirm`)
결제창 인증 완료 후 전달받은 `paymentKey`, `orderId`, `amount`로 승인을 확정합니다.

```java
BasicAuth storeAuth = BasicAuth.of(storeSecretKey);

TossPaymentsPaymentResponse response = tossPaymentsPaymentClient.confirm(
        storeAuth,
        new TossPaymentsConfirmRequest(paymentKey, orderId, amount),
        orderId // Idempotency-Key
);

// 상위 페이먼트 앱에서 원장 금액·상태 확인
if (!"DONE".equals(response.status()) || !Long.valueOf(expectedAmount).equals(response.totalAmount())) {
    throw new IllegalStateException("원장 결제 금액 또는 승인 상태가 일치하지 않습니다.");
}
```
- 응답 내 `easyPay()`(`TossPaymentsEasyPayInfo`), `transfer()`(`TossPaymentsTransferInfo`), `card()`(`TossPaymentsCardInfo` — 무이자·수수료 부담·매입 상태 포함), `discount()`, `receipt()`, `metadata()`, 세액(`suppliedAmount`, `vat`, `taxFreeAmount`, `taxExemptionAmount`) 필드를 바로 활용할 수 있습니다.

### 3.2 결제 취소 및 단건 조회 (`cancel`, `getPaymentByPaymentKey`, `getPaymentByOrderId`)

```java
// 1) 전액 취소: 선택 필드(cancelAmount, taxFreeAmount, currency 등) 자동 생략
TossPaymentsPaymentResponse fullCanceled = tossPaymentsPaymentClient.cancel(
        storeAuth,
        paymentKey,
        TossPaymentsCancelRequest.fullCancel("고객 요청 전액 취소"),
        cancelRequestId
);

// 2) 부분 취소 (면세 금액 등이 필요한 경우 6-인자 생성자 사용 가능)
TossPaymentsPaymentResponse partialCanceled = tossPaymentsPaymentClient.cancel(
        storeAuth,
        paymentKey,
        TossPaymentsCancelRequest.partialCancel("부분 환불", 5000L),
        cancelRequestId
);

// 3) paymentKey 또는 orderId 기반 단건 조회 (멱등 복구 및 5xx/타임아웃 대사)
TossPaymentsPaymentResponse byKey = tossPaymentsPaymentClient.getPaymentByPaymentKey(storeAuth, paymentKey);
TossPaymentsPaymentResponse byOrder = tossPaymentsPaymentClient.getPaymentByOrderId(storeAuth, orderId);
```

### 3.3 빌링키 발급 (`TossPaymentsBillingClient#issueBillingKey`)
`requestBillingAuth()` 콜백에서 받은 1회성 `authKey`와 `customerKey`로 자동결제용 `billingKey`를 발급받습니다.

```java
TossPaymentsBillingIssueResponse issued = tossPaymentsBillingClient.issueBillingKey(
        storeAuth,
        new TossPaymentsBillingIssueRequest(authKey, customerKey),
        issueRequestId // 선택: Idempotency-Key (생략 가능한 2-인자 오버로드도 제공)
);

// issued.toString()에서는 billingKey=[MASKED], cardNumber=[MASKED], bankAccountNumber=[MASKED] 로 가려집니다.
// 상위 애플리케이션에서 issued.billingKey()를 KMS/AES-GCM 암호화하여 DB에 영속화하세요.
String encryptedBillingKey = billingKeyEncryptor.encrypt(issued.billingKey());
```
- 공식 `Billing` 객체 규격에 맞춰 `mId()`, `cardCompany()`, `cardNumber()`, `card()`, 그리고 계좌 자동결제 목록인 `transfers()`(`List<TossPaymentsBillingTransferInfo>`: `bankName`, `bankCode`, `bankAccountNumber`)를 불변 리스트로 제공합니다.

### 3.4 빌링 자동결제 승인 및 빌링키 삭제 (`chargeBilling`, `deleteBillingKey`)

```java
TossPaymentsBillingChargeRequest chargeRequest = new TossPaymentsBillingChargeRequest(
        customerKey,
        15000L,
        orderId,
        "월간 정기 구독",
        customerEmail,
        customerName
); // 휴대폰·면세·과세제외·할부 개월이 필요하면 10-인자 생성자 사용

try {
    TossPaymentsPaymentResponse charged = tossPaymentsBillingClient.chargeBilling(
            storeAuth,
            plainBillingKey,
            chargeRequest,
            orderId // Idempotency-Key
    );
} catch (TossPaymentsApiException ex) {
    if (ex.matches(TossPaymentsErrorCode.INVALID_BILLING_KEY)
            || ex.matches(TossPaymentsErrorCode.DELETED_BILLING_KEY)) {
        // 상위 애플리케이션에서 해당 결제수단 상태를 INACTIVE로 전환
    }
    throw ex;
}

// 구독 해지·수단 삭제 시 빌링키 폐기 (URI·응답 로그 및 toString() 모두 [MASKED] 처리)
TossPaymentsBillingDeleteResponse deleted =
        tossPaymentsBillingClient.deleteBillingKey(storeAuth, plainBillingKey);
```

---

## 4. `TossPaymentsErrorCode` 및 예외 처리 매핑

[`TossPaymentsApiException`](../../src/main/java/com/nebp/pginterface/v2/provider/tosspayments/exception/TossPaymentsApiException.java)은 토스페이먼츠 오류 본문(`code`, `message`)을 보존하며, `ex.matches(TossPaymentsErrorCode)`로 안전하게 분기할 수 있습니다.

| 열거 상수 (`TossPaymentsErrorCode`) | 의미 | 상위 애플리케이션 권장 처리 |
|---|---|---|
| `ALREADY_PROCESSED_PAYMENT` | 이미 동일 주문/결제 키로 승인 완료됨 | `getPaymentByPaymentKey` 또는 `getPaymentByOrderId` 조회 후 멱등 복구 |
| `ALREADY_CANCELED_PAYMENT` | 이미 취소 완료된 결제 | 단건 조회로 `cancels` 이력 확인 후 멱등 완료 처리 |
| `IDEMPOTENT_REQUEST_PROCESSING` | 동일 `Idempotency-Key` 이전 요청 처리 중 (HTTP `409`) | 새 키로 바꾸지 말고 잠시 후 동일 멱등키 재조회/재요청 |
| `INVALID_IDEMPOTENCY_KEY` | 멱등키 300자 초과 등 형식 오류 (HTTP `400`) | 300자 이하 UUID 등으로 멱등키 생성 규칙 점검 |
| `PROVIDER_ERROR` | 카드사·은행·간편결제사 일시 오류 | 일시 장애 판단 및 `UNKNOWN` 대사/재시도 평가 |
| `FAILED_INTERNAL_SYSTEM_PROCESSING` | 토스페이먼츠 내부 시스템 처리 실패 | 즉시 실패 확정 금지, 단건 조회·대사 확인 |
| `FAILED_PAYMENT_INTERNAL_SYSTEM_PROCESSING` | 결제 내부 시스템 처리 미완료 | 단건 조회·대사로 승인 반영 여부 확인 |
| `COMMON_ERROR` | 일시적인 공통 시스템 오류 | 단건 조회·대사 확인 후 재시도 평가 |
| `NOT_FOUND_PAYMENT` | 존재하지 않는 결제 정보 (HTTP `404`) | 미승인 주문 또는 잘못된 키 확인 |
| `NOT_FOUND_PAYMENT_SESSION` | 결제 인증 세션 만료(10분 초과) 또는 미존재 | 사용자 재결제 인증 유도 |
| `UNAUTHORIZED_KEY` | 인증되지 않은 시크릿 키 (HTTP `401`) | 스토어 시크릿 키 설정 점검 |
| `INVALID_BILLING_KEY` | 유효하지 않은 빌링키 | 저장된 결제수단 `INACTIVE` 전환 후 재등록 안내 |
| `INVALID_BILL_KEY_REQUEST` | 유효하지 않은 빌링 인증·거래 요청 | 인증 상태 점검 및 재등록 안내 |
| `NOT_MATCHES_CUSTOMER_KEY` | 빌링키와 매핑된 `customerKey` 불일치 | 스토어 고객 식별자 매핑 점검 |
| `DELETED_BILLING_KEY` | 이미 해지·삭제된 빌링키 | 저장된 결제수단 `INACTIVE` 전환 후 재등록 안내 |
| `NOT_CANCELABLE_AMOUNT` | 취소 가능 금액 초과 또는 취소 불가 금액 | 잔액 확인 및 자체 환불 워크플로우 검토 |
| `NOT_CANCELABLE_PAYMENT` | 기한 경과 등 API 취소 불가 상태 | 자체 계좌 환불 등 대체 환불 워크플로우 전환 |

> [!TIP]
> 위 상수 외에 토스페이먼츠가 신규 에러 코드를 반환하더라도 역직렬화가 실패하지 않고 `ex.getErrorCode()`에 원시 코드 문자열이 그대로 보존됩니다. 열거 상수 매핑이 필요하면 `TossPaymentsErrorCode.fromCode(ex.getErrorCode())`를 사용할 수 있습니다.
