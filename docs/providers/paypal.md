# 페이팔(PayPal — JavaScript Web SDK v6 백엔드 직연동) 프로바이더 가이드

`com.nebp.pginterface.v2.provider.paypal` 패키지는 프론트엔드 **PayPal JavaScript Web SDK v6**(`https://www.paypal.com/web-sdk/v6/core`)와 직연동하는 최신 백엔드 REST API(**OAuth 2.0 서버 토큰 & Web SDK v6 브라우저 안전 `client_token` v1**, **Orders v2**, **Payments v2**, **Payment Method Tokens / Vault v3**)를 **1:1로 호출하는 클라이언트 모듈**입니다.

- 공통 설정·인증·예외 처리 가이드: [공통 사용 설명서](../common-usage-guide.md)
- 공식 레퍼런스: [Set up JavaScript SDK v6](https://developer.paypal.com/sdk/js/set-up), [Orders v2 API](https://developer.paypal.com/api/orders/v2/), [Payments v2 API](https://developer.paypal.com/api/payments/v2/), [Payment Method Tokens v3 API](https://developer.paypal.com/api/payment-tokens/v3/)

---

## 1. 제공 Spring Bean 및 Web SDK v6 연동 아키텍처

| Spring Bean 이름 | 클래스 | 역할 |
|---|---|---|
| `payPalRestClient` | [`PayPalRestClientConfig`](../../src/main/java/com/nebp/pginterface/v2/provider/paypal/config/PayPalRestClientConfig.java) | `Prefer: return=representation` 기본 헤더, 타임아웃 및 [`PayPalMasking.MASKER`](../../src/main/java/com/nebp/pginterface/v2/provider/paypal/PayPalMasking.java)가 적용된 격리 `RestClient` |
| `payPalAuthClient` | [`PayPalAuthClient`](../../src/main/java/com/nebp/pginterface/v2/provider/paypal/client/PayPalAuthClient.java) | OAuth 2.0 서버 `access_token` 및 Web SDK v6 `createInstance({ clientToken })`용 15분 단기 브라우저 안전 `client_token` 발급 (1개 API) |
| `payPalOrderClient` | [`PayPalOrderClient`](../../src/main/java/com/nebp/pginterface/v2/provider/paypal/client/PayPalOrderClient.java) | Orders v2 주문 생성(`createOrder`), 조회(`getOrder`), JSON Patch 수정(`updateOrder`), 승인(`authorizeOrder`), 매입(`captureOrder`) (5개 API) |
| `payPalPaymentClient` | [`PayPalPaymentClient`](../../src/main/java/com/nebp/pginterface/v2/provider/paypal/client/PayPalPaymentClient.java) | Payments v2 선승인 조회·매입·재승인·승인취소(`void`), 매입 조회·환불, 환불 조회 (7개 API) |
| `payPalVaultClient` | [`PayPalVaultClient`](../../src/main/java/com/nebp/pginterface/v2/provider/paypal/client/PayPalVaultClient.java) | Vault v3 무결제 수단 저장(`VAULT_WITHOUT_PAYMENT`)용 Setup Token 생성·조회 및 영구 Payment Token 발급·단건조회·고객별 목록조회·삭제 (6개 API) |

### 핵심 프로토콜 처리 포인트
1. **Live / Sandbox URL 분리 (`EndpointEnvironment`)**:
   - 운영(Live): `https://api-m.paypal.com`
   - 샌드박스(Sandbox): `https://api-m.sandbox.paypal.com`
   - `.forEnvironment(EndpointEnvironment)`로 하부 커넥션 풀을 공유하며 스토어마다 동적 전환합니다.
2. **Web SDK v6 브라우저 안전 `client_token` 지원 (`POST /v1/oauth2/token`)**:
   - `PayPalOAuthTokenRequest.sdkClientToken(domains, targetCustomerId)`는 공식 Web SDK v6 규격(`grant_type=client_credentials&response_type=client_token&intent=sdk_init&domains[]=...`)으로 인코딩해 프론트엔드 `window.paypal.createInstance({ clientToken })`에 전달할 단기 토큰을 발급합니다.
3. **`Prefer: return=representation` 기본 적용**:
   - 페이팔 v2 쓰기 API(`capture`, `authorize`, `refund`)가 최소 필드(`id`, `status`)만 반환하지 않고 수수료 내역(`seller_receivable_breakdown` / `seller_payable_breakdown`)을 포함한 전체 리소스를 반환하도록 기본 헤더를 구성합니다.
4. **세부 이슈 코드(`details[0].issue`) 및 `debug_id` 보존**:
   - 페이팔은 대부분의 결제 거절을 HTTP `422 UNPROCESSABLE_ENTITY`로 반환하고 실제 원인을 `details[0].issue`(예: `INSTRUMENT_DECLINED`, `ORDER_ALREADY_CAPTURED`)에 담습니다. [`PayPalApiException`](../../src/main/java/com/nebp/pginterface/v2/provider/paypal/exception/PayPalApiException.java)은 `getErrorCode()`에 세부 `issue`를 우선 매핑하고 `getDebugId()`로 기술지원 추적용 `debug_id`를 보존합니다.

---

## 2. `application.yml` 설정 (`nebp.pg.v2.paypal`)

스토어별 `Client ID` / `Client Secret` 및 액세스 토큰은 설정 파일에 고정하지 않습니다.

```yaml
nebp:
  pg:
    v2:
      paypal:
        base-url: https://api-m.paypal.com
        sandbox-base-url: https://api-m.sandbox.paypal.com
        environment: LIVE # 또는 SANDBOX
        prefer-representation: return=representation
        connect-timeout: 5s
        read-timeout: 30s
```

---

## 3. 지원 엔드포인트 1:1 매핑 요약 (총 19개 API)

### 3.1 OAuth 2.0 인증 & Web SDK v6 초기화 (`PayPalAuthClient` — 1개 API)

| 메서드 | HTTP / 경로 | 인증 / 형식 | 요청 DTO → 응답 DTO |
|---|---|---|---|
| `issueToken` | `POST /v1/oauth2/token` | `BasicAuth` / Form | `PayPalOAuthTokenRequest` → `PayPalOAuthTokenResponse` |

### 3.2 체크아웃 주문 · Card Fields · Vault 정기과금 (`PayPalOrderClient` — 5개 API)

| 메서드 | HTTP / 경로 | 멱등 헤더 | 요청 DTO → 응답 DTO |
|---|---|---|---|
| `createOrder` | `POST /v2/checkout/orders` | `PayPal-Request-Id` | `PayPalOrderCreateRequest` → `PayPalOrderResponse` |
| `getOrder` | `GET /v2/checkout/orders/{id}` | - | `(orderId)` → `PayPalOrderResponse` |
| `updateOrder` | `PATCH /v2/checkout/orders/{id}` | - | `PayPalOrderUpdateRequest` → `void` (`204`) |
| `authorizeOrder` | `POST /v2/checkout/orders/{id}/authorize` | `PayPal-Request-Id` | `PayPalOrderActionRequest`(선택) → `PayPalOrderResponse` |
| `captureOrder` | `POST /v2/checkout/orders/{id}/capture` | `PayPal-Request-Id` | `PayPalOrderActionRequest`(선택) → `PayPalOrderResponse` |

### 3.3 사후 매입 · 승인취소 · 환불 (`PayPalPaymentClient` — 7개 API)

| 메서드 | HTTP / 경로 | 멱등 헤더 | 요청 DTO → 응답 DTO |
|---|---|---|---|
| `getAuthorization` | `GET /v2/payments/authorizations/{id}` | - | `(authorizationId)` → `PayPalAuthorizationResponse` |
| `captureAuthorization` | `POST /v2/payments/authorizations/{id}/capture` | `PayPal-Request-Id` | `PayPalAuthorizationCaptureRequest` → `PayPalCaptureResponse` |
| `reauthorizeAuthorization` | `POST /v2/payments/authorizations/{id}/reauthorize` | `PayPal-Request-Id` | `PayPalReauthorizeRequest` → `PayPalAuthorizationResponse` |
| `voidAuthorization` | `POST /v2/payments/authorizations/{id}/void` | `PayPal-Request-Id` | `(authorizationId)` → `void` (`204`) |
| `getCapture` | `GET /v2/payments/captures/{id}` | - | `(captureId)` → `PayPalCaptureResponse` |
| `refundCapture` | `POST /v2/payments/captures/{id}/refund` | `PayPal-Request-Id` | `PayPalRefundRequest` → `PayPalRefundResponse` |
| `getRefund` | `GET /v2/payments/refunds/{id}` | - | `(refundId)` → `PayPalRefundResponse` |

### 3.4 Web SDK v6 무결제 수단 저장 & 정기결제 토큰 (`PayPalVaultClient` — 6개 API)

| 메서드 | HTTP / 경로 | 멱등 헤더 | 요청 DTO → 응답 DTO |
|---|---|---|---|
| `createSetupToken` | `POST /v3/vault/setup-tokens` | `PayPal-Request-Id` | `PayPalSetupTokenCreateRequest` → `PayPalSetupTokenResponse` |
| `getSetupToken` | `GET /v3/vault/setup-tokens/{id}` | - | `(setupTokenId)` → `PayPalSetupTokenResponse` |
| `createPaymentToken` | `POST /v3/vault/payment-tokens` | `PayPal-Request-Id` | `PayPalPaymentTokenCreateRequest` → `PayPalPaymentTokenResponse` |
| `getPaymentToken` | `GET /v3/vault/payment-tokens/{id}` | - | `(paymentTokenId)` → `PayPalPaymentTokenResponse` |
| `listCustomerPaymentTokens` | `GET /v3/vault/payment-tokens?customer_id={id}` | - | `(customerId)` → `PayPalCustomerPaymentTokensResponse` |
| `deletePaymentToken` | `DELETE /v3/vault/payment-tokens/{id}` | - | `(paymentTokenId)` → `void` (`204`) |

---

## 4. Web SDK v6 연동 백엔드 호출 코드 예제

### 4.1 Web SDK v6 초기화(`clientToken`) → 주문 생성(`{ orderId }`) → 매입(`onApprove`)

```java
EndpointEnvironment env = EndpointEnvironment.ofSandbox(store.isSandbox());
BasicAuth appCredentials = PayPalAuth.clientCredentials(store.clientId(), store.clientSecret());

// 1) 프론트엔드 window.paypal.createInstance({ clientToken }) 초기화용 브라우저 안전 토큰 발급
PayPalOAuthTokenResponse sdkClientToken = payPalAuthClient
        .forEnvironment(env)
        .issueToken(appCredentials, PayPalOAuthTokenRequest.sdkClientToken(List.of("pay.example.com"), null));

// 2) 백엔드 API 호출용 서버 access_token 발급 (상위 애플리케이션에서 expires_in 기준 캐싱 권장)
PayPalOAuthTokenResponse serverToken = payPalAuthClient
        .forEnvironment(env)
        .issueToken(appCredentials, PayPalOAuthTokenRequest.serverAccessToken());
HttpAuth bearer = PayPalAuth.bearer(serverToken.accessToken());

// 3) Web SDK v6 createOrder() 콜백 대응: 주문 생성 후 프론트엔드에 { "orderId": order.id() } 반환
PayPalOrderClient orderClient = payPalOrderClient.forEnvironment(env);
PayPalOrderResponse order = orderClient.createOrder(
        bearer,
        PayPalOrderCreateRequest.ofCapture(
                List.of(PayPalPurchaseUnit.of("default", merchantOrderId, "USD", "25.00")),
                null
        ),
        merchantOrderId + "-create"
);

// 4) Web SDK v6 onApprove({ orderId }) 콜백 대응: 주문 최종 매입 확정
try {
    PayPalOrderResponse captured = orderClient.captureOrder(
            bearer,
            order.id(),
            PayPalOrderActionRequest.empty(),
            merchantOrderId + "-capture"
    );
    // 상위 애플리케이션에서 captured.status() == "COMPLETED" 및 매입 금액 대조
} catch (PayPalApiException ex) {
    if (ex.matches(PayPalErrorCode.INSTRUMENT_DECLINED)) {
        // 구매자 결제수단 한도 초과/발급사 거절 → 프론트엔드 결제수단 재선택 유도 (동일 수단 재시도 금지)
    } else if (ex.matches(PayPalErrorCode.ORDER_ALREADY_CAPTURED)) {
        PayPalOrderResponse existing = orderClient.getOrder(bearer, order.id());
        // 기존 매입 내역으로 멱등 복구
    } else if (ex.is5xxServerError()) {
        // 미확정(UNKNOWN) 적재 후 getOrder 조회 대사 (ex.getDebugId() 로깅)
    }
} catch (PayPalTransportException ex) {
    // 타임아웃 시 즉시 실패 확정 금지 → UNKNOWN 적재 후 getOrder로 최종 상태 확인
}
```

### 4.2 Web SDK v6 무결제 수단 저장(`VAULT_WITHOUT_PAYMENT`) 및 서버 주도 정기과금(MIT)

```java
PayPalVaultClient vaultClient = payPalVaultClient.forEnvironment(env);

// 1) Web SDK v6 createPayPalSavePaymentSession 시작 시 Setup Token 생성 → { "setupToken": setup.id() } 반환
PayPalSetupTokenResponse setup = vaultClient.createSetupToken(bearer, setupRequest, "setup-" + memberId);

// 2) 구매자 동의 후 onApprove({ vaultSetupToken })에서 영구 Payment Token 교환 (DB 암호화 저장, 브라우저 반환 금지)
PayPalPaymentTokenResponse permanentToken = vaultClient.createPaymentToken(
        bearer,
        PayPalPaymentTokenCreateRequest.fromSetupToken(approvedSetupTokenId, null),
        "vault-" + approvedSetupTokenId
);

// 3) 이후 정기결제 회차 과금: 저장된 vault_id + PayPal-Request-Id(필수)로 즉시 CAPTURE 주문 생성
PayPalWalletSourceInfo vaultedPayPal = new PayPalWalletSourceInfo(
        permanentToken.id(), null, null, null, null, null, null, null, null, null, null, null);
PayPalOrderResponse recurringCharged = payPalOrderClient.forEnvironment(env).createOrder(
        bearer,
        PayPalOrderCreateRequest.ofCapture(
                List.of(PayPalPurchaseUnit.of("default", billingInvoiceId, "USD", "19.99")),
                PayPalPaymentSource.ofPayPal(vaultedPayPal)
        ),
        billingInvoiceId
);
```

---

## 5. 보안 및 Zero-Leak 마스킹 정책

| 구분 | 마스킹 대상 항목 |
|---|---|
| HTTP 헤더 | `Authorization` (`Basic [MASKED]`, `Bearer [MASKED]`), `PayPal-Auth-Assertion` (`[MASKED]`) |
| URI 경로 | `/v3/vault/payment-tokens/{paymentTokenId}` → `/v3/vault/payment-tokens/[MASKED]` |
| JSON / Form / 자유 텍스트 | `access_token`, `refresh_token`, `id_token`, `nonce`, `vault_id`, `number`, `security_code`, `cryptogram`, `email_address`, `phone_number`, `national_number`, `iban` |
| `record.toString()` | `PayPalOAuthTokenResponse`, `PayPalPaymentTokenResponse`, `PayPalVaultTokenItem`, `PayPalWalletSourceInfo`, `PayPalCardSourceInfo`, `PayPalTokenSourceInfo`, `PayPalCustomerInfo`, `PayPalPayerInfo` |
