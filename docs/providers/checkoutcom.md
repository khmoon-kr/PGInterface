# 체크아웃닷컴(Checkout.com) 프로바이더 사용 설명서

`com.nebp.pginterface.v2.provider.checkoutcom` 패키지는 **체크아웃닷컴(Checkout.com) Payment Sessions(Flow) 및 Unified Payments API**를 1:1로 호출하기 위한 프로바이더 구현체입니다.  
원장 금액·상태 대조, 저장 Instrument ID(`src_...`) 및 결제 ID(`pay_...`)의 DB 영속화·암복호화는 상위 빌링 애플리케이션에서 수행하며, 본 프로바이더는 **Flow 결제 세션 생성·제출·완료(`CheckoutComSessionClient`)** 와 **Unified Payments 승인·MIT 정기결제·단건/액션 조회·수동 매입·승인 취소·환불(`CheckoutComPaymentClient`)** 2개 클라이언트로 분리되어 순수 API 호출·DTO 매핑·마스킹·예외 변환을 담당합니다.

- 공통 인증·예외·대사 규칙: [공통 사용 설명서](../common-usage-guide.md)
- Checkout.com Flow 공식 문서: https://www.checkout.com/docs/payments/accept-payments/accept-a-payment-on-your-website/get-started-with-flow
- Checkout.com Unified Payments API 공식 문서: https://www.checkout.com/docs/payments/accept-payments/accept-a-payment-using-the-payments-api

---

## 1. Spring Bean 구성 및 설정 프로퍼티

### 1.1 등록 Bean 이름 (역할별 2분할)

| Bean 이름 | 타입 | 역할 |
|---|---|---|
| `checkoutComSessionClient` | `CheckoutComSessionClient` | Flow 결제 세션 생성(`POST /payment-sessions`), 기존 세션 제출(`POST /payment-sessions/{id}/submit`), 초기 세션 없는 즉시 결제 완료(`POST /payment-sessions/complete`) (3개 API) |
| `checkoutComPaymentClient` | `CheckoutComPaymentClient` | Unified Payments 승인·저장 Instrument CIT/MIT(`POST /payments`), 단건 조회(`GET /payments/{id}`), 액션 이력 조회(`GET /payments/{id}/actions`), 수동 매입(`captures`), 승인 취소(`voids`), 환불(`refunds`) (6개 API) |
| `checkoutComRestClient` | `RestClient` | 타임아웃·JSON 미디어 타입·체크아웃닷컴 마스킹 로깅 인터셉터가 적용된 기반 `RestClient` (`@Qualifier("checkoutComRestClient")`) |

### 1.2 `application.yml` 프로퍼티 (`nebp.pg.v2.checkoutcom`)

가맹점별 시크릿 키(`sk_...`)·OAuth 액세스 토큰 및 테넌트 고유 서브도메인(`https://{prefix}.api.checkout.com`)은 설정 파일에 고정하지 않고 호출 시점에 `BearerAuth.of(secretOrAccessToken)` 및 `forEnvironment(...)` / `forSubdomain(prefix, env)` / `withBaseUrl(...)`로 동적 전달합니다. 설정이 전혀 없더라도 기본값으로 즉시 기동됩니다.

| 프로퍼티 키 | 기본값 | 설명 |
|---|---|---|
| `nebp.pg.v2.checkoutcom.base-url` | `https://api.checkout.com` | 체크아웃닷컴 운영(Live) 기본 URL |
| `nebp.pg.v2.checkoutcom.sandbox-base-url` | `https://api.sandbox.checkout.com` | 체크아웃닷컴 샌드박스(Sandbox) 기본 URL |
| `nebp.pg.v2.checkoutcom.environment` | `LIVE` | 기본 활성 엔드포인트 환경 (`LIVE` 또는 `SANDBOX`) |
| `nebp.pg.v2.checkoutcom.connect-timeout` | `5s` | TCP 연결 타임아웃 (양수 필수) |
| `nebp.pg.v2.checkoutcom.read-timeout` | `30s` | HTTP 응답 읽기 타임아웃 (양수 필수) |

---

## 2. 지원 API 및 DTO 매핑 표

### 2.1 [`CheckoutComSessionClient`](../../src/main/java/com/nebp/pginterface/v2/provider/checkoutcom/client/CheckoutComSessionClient.java)

| 메서드 | HTTP 메서드 & 경로 | 요청 DTO | 응답 DTO | 멱등 헤더 | 공식 API 문서 |
|---|---|---|---|---|---|
| `createSession` | `POST /payment-sessions` | `CheckoutComSessionCreateRequest` | `CheckoutComSessionResponse` | `Cko-Idempotency-Key` (선택) | [Request a Payment Session](https://api-reference.checkout.com/tag/flow/POST/payment-sessions) |
| `submitSession` | `POST /payment-sessions/{id}/submit` | `CheckoutComSessionSubmitRequest` | `CheckoutComSessionSubmitResponse` | `Cko-Idempotency-Key` (선택) | [Submit a modified payment session](https://www.checkout.com/docs/payments/accept-payments/accept-a-payment-on-your-website/extend-your-flow-integration/dynamically-adjust-the-payment-amount) |
| `completeSession` | `POST /payment-sessions/complete` | `CheckoutComSessionCompleteRequest` | `CheckoutComSessionSubmitResponse` | `Cko-Idempotency-Key` (선택) | [Request a Payment Session with Payment](https://api-reference.checkout.com/tag/flow/POST/payment-sessions/complete) |

### 2.2 [`CheckoutComPaymentClient`](../../src/main/java/com/nebp/pginterface/v2/provider/checkoutcom/client/CheckoutComPaymentClient.java)

| 메서드 | HTTP 메서드 & 경로 | 요청 DTO | 응답 DTO | 멱등 헤더 | 공식 API 문서 |
|---|---|---|---|---|---|
| `requestPayment` | `POST /payments` | `CheckoutComPaymentRequest` | `CheckoutComPaymentResponse` | `Cko-Idempotency-Key` (선택) | [Accept a payment using the Payments API](https://www.checkout.com/docs/payments/accept-payments/accept-a-payment-using-the-payments-api) |
| `getPayment` | `GET /payments/{id}` | 없음 | `CheckoutComPaymentResponse` | - | [Payments API Reference](https://api-reference.checkout.com/tag/payments) |
| `getPaymentActions` | `GET /payments/{id}/actions` | 없음 | `CheckoutComPaymentActionsResponse` | - | [Get payment actions](https://www.checkout.com/docs/payments/manage-payments/get-payment-actions) |
| `capturePayment` | `POST /payments/{id}/captures` | `CheckoutComCaptureRequest` | `CheckoutComActionAcceptedResponse` | `Cko-Idempotency-Key` (선택) | [Capture a payment](https://www.checkout.com/docs/payments/manage-payments/capture-a-payment) |
| `voidPayment` | `POST /payments/{id}/voids` | `CheckoutComVoidRequest` | `CheckoutComActionAcceptedResponse` | `Cko-Idempotency-Key` (선택) | [Void a payment](https://www.checkout.com/docs/payments/manage-payments/void-a-payment) |
| `refundPayment` | `POST /payments/{id}/refunds` | `CheckoutComRefundRequest` | `CheckoutComActionAcceptedResponse` | `Cko-Idempotency-Key` (선택) | [Refund a payment](https://www.checkout.com/docs/payments/manage-payments/refund-a-payment/refund-a-payment-with-a-reference) |

---

## 3. 운영/샌드박스 환경 및 가맹점별 테넌트 서브도메인(`{prefix}`) 전환 예제

체크아웃닷컴은 운영(`https://api.checkout.com`)과 샌드박스(`https://api.sandbox.checkout.com`) 기본 URL이 분리되어 있으며, 계정에 따라 고유 서브도메인(`https://{prefix}.api.checkout.com` 또는 `https://{prefix}.api.sandbox.checkout.com`)을 부여받습니다.  
멀티 스토어 환경에서는 싱글턴 클라이언트의 하부 커넥션 풀을 공유하면서 `forEnvironment(env)`, `forSubdomain(prefix, env)` 또는 `withBaseUrl(...)`로 스토어별 엔드포인트를 안전하게 전환합니다(공식 `*.api.checkout.com` / `*.api.sandbox.checkout.com` HTTPS 도메인 외 SSRF 시도 자동 차단).

### 3.1 Flow 결제 세션 생성 및 완료 후 결제 상태 조회 예제

```java
BearerAuth storeAuth = BearerAuth.of(storeSecretKey);
EndpointEnvironment env = EndpointEnvironment.ofSandbox(store.isSandbox());
CheckoutComSessionClient tenantSessionClient = StringUtils.hasText(storeSubdomainPrefix)
        ? checkoutComSessionClient.forSubdomain(storeSubdomainPrefix, env)
        : checkoutComSessionClient.forEnvironment(env);

// 1) 프런트엔드 Flow 컴포넌트 마운트용 결제 세션 생성
CheckoutComSessionCreateRequest sessionReq = new CheckoutComSessionCreateRequest(
        4500L,
        "GBP",
        new CheckoutComBillingInfo(new CheckoutComAddressInfo(null, null, null, null, null, "GB"), null),
        "https://pay.example.com/checkout/success",
        "https://pay.example.com/checkout/failure",
        "ORD-20261227-01",
        null,
        "NEBP UK Store",
        storeProcessingChannelId,
        new CheckoutComCustomerInfo(null, "buyer@example.com", "Alex Buyer", null),
        null, null, null,
        false, // 수동 매입 대기
        null,
        CheckoutComThreeDsOption.ofEnabled(true),
        null, null, null, null, "en-GB", null, null
);

CheckoutComSessionResponse session = tenantSessionClient
        .createSession(storeAuth, sessionReq, "idem-session-ord-01");
// session.id(), session.paymentSessionSecret(), session.paymentSessionToken()을 프런트엔드 Flow SDK로 전달

// 2) Flow 결제 완료 콜백(cko-payment-id) 또는 웹훅 수신 후 단건 조회
CheckoutComPaymentClient tenantPaymentClient = StringUtils.hasText(storeSubdomainPrefix)
        ? checkoutComPaymentClient.forSubdomain(storeSubdomainPrefix, env)
        : checkoutComPaymentClient.forEnvironment(env);
CheckoutComPaymentResponse payment = tenantPaymentClient.getPayment(storeAuth, ckoPaymentId);
// 상위 앱에서 payment.approved(), payment.status(), payment.amount(), payment.source().id() 검증 및 영속화
```

### 3.2 저장된 Instrument ID(`src_...`) 기반 MIT 정기 과금 및 수동 매입·환불 예제

```java
EndpointEnvironment env = EndpointEnvironment.ofSandbox(store.isSandbox());
CheckoutComPaymentClient tenantPaymentClient = checkoutComPaymentClient
        .forSubdomain(storeSubdomainPrefix, env);

// 1) 저장된 Instrument ID(src_...) + 최초 CIT 결제 ID로 MIT 정기결제 요청
CheckoutComPaymentRequest mitReq = new CheckoutComPaymentRequest(
        CheckoutComPaymentSource.ofInstrumentId(savedInstrumentId),
        null,
        4500L,
        "GBP",
        "Recurring",
        true, // merchant_initiated = true
        "ORD-SUB-20270127-01",
        null, null,
        false, // 승인 후 수동 매입
        null, null, null, null,
        initialCitPaymentId,
        storeProcessingChannelId,
        null, null, null, null, null, null, null, null
);

CheckoutComPaymentResponse authorized =
        tenantPaymentClient.requestPayment(storeAuth, mitReq, "idem-mit-20270127-01");

// 2) 수동 전액 매입 (HTTP 202 Accepted)
CheckoutComActionAcceptedResponse captureAccepted = tenantPaymentClient.capturePayment(
        storeAuth,
        authorized.id(),
        CheckoutComCaptureRequest.full("CAP-20270127-01"),
        "idem-cap-20270127-01"
);

// 3) 부분 환불 (HTTP 202 Accepted) 및 액션 이력 조회
tenantPaymentClient.refundPayment(
        storeAuth,
        authorized.id(),
        CheckoutComRefundRequest.partial(1500L, "REF-20270127-01"),
        "idem-ref-20270127-01"
);
CheckoutComPaymentActionsResponse actionHistory =
        tenantPaymentClient.getPaymentActions(storeAuth, authorized.id());
```

---

## 4. 오류 응답(`CheckoutComApiException`) 및 전송 장애 분기

- **HTTP `4xx` / `5xx` 오류 (`CheckoutComApiException`)**:
  - 체크아웃닷컴 표준 오류 본문(`request_id`, `error_type`, `error_codes`)과 응답 헤더 `Cko-Request-Id`를 모두 보존합니다.
  - `matches(CheckoutComErrorCode)`는 상위 `error_type`(예: `REQUEST_INVALID`, `PROCESSING_ERROR`, `CONFLICT`)뿐 아니라 세부 `error_codes` 배열 항목(예: `PAYMENT_SOURCE_REQUIRED`, `CARD_EXPIRED`, `VOID_NOT_ALLOWED`, `REFUND_AUTHORIZATION_DECLINED`)까지 한 번에 검사합니다.
- **타임아웃·네트워크 장애 (`CheckoutComTransportException`)**:
  - 타임아웃 시 즉시 실패 확정하지 않고 상위 애플리케이션에서 미확정(`UNKNOWN`) 상태로 적재한 뒤, 동일 `Cko-Idempotency-Key` 재시도(최소 30초 대기 권고) 또는 `getPayment` / 웹훅 기반으로 대사합니다.
- **Zero-Leak 마스킹**:
  - `CheckoutComMasking.MASKER`가 `Authorization: Bearer [MASKED]` 헤더, `payment_session_secret`, `payment_session_token`, `session_data`, `number`, `token`, `cvv`, `cryptogram` JSON 필드 및 모든 민감 요청·응답·모델 `record`의 `toString()` 출력을 마스킹합니다.
