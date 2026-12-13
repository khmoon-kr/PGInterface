# 토스페이먼츠(TossPayments) 프로바이더 사용 설명서

`com.nebp.pginterface.v2.provider.tosspayments` 패키지는 **토스페이먼츠(TossPayments) 백엔드 REST API**를 1:1로 호출하기 위한 프로바이더 구현체입니다.  
토스페이(`TOSSPAY`), 퀵계좌이체(`QUICK_TRANSFER`), 카드·빌링 정기결제 등 결제수단 분기와 원장 금액 검증은 상위 애플리케이션에서 수행하고, 본 프로바이더는 API 호출·DTO 매핑·마스킹·예외 변환을 담당합니다.

- 공통 인증·예외·대사 규칙: [공통 사용 설명서](../common-usage-guide.md)
- 토스페이먼츠 공식 개발자센터: https://docs.tosspayments.com/reference

---

## 1. Spring Bean 구성 및 설정 프로퍼티

### 1.1 등록 Bean 이름
| Bean 이름 | 타입 | 역할 |
|---|---|---|
| `tossPaymentsClient` | `TossPaymentsClient` | 5개 토스페이먼츠 REST API 1:1 호출 클라이언트 |
| `tossPaymentsRestClient` | `RestClient` | 타임아웃·JSON 헤더·마스킹 로깅 인터셉터가 적용된 기반 `RestClient` (`@Qualifier("tossPaymentsRestClient")`) |

### 1.2 `application.yml` 프로퍼티 (`nebp.pg.v2.tosspayments`)
가맹점별 `secretKey`는 `application.yml`에 두지 않고 요청 시 `BasicAuth.of(secretKey)`로 전달합니다.

| 프로퍼티 키 | 기본값 | 설명 |
|---|---|---|
| `nebp.pg.v2.tosspayments.base-url` | `https://api.tosspayments.com` | 토스페이먼츠 API 기본 URL (`http`/`https` 필수) |
| `nebp.pg.v2.tosspayments.connect-timeout` | `5s` | TCP 연결 타임아웃 (양수 필수) |
| `nebp.pg.v2.tosspayments.read-timeout` | `20s` | HTTP 응답 읽기 타임아웃 (양수 필수) |

---

## 2. 지원 API 및 DTO 매핑 표

| 메서드 (`TossPaymentsClient`) | HTTP 메서드 & 경로 | 요청 DTO | 응답 DTO | `Idempotency-Key` | 공식 API 문서 |
|---|---|---|---|---|---|
| `confirm` | `POST /v1/payments/confirm` | `TossPaymentsConfirmRequest` | `TossPaymentsPaymentResponse` | 선택 지원 | [결제 승인](https://docs.tosspayments.com/reference#%EA%B2%B0%EC%A0%9C-%EC%8A%B9%EC%9D%B8) |
| `issueBillingKey` | `POST /v1/billing/authorizations/issue` | `TossPaymentsBillingIssueRequest` | `TossPaymentsBillingIssueResponse` | 미사용 | [인증 정보(authKey)로 빌링키 발급](https://docs.tosspayments.com/reference#%EC%9D%B8%EC%A6%9D-%EC%A0%95%EB%B3%B4authkey%EB%A1%9C-%EB%B9%8C%EB%A7%81%ED%82%A4-%EB%B0%9C%EA%B8%89) |
| `chargeBilling` | `POST /v1/billing/{billingKey}` | `TossPaymentsBillingChargeRequest` | `TossPaymentsPaymentResponse` | 선택 지원 | [자동결제 승인](https://docs.tosspayments.com/reference#%EC%9E%90%EB%8F%99%EA%B2%B0%EC%A0%9C-%EC%8A%B9%EC%9D%B8) |
| `cancel` | `POST /v1/payments/{paymentKey}/cancel` | `TossPaymentsCancelRequest` | `TossPaymentsPaymentResponse` | 선택 지원 | [결제 취소](https://docs.tosspayments.com/reference#%EA%B2%B0%EC%A0%9C-%EC%B7%A8%EC%86%8C) |
| `getPaymentByOrderId` | `GET /v1/payments/orders/{orderId}` | 없음 (`orderId` 경로) | `TossPaymentsPaymentResponse` | 미사용 | [`orderId`로 결제 조회](https://docs.tosspayments.com/reference#orderid%EB%A1%9C-%EA%B2%B0%EC%A0%9C-%EC%A1%B0%ED%9A%8C) |

---

## 3. API별 Java 호출 예제

모든 예제에서 `storeAuth`는 스토어별 시크릿 키로 생성한 `BasicAuth.of(storeSecretKey)`를 사용합니다 (`secretKey + ":"` UTF-8 Base64 자동 인코딩).

### 3.1 단건 결제 승인 (`confirm`)
결제창 인증 완료 후 전달받은 `paymentKey`, `orderId`, `amount`로 승인을 확정합니다.

```java
BasicAuth storeAuth = BasicAuth.of(storeSecretKey);

TossPaymentsPaymentResponse response = tossPaymentsClient.confirm(
        storeAuth,
        new TossPaymentsConfirmRequest(paymentKey, orderId, amount),
        orderId // Idempotency-Key
);

// 상위 페이먼트 앱에서 원장 금액·상태 확인
if (!"DONE".equals(response.status()) || !Long.valueOf(expectedAmount).equals(response.totalAmount())) {
    throw new IllegalStateException("원장 결제 금액 또는 승인 상태가 일치하지 않습니다.");
}
```
- 응답 내 `easyPay()`(`TossPaymentsEasyPayInfo`), `transfer()`(`TossPaymentsTransferInfo`), `card()`(`TossPaymentsCardInfo`) 필드는 선택 결제수단 구성에 따라 채워집니다.

### 3.2 빌링키 발급 (`issueBillingKey`)
`requestBillingAuth()` 콜백에서 받은 1회성 `authKey`와 `customerKey`로 자동결제용 `billingKey`를 발급받습니다.

```java
TossPaymentsBillingIssueResponse issued = tossPaymentsClient.issueBillingKey(
        storeAuth,
        new TossPaymentsBillingIssueRequest(authKey, customerKey)
);

// issued.toString()에서는 billingKey=[MASKED] 로 가려집니다.
// 상위 애플리케이션에서 issued.billingKey()를 KMS/AES-GCM 암호화하여 DB에 영속화하세요.
String encryptedBillingKey = billingKeyEncryptor.encrypt(issued.billingKey());
```
- `TossPaymentsBillingIssueRequest`의 `toString()`은 `authKey=[MASKED]`로, `TossPaymentsBillingIssueResponse`의 `toString()`은 `billingKey=[MASKED]`로 출력됩니다.
- `/v1/billing/authorizations/issue` 요청·응답 JSON 본문의 `authKey`, `billingKey` 값은 HTTP 로그 인터셉터에서도 `[MASKED]`로 치환됩니다.

### 3.3 빌링 자동결제 승인 (`chargeBilling`)
저장해 둔 `billingKey`를 복호화해 서버 간 정기·자동결제를 청구합니다.

```java
TossPaymentsBillingChargeRequest chargeRequest = new TossPaymentsBillingChargeRequest(
        customerKey,
        15000L,
        orderId,
        "월간 정기 구독",
        customerEmail, // 선택 (null 시 JSON 직렬화 제외)
        customerName   // 선택 (null 시 JSON 직렬화 제외)
);

try {
    TossPaymentsPaymentResponse charged = tossPaymentsClient.chargeBilling(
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
```
- `plainBillingKey`는 `PathSegmentValidator.requireSafe`로 검증되며, HTTP 요청/응답·전송 오류 로그에서 URI 경로는 항상 `/v1/billing/[MASKED]`로 마스킹됩니다.

### 3.4 결제 취소 (`cancel`)
승인 완료된 거래를 전액 또는 부분 취소합니다.

```java
// 1) 전액 취소: cancelAmount 필드를 null(NON_NULL 직렬화로 JSON 키 생략) 처리
TossPaymentsPaymentResponse fullCanceled = tossPaymentsClient.cancel(
        storeAuth,
        paymentKey,
        TossPaymentsCancelRequest.fullCancel("고객 요청 전액 취소"),
        cancelRequestId // Idempotency-Key
);

// 2) 부분 취소: 취소 금액을 명시하고 취소 이력 목록(cancels) 확인
TossPaymentsPaymentResponse partialCanceled = tossPaymentsClient.cancel(
        storeAuth,
        paymentKey,
        TossPaymentsCancelRequest.partialCancel("부분 환불", 5000L),
        cancelRequestId
);
List<TossPaymentsCancelDetail> cancelHistory = partialCanceled.cancels(); // List.copyOf 불변 리스트
```

### 3.5 주문 번호 기반 단건 조회 (`getPaymentByOrderId`)
`ALREADY_PROCESSED_PAYMENT` 멱등 복구, `5xx` 오류 또는 `TossPaymentsTransportException` 발생 시 실제 PG 승인 여부를 확인하기 위해 사용합니다.

```java
TossPaymentsPaymentResponse payment = tossPaymentsClient.getPaymentByOrderId(storeAuth, orderId);
```

---

## 4. `TossPaymentsErrorCode` 및 예외 처리 매핑

[`TossPaymentsApiException`](../../src/main/java/com/nebp/pginterface/v2/provider/tosspayments/exception/TossPaymentsApiException.java)은 토스페이먼츠 오류 본문(`code`, `message`)을 보존하며, `ex.matches(TossPaymentsErrorCode)`로 안전하게 분기할 수 있습니다.

| 열거 상수 (`TossPaymentsErrorCode`) | 의미 | 상위 애플리케이션 권장 처리 |
|---|---|---|
| `ALREADY_PROCESSED_PAYMENT` | 이미 동일 주문/결제 키로 승인 완료됨 | `getPaymentByOrderId` 조회 후 기존 승인 결과로 멱등 처리 |
| `PROVIDER_ERROR` | 카드사·은행·간편결제사 일시 오류 | 일시 장애 여부 판단 및 `UNKNOWN` 대사/재시도 평가 |
| `FAILED_INTERNAL_SYSTEM_PROCESSING` | 토스페이먼츠 내부 시스템 처리 실패 | 즉시 실패 확정 전 단건 조회·대사 확인 권장 |
| `NOT_FOUND_PAYMENT_SESSION` | 결제 인증 세션 만료(10분 초과) 또는 미존재 | 사용자 재결제 인증 유도 |
| `INVALID_BILLING_KEY` | 유효하지 않은 빌링키 | 저장된 결제수단을 `INACTIVE` 처리 후 재등록 안내 |
| `DELETED_BILLING_KEY` | 사용자/상점에 의해 해지·삭제된 빌링키 | 저장된 결제수단을 `INACTIVE` 처리 후 재등록 안내 |
| `NOT_CANCELABLE_AMOUNT` | 취소 가능 금액 초과 또는 취소 불가 금액 | 잔액 확인 및 자체 환불 워크플로우 검토 |
| `NOT_CANCELABLE_PAYMENT` | 기한 경과 등 API 취소 불가 상태 | 자체 계좌 환불 등 수동/대체 환불 워크플로우 전환 |

> [!TIP]
> 위 8개 외에 토스페이먼츠가 추가 에러 코드를 반환하더라도 역직렬화가 실패하지 않고 `ex.getErrorCode()`에 원시 코드 문자열이 그대로 보존됩니다. 열거 상수 매핑이 필요하면 `TossPaymentsErrorCode.fromCode(ex.getErrorCode())`를 사용할 수 있습니다.
