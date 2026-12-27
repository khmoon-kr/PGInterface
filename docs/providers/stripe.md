# 스트라이프(Stripe) 프로바이더 사용 설명서

`com.nebp.pginterface.v2.provider.stripe` 패키지는 **스트라이프(Stripe) 최신 GA REST API (`Stripe-Version: 2026-12-16.endive`)** 기반 **PaymentIntents·환불(`StripePaymentIntentClient`)** 및 **SetupIntents·고객·결제수단 관리(`StripePaymentMethodClient`)** 를 1:1로 호출하기 위한 프로바이더 구현체입니다.  
원장 금액·상태 대조, 고객(`cus_...`)·결제수단(`pm_...`)·인텐트(`pi_...` / `seti_...`) 식별자의 DB 영속화 및 대사 판단은 상위 빌링 애플리케이션에서 수행합니다.

- 공통 인증·예외·대사 규칙: [공통 사용 설명서](../common-usage-guide.md)
- Stripe PaymentIntents API 공식 문서: https://docs.stripe.com/api/payment_intents
- Stripe Refunds API 공식 문서: https://docs.stripe.com/api/refunds
- Stripe SetupIntents / Customers / PaymentMethods 공식 문서: https://docs.stripe.com/api/setup_intents · https://docs.stripe.com/api/customers · https://docs.stripe.com/api/payment_methods

---

## 1. Spring Bean 구성 및 설정 프로퍼티

### 1.1 등록 Bean 이름 (역할별 2분할)

| Bean 이름 | 타입 | 역할 |
|---|---|---|
| `stripePaymentIntentClient` | `StripePaymentIntentClient` | PaymentIntent 생성(Payment Element·CIT 즉시 승인·수단 저장·오프세션 MIT 과금), 승인 확정(`confirm`), 전액·부분 수동 매입(`capture`), 미매입·미완료 취소(`cancel`), 단건 조회 및 환불 생성·조회 (7개 API) |
| `stripePaymentMethodClient` | `StripePaymentMethodClient` | 비과금 수단 등록 SetupIntent 생성·조회, 빌링 고객 생성·조회, 저장 PaymentMethod 단건 조회·고객 연결(`attach`)·고객 영구 분리(`detach`) (7개 API) |
| `stripeRestClient` | `RestClient` | 타임아웃, `application/x-www-form-urlencoded; charset=UTF-8` 요청 / `application/json` 응답, `Stripe-Version: 2026-12-16.endive` 고정 버전 헤더 및 마스킹 로깅 인터셉터가 격리 구성된 기반 `RestClient` (`@Qualifier("stripeRestClient")`) |

### 1.2 프로토콜 및 동적 인증 (`BearerAuth` & Connect `Stripe-Account`)

- **외부 불변 `record` → 내부 중첩 브래킷 Form-UrlEncoded 변환**:
  - 외부 호출 계약은 모두 불변 Java `record` DTO(`Stripe*Request` / `Stripe*Response`)를 유지하며, 클라이언트 내부 인코더가 스트라이프 규격의 중첩 브래킷 폼 파라미터(`automatic_payment_methods[enabled]=true`, `payment_method_options[card][request_three_d_secure]=any`, `invoice_settings[default_payment_method]=pm_...`, `metadata[order_id]=...`)로 변환해 전송합니다.
- **멀티 스토어 인증 및 Connect 위임**:
  - 일반 가맹점 스토어: `BearerAuth.of(storeSecretKey)` (`sk_live_...` / `sk_test_...`)
  - Stripe Connect 하위 가맹점 위임: `BearerAuth.of(platformSecretKey).andThen(HeaderAuth.of("Stripe-Account", connectedAccountId))`

### 1.3 `application.yml` 프로퍼티 (`nebp.pg.v2.stripe`)

스토어별 시크릿 키(`sk_...`)나 Connect 계정 식별자(`acct_...`)는 설정 파일에 고정하지 않습니다. 설정이 전혀 없더라도 기본값으로 즉시 기동됩니다.

| 프로퍼티 키 | 기본값 | 설명 |
|---|---|---|
| `nebp.pg.v2.stripe.base-url` | `https://api.stripe.com` | 스트라이프 공식 REST API 기본 URL |
| `nebp.pg.v2.stripe.api-version` | `2026-12-16.endive` | 모든 요청에 전송할 `Stripe-Version` 최신 GA API 버전 헤더 값 |
| `nebp.pg.v2.stripe.connect-timeout` | `5s` | TCP 연결 타임아웃 (양수 필수) |
| `nebp.pg.v2.stripe.read-timeout` | `30s` | HTTP 응답 읽기 타임아웃 (양수 필수) |

---

## 2. 지원 API 및 DTO 매핑 표

### 2.1 [`StripePaymentIntentClient`](../../src/main/java/com/nebp/pginterface/v2/provider/stripe/client/StripePaymentIntentClient.java)

모든 `POST` 메서드는 선택 인자 `idempotencyKey`가 비어 있지 않을 때 `Idempotency-Key` 헤더를 전송합니다.

| 메서드 | HTTP 메서드 & 경로 | 요청 DTO | 응답 DTO | 공식 API 문서 |
|---|---|---|---|---|
| `createPaymentIntent` | `POST /v1/payment_intents` | `StripePaymentIntentCreateRequest` | `StripePaymentIntentResponse` | [Create a PaymentIntent](https://docs.stripe.com/api/payment_intents/create) |
| `confirmPaymentIntent` | `POST /v1/payment_intents/{id}/confirm` | `StripePaymentIntentConfirmRequest` | `StripePaymentIntentResponse` | [Confirm a PaymentIntent](https://docs.stripe.com/api/payment_intents/confirm) |
| `capturePaymentIntent` | `POST /v1/payment_intents/{id}/capture` | `StripePaymentIntentCaptureRequest` | `StripePaymentIntentResponse` | [Capture a PaymentIntent](https://docs.stripe.com/api/payment_intents/capture) |
| `cancelPaymentIntent` | `POST /v1/payment_intents/{id}/cancel` | `StripePaymentIntentCancelRequest` | `StripePaymentIntentResponse` | [Cancel a PaymentIntent](https://docs.stripe.com/api/payment_intents/cancel) |
| `getPaymentIntent` | `GET /v1/payment_intents/{id}` | 없음 | `StripePaymentIntentResponse` | [Retrieve a PaymentIntent](https://docs.stripe.com/api/payment_intents/retrieve) |
| `createRefund` | `POST /v1/refunds` | `StripeRefundCreateRequest` | `StripeRefundResponse` | [Create a refund](https://docs.stripe.com/api/refunds/create) |
| `getRefund` | `GET /v1/refunds/{id}` | 없음 | `StripeRefundResponse` | [Retrieve a refund](https://docs.stripe.com/api/refunds/retrieve) |

### 2.2 [`StripePaymentMethodClient`](../../src/main/java/com/nebp/pginterface/v2/provider/stripe/client/StripePaymentMethodClient.java)

| 메서드 | HTTP 메서드 & 경로 | 요청 DTO | 응답 DTO | 공식 API 문서 |
|---|---|---|---|---|
| `createSetupIntent` | `POST /v1/setup_intents` | `StripeSetupIntentCreateRequest` | `StripeSetupIntentResponse` | [Create a SetupIntent](https://docs.stripe.com/api/setup_intents/create) |
| `getSetupIntent` | `GET /v1/setup_intents/{id}` | 없음 | `StripeSetupIntentResponse` | [Retrieve a SetupIntent](https://docs.stripe.com/api/setup_intents/retrieve) |
| `createCustomer` | `POST /v1/customers` | `StripeCustomerCreateRequest` | `StripeCustomerResponse` | [Create a customer](https://docs.stripe.com/api/customers/create) |
| `getCustomer` | `GET /v1/customers/{id}` | 없음 | `StripeCustomerResponse` | [Retrieve a customer](https://docs.stripe.com/api/customers/retrieve) |
| `getPaymentMethod` | `GET /v1/payment_methods/{id}` | 없음 | `StripePaymentMethodResponse` | [Retrieve a PaymentMethod](https://docs.stripe.com/api/payment_methods/retrieve) |
| `attachPaymentMethod` | `POST /v1/payment_methods/{id}/attach` | `StripePaymentMethodAttachRequest` | `StripePaymentMethodResponse` | [Attach a PaymentMethod](https://docs.stripe.com/api/payment_methods/attach) |
| `detachPaymentMethod` | `POST /v1/payment_methods/{id}/detach` | 없음 | `StripePaymentMethodResponse` | [Detach a PaymentMethod](https://docs.stripe.com/api/payment_methods/detach) |

---

## 3. 주요 호출 예제

### 3.1 온라인 결제(Payment Element / CIT) + 수단 저장 및 3DS / 수동 매입 예제

```java
HttpAuth storeAuth = BearerAuth.of(storeStripeSecretKey);
// Connect 하위 스토어 위임 시:
// HttpAuth storeAuth = BearerAuth.of(platformSecretKey)
//         .andThen(HeaderAuth.of("Stripe-Account", connectedAccountId));

// 1) Payment Element용 PaymentIntent 생성 (향후 정기 과금용 off_session 저장 포함)
StripePaymentIntentResponse intent = stripePaymentIntentClient.createPaymentIntent(
        storeAuth,
        StripePaymentIntentCreateRequest.ofAutomatic(
                2500L, // USD 25.00 (센트 단위)
                "usd",
                customerId,
                "off_session",
                Map.of("order_id", "ORD-20261227-001")
        ),
        "idem-ord-20261227-001"
);
// 프론트엔드 Stripe.js로 intent.clientSecret() 전달 (toString() 및 HTTP 로그에서는 자동 [MASKED])

// 2) 수동 매입(capture_method = "manual")으로 승인된 requires_capture 인텐트 매입
StripePaymentIntentResponse verified = stripePaymentIntentClient.getPaymentIntent(storeAuth, intent.id());
if ("requires_capture".equals(verified.status())) {
    StripePaymentIntentResponse captured = stripePaymentIntentClient.capturePaymentIntent(
            storeAuth,
            verified.id(),
            StripePaymentIntentCaptureRequest.full(),
            "idem-cap-20261227-001"
    );
}
```

### 3.2 SetupIntent 기반 비과금 카드 등록 및 오프세션(MIT) 정기 과금·수단 분리 예제

```java
// 1) 빌링 고객 생성 후 SetupIntent로 오프세션 결제수단 등록
StripeCustomerResponse customer = stripePaymentMethodClient.createCustomer(
        storeAuth,
        StripeCustomerCreateRequest.of("member@example.com", "Store Member", null, Map.of("member_id", "M-101")),
        "idem-cus-m101"
);
StripeSetupIntentResponse setupIntent = stripePaymentMethodClient.createSetupIntent(
        storeAuth,
        StripeSetupIntentCreateRequest.forOffSessionCustomer(customer.id(), Map.of("member_id", "M-101")),
        "idem-seti-m101"
);
// 프론트엔드 Stripe.js confirmSetup 완료 후 setupIntent.paymentMethod() ("pm_...") 획득·영속화

// 2) 저장된 고객(cus_...) + 결제수단(pm_...)으로 오프세션 정기 과금(confirm=true, off_session=true)
StripePaymentIntentResponse mitResult = stripePaymentIntentClient.createPaymentIntent(
        storeAuth,
        StripePaymentIntentCreateRequest.ofOffSessionMit(
                2500L, "usd", customer.id(), savedPaymentMethodId, Map.of("subscription_cycle", "2027-01")
        ),
        "idem-mit-202701-m101"
);

// 3) 결제수단 해지 시 고객으로부터 영구 분리
StripePaymentMethodResponse detached = stripePaymentMethodClient.detachPaymentMethod(
        storeAuth, savedPaymentMethodId, "idem-detach-" + savedPaymentMethodId
);
```

---

## 4. 오류 응답(`StripeApiException`) 및 전송 장애 분기

- **HTTP `4xx` / `5xx` 오류 (`StripeApiException`)**:
  - 스트라이프 오류 본문(`{ "error": { ... } }`)의 `code`(예: `card_declined`, `authentication_required`, `payment_intent_unexpected_state`), `type`(`card_error`, `invalid_request_error`, `idempotency_error`), 카드 발급사 세부 거절 코드 `decline_code`(예: `insufficient_funds`), `param`, `doc_url`, 응답 헤더 `Request-Id`(`getRequestId()`) 및 실패 인텐트 요약(`getErrorDetail().paymentIntent()`)을 보존합니다.
  - `apiEx.matches(StripeErrorCode.INSUFFICIENT_FUNDS)`는 상위 `errorCode`뿐 아니라 `decline_code`와도 대소문자 무관 매칭을 지원합니다.
  - 오프세션 MIT 과금 중 `apiEx.matches(StripeErrorCode.AUTHENTICATION_REQUIRED)` 발생 시 상위 애플리케이션은 `apiEx.getErrorDetail().paymentIntent().id()`를 조회해 고객 온세션 3DS 재인증 플로우로 전환할 수 있습니다.
- **타임아웃·네트워크 장애 (`StripeTransportException`)**:
  - 타임아웃 발생 시 즉시 실패 확정하지 않고 미확정(`UNKNOWN`)으로 적재한 뒤, `getPaymentIntent` 조회 또는 동일 `Idempotency-Key` 재호출로 안전하게 대사합니다.
- **Zero-Leak 마스킹**:
  - `StripeMasking.MASKER`가 `Authorization: Bearer [MASKED]` 헤더, JSON 응답·오류 본문의 `"client_secret"`(오류 중첩 `StripeEmbeddedIntentInfo`에서는 아예 역직렬화 제외), 중첩 브래킷 폼 파라미터(`...[number]`, `...[cvc]`, `...[account_number]`, `...[routing_number]`, `...[iban]`), 자유 텍스트의 `sk_*`/`rk_*` → `sk_[MASKED]`/`rk_[MASKED]` 및 `pi_*_secret_*`/`seti_*_secret_*` → `pi_[MASKED]`/`seti_[MASKED]`, 그리고 `StripePaymentIntentResponse` / `StripeSetupIntentResponse`의 `toString()` 출력을 모두 마스킹합니다.
