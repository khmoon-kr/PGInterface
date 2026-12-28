# PGInterface 공통 사용 설명서

`PGInterface`(`com.nebp.pginterface.v2`)는 페이먼트·배치·어드민 애플리케이션이 외부 PG REST API를 안전하고 일관되게 호출할 수 있도록 설계된 **순수 1:1 PG API 클라이언트 SDK**입니다.  
이 문서는 특정 PG사(토스페이먼츠 등)에 종속되지 않는 **공통 연동 방식, 동적 인증, 예외·대사 처리, 보안 마스킹 및 테스트 방법**을 안내합니다.

- 토스페이먼츠 상세 API 사용법: [토스페이먼츠 프로바이더 가이드](./providers/tosspayments.md)
- 새로운 PG 프로바이더 추가 방법: [신규 PG 프로바이더 확장 가이드](./provider-extension-guide.md)
- 라이브러리 개발·코드 리뷰 규칙: [AGENTS.md](../AGENTS.md)

---

## 1. 아키텍처 및 책임 경계

서비스 계층 구조에서 `PGInterface`와 상위 애플리케이션의 역할은 명확히 분리되어 있습니다.

```text
[페이먼트 / 배치 / 어드민 애플리케이션]  ← 비즈니스 조율, 원장 검증, 결제수단 DB 저장·암복호화, 재시도·대사
                 │
                 ▼
[PGInterface (v2.core + v2.provider.*)]   ← 1:1 PG API 호출, 동적 인증 헤더, DTO 직렬화, 마스킹 로깅, 예외 변환
                 │
                 ▼
[외부 PG사 REST API]                      ← TossPayments, MavewayPay 등
```

| 책임 영역 | 상위 애플리케이션 (페이먼트·배치·어드민) | `PGInterface` 라이브러리 |
|---|---|---|
| 원장 금액·상태 검증 | 주문 기대 금액과 PG 응답 `totalAmount`·`status` 대조 | 수행하지 않음(원시 응답 DTO 그대로 반환) |
| 빌링키 영속화·암호화 | DB 저장 및 KMS/AES-GCM 암복호화 관리 | 저장소 없음(요청 시 전달받은 평문 키를 전달만 수행) |
| 복합 결제 시나리오 조율 | 결제수단 분기, 빌링키 발급 직후 초회 과금 등 조율 | 공식 REST 엔드포인트와 **1:1 메서드**만 제공 |
| HTTP 통신·인증 | 스토어별 인증 정보(`BasicAuth`·`BearerAuth`) 조회 후 전달 | `RestClientFactory`로 커넥션 풀 공유 및 요청 단위 헤더 주입 |
| 보안·로깅 | 애플리케이션 감사 로그 관리 | 헤더·URI·JSON 본문·예외 메시지/원인 **자동 마스킹** |
| 오류·장애 판단 | 비즈니스 예외 변환, 멱등 조회, 수단 비활성화, 배치 대사 | HTTP `4xx`/`5xx` → `ExternalApiException`, 전송 장애 → `ExternalTransportException` |

---

## 2. 호스트 애플리케이션 연동 및 설정

### 2.1 라이브러리 적용 및 Spring Bean 스캔
`PGInterface`는 `AutoConfiguration`이나 `application.yml`을 내장하지 않는 순수 `java-library`입니다.

1. 애플리케이션의 `@SpringBootApplication` 컴포넌트 스캔 범위에 `com.nebp.pginterface`가 포함되어 있으면 별도 설정 없이 모든 프로바이더 `*Config` 및 `*Client` Bean이 등록됩니다.
2. 스캔 범위를 제한하는 프로젝트라면 필요한 프로바이더의 설정과 클라이언트만 선택적으로 `@Import`할 수 있습니다.

```java
@SpringBootApplication
@Import({
        TossPaymentsRestClientConfig.class,
        TossPaymentsPaymentClient.class,
        TossPaymentsBillingClient.class
})
public class PaymentApplication {
}
```

> [!NOTE]
> `core` 패키지의 `RestClientFactory`, `RestClientSupport`, `BasicAuth`, `BearerAuth`, `HeaderAuth`, `PathSegmentValidator`, `ActionUriValidator`, `SensitiveDataMasker`는 순수 정적 유틸/모델 클래스이므로 별도 Spring Bean으로 등록되지 않습니다.

### 2.2 공통 `application.yml` 설정 (`nebp.pg.v2.<pg>`)
멀티 스토어 환경에서는 가맹점마다 API 인증 키가 다르므로 **`secretKey`나 액세스 토큰을 `application.yml`에 고정하지 않습니다.** 설정 파일에는 PG별 공통 엔드포인트 URL, 기본 활성 환경(`LIVE` / `SANDBOX`)과 네트워크 타임아웃만 정의합니다.

```yaml
nebp:
  pg:
    v2:
      tosspayments:
        base-url: https://api.tosspayments.com
        connect-timeout: 5s
        read-timeout: 60s
      naverpay:
        base-url: https://pay.paygate.naver.com
        sandbox-base-url: https://dev-pay.paygate.naver.com
        environment: LIVE # 또는 SANDBOX
        partner-prefix: naverpay-partner
        connect-timeout: 5s
        read-timeout: 60s
      paypal:
        base-url: https://api-m.paypal.com
        sandbox-base-url: https://api-m.sandbox.paypal.com
        environment: LIVE # 또는 SANDBOX
        connect-timeout: 5s
        read-timeout: 30s
      worldpayaccess:
        base-url: https://access.worldpay.com
        sandbox-base-url: https://try.access.worldpay.com
        environment: LIVE # 또는 SANDBOX
        connect-timeout: 5s
        read-timeout: 30s
      worldpaywpg:
        base-url: https://secure.worldpay.com
        sandbox-base-url: https://secure-test.worldpay.com
        environment: LIVE # 또는 SANDBOX
      checkoutcom:
        base-url: https://api.checkout.com
        sandbox-base-url: https://api.sandbox.checkout.com
        environment: LIVE # 또는 SANDBOX
```

- 모든 프로퍼티 클래스(`*Properties`)는 `@DefaultValue` 기본값을 제공하므로 `application.yml` 항목을 생략해도 기본 설정으로 정상 기동됩니다.
- `base-url` 및 `sandbox-base-url`은 반드시 `http` 또는 `https` 스킴과 유효한 호스트를 모두 포함해야 하며(`RestClientOptions.validateBaseUrl`), `connect-timeout`과 `read-timeout`은 모두 `0`보다 큰 양수(`> 0`)여야 합니다.

### 2.3 운영(Live) / 샌드박스(Sandbox) 엔드포인트 URL 분리 및 동적 전환 (`EndpointEnvironment`)
PG사마다 운영과 테스트(샌드박스) 환경을 구분하는 방식이 두 가지로 나뉩니다.

| PG 프로바이더 | 운영(Live) URL | 샌드박스(Sandbox) URL | 환경 구분 방식 |
|---|---|---|---|
| **Naver Pay** | `https://pay.paygate.naver.com` | `https://dev-pay.paygate.naver.com` | **URL 분리** (`environment` 프로퍼티 또는 `.forEnvironment(...)` / `.forPartner(...)`) |
| **PayPal (Web SDK v6)** | `https://api-m.paypal.com` | `https://api-m.sandbox.paypal.com` | **URL 분리** (`environment` 프로퍼티 또는 `.forEnvironment(...)`) |
| **Worldpay Access** | `https://access.worldpay.com` | `https://try.access.worldpay.com` | **URL 분리** (`environment` 프로퍼티 또는 `.forEnvironment(...)`) |
| **Worldpay WPG** | `https://secure.worldpay.com` | `https://secure-test.worldpay.com` | **URL 분리** (`environment` 프로퍼티 또는 `.forEnvironment(...)`) |
| **Checkout.com** | `https://api.checkout.com` (`{prefix}.api.checkout.com`) | `https://api.sandbox.checkout.com` (`{prefix}.api.sandbox.checkout.com`) | **URL 분리** (`environment` 프로퍼티 또는 `.forEnvironment(...)` / `.forSubdomain(...)`) |
| **TossPayments** | `https://api.tosspayments.com` | `https://api.tosspayments.com` | 단일 URL (`test_` / `live_` 시크릿 키로 구분) |
| **Omise** | `https://api.omise.co` | `https://api.omise.co` | 단일 URL (`skey_test_` / `skey_live_` 키로 구분) |
| **Stripe** | `https://api.stripe.com` | `https://api.stripe.com` | 단일 URL (`sk_test_` / `sk_live_` 키로 구분) |

동일한 애플리케이션 인스턴스에서 스토어별로 운영 스토어와 샌드박스 테스트 스토어가 혼재하는 경우, 하부 커넥션 풀과 로깅 인터셉터를 그대로 공유하는 불변 뷰 메서드 `forEnvironment(EndpointEnvironment)`로 요청마다 대상 URL을 안전하게 전환합니다([`EndpointEnvironment`](../src/main/java/com/nebp/pginterface/v2/core/http/EndpointEnvironment.java)).

```java
EndpointEnvironment env = EndpointEnvironment.ofSandbox(store.isSandbox());

// 0) Naver Pay: SANDBOX → https://dev-pay.paygate.naver.com / LIVE → https://pay.paygate.naver.com
NaverPayApplyResponse npayRes = naverPayPaymentClient
        .forEnvironment(env)
        .applyPayment(naverPayAuth, NaverPayApplyRequest.of(paymentId), orderId);

// 1) Worldpay Access: SANDBOX → https://try.access.worldpay.com / LIVE → https://access.worldpay.com
WorldpayAccessPaymentResponse wpRes = worldpayAccessPaymentClient
        .forEnvironment(env)
        .createPayment(storeAuth, wpRequest);

// 2) Worldpay WPG: SANDBOX → https://secure-test.worldpay.com / LIVE → https://secure.worldpay.com
WorldpayWpgPaymentResponse wpgRes = worldpayWpgPaymentClient
        .forEnvironment(env)
        .authorize(wpgAuth, wpgRequest, orderId);

// 3) Checkout.com: 기본 도메인 또는 가맹점 고유 서브도메인 + 환경 동시 지정
CheckoutComPaymentResponse ckoRes = checkoutComPaymentClient
        .forSubdomain(store.subdomainPrefix(), env)
        .requestPayment(ckoAuth, ckoRequest, idempotencyKey);
```

### 2.4 PG별 `RestClient` 격리 원칙
- `PGInterface`는 전역 `RestClientCustomizer` Bean을 등록하지 않으므로 호스트 앱의 다른 `RestClient` / `WebClient` 설정에 영향을 주지 않습니다.
- 각 프로바이더는 기본 Spring Bean 이름(`<pg>RestClient`, `<pg>*Client`, 예: `tossPaymentsRestClient`, `tossPaymentsPaymentClient`, `tossPaymentsBillingClient`)을 사용하며, 여러 PG가 동시에 등록되더라도 `@Qualifier("<pg>RestClient")`로 정확히 구분 주입됩니다.
- 프로바이더 패키지(`v2.provider.<pgA>`) 간 상호 참조도 `PgArchitectureTest`로 차단되어 완전한 격리가 보장됩니다.

---

## 3. 멀티 스토어 동적 인증 (`HttpAuth`)

[`HttpAuth`](../src/main/java/com/nebp/pginterface/v2/core/http/HttpAuth.java)는 요청 단위로 인증 헤더를 동적 설정하는 확장 가능한 전략 인터페이스입니다. 기본 구현으로 [`BasicAuth`](../src/main/java/com/nebp/pginterface/v2/core/http/BasicAuth.java), [`BearerAuth`](../src/main/java/com/nebp/pginterface/v2/core/http/BearerAuth.java), [`HeaderAuth`](../src/main/java/com/nebp/pginterface/v2/core/http/HeaderAuth.java)를 제공하며, 신규 PG 전용 인증 전략을 직접 구현하거나 `andThen(...)`으로 여러 헤더 인증을 조합할 수 있습니다.

### 3.1 인증 객체 생성 방법

```java
// 1) 시크릿 키를 username으로 두고 password는 빈 문자열로 보내는 Basic 인증 (예: 토스페이먼츠, Omise)
BasicAuth secretOnlyAuth = BasicAuth.of(storeSecretKey);

// 2) username과 password 쌍을 모두 사용하는 Basic 인증 (예: Worldpay Access / WPG)
BasicAuth pairAuth = BasicAuth.of(merchantUsername, merchantPassword);

// 3) OAuth2 / JWT 액세스 토큰 기반 Bearer 인증 (예: Checkout.com)
BearerAuth bearerAuth = BearerAuth.of(storeAccessToken);

// 4) 임의 헤더 또는 커스텀 Authorization 스킴 인증 및 다중 헤더 조합
HeaderAuth apiKeyAuth = HeaderAuth.of("X-Api-Key", storeApiKey);
HttpAuth combined = apiKeyAuth.andThen(HeaderAuth.ofAuthorizationScheme("CustomScheme", token));
```

### 3.2 Fail-Fast 입력값 검증 및 `toString()` 차단
- **`BasicAuth`**: `username`이 `null`/공백이거나, 콜론(`:`), 공백 문자, ISO 제어 문자(개행 `\r`, `\n` 등)를 포함하면 HTTP 호출 전에 즉시 `IllegalArgumentException`을 발생시킵니다. `password`가 `null`이면 빈 문자열(`""`)로 정규화하고 제어 문자 포함 여부를 검증합니다.
- **`BearerAuth`**: `token`이 `null`/공백이거나 공백 문자·ISO 제어 문자를 포함하면 즉시 `IllegalArgumentException`을 발생시킵니다.
- **`HeaderAuth`**: `headerName` 및 스킴의 공백·콜론·제어문자, 헤더 값 및 자격 증명의 빈 값·제어문자를 차단합니다.
- **로그 안전성**: 세 레코드 모두 `toString()`이 오버라이드되어 있어 로그나 디버그 출력 시 자격 증명이 평문으로 노출되지 않습니다.
  - `BasicAuth.toString()` → `"BasicAuth[username=[MASKED], password=[MASKED]]"`
  - `BearerAuth.toString()` → `"BearerAuth[token=[MASKED]]"`
  - `HeaderAuth.toString()` → `"HeaderAuth[headerName=<name>, headerValue=[MASKED]]"`

---

## 4. 공통 예외 처리 및 결제 정합성(대사) 가이드

모든 프로바이더 클라이언트의 예외는 코어 계층의 [`ExternalApiException`](../src/main/java/com/nebp/pginterface/v2/core/exception/ExternalApiException.java) 또는 [`ExternalTransportException`](../src/main/java/com/nebp/pginterface/v2/core/exception/ExternalTransportException.java)을 상속합니다.

```text
RuntimeException
 ├── ExternalApiException          (HTTP 4xx / 5xx 응답 수신)
 │    └── TossPaymentsApiException
 └── ExternalTransportException    (타임아웃·네트워크 단절 등 응답 미수신)
      └── TossPaymentsTransportException
```

### 4.1 응답/예외별 권장 분기 표

| 결과 유형 | 예외/상태 | PG 반영 가능성 | 상위 애플리케이션 권장 처리 |
|---|---|---|---|
| **정상 응답 (`2xx`)** | DTO 반환 | 확정 응답 수신 | 원장 기대 금액·주문번호·상태(`DONE` 등) 대조 후 거래 확정 |
| **HTTP `4xx` 오류** | `ExternalApiException` (`is4xxClientError() == true`) | 일반적으로 거절/오류 (단, 이미 처리된 결제 코드는 예외) | 프로바이더 에러 코드 확인 후 비즈니스 예외 매핑, 중복 처리 코드(`ALREADY_PROCESSED_*`)면 단건 조회로 멱등 복구, 무효 빌링키 코드는 결제수단 `INACTIVE` 전환 |
| **HTTP `5xx` 오류** | `ExternalApiException` (`is5xxServerError() == true`) | **불확실 (PG 내부 처리 후 응답 실패 가능)** | **즉시 실패 확정 금지.** 거래 상태를 `UNKNOWN`으로 적재하고 PG 단건 조회 API 또는 배치 대사로 최종 상태 확인 |
| **전송/타임아웃 장애** | `ExternalTransportException` | **불확실 (PG 도달·승인 완료 가능)** | **즉시 실패 확정 금지.** `getOperation()` 확인 후 `UNKNOWN` 적재 및 단건 조회·대사 대상으로 전환 |

### 4.2 공통 예외 처리 코드 패턴

상위 공통 결제 서비스나 배치 대사기에서는 프로바이더별 예외뿐 아니라 공통 부모 예외인 `ExternalApiException` / `ExternalTransportException`으로도 일관된 분기 처리가 가능합니다.

```java
try {
    // 1. 각 프로바이더 클라이언트 호출 (예: tossPaymentsPaymentClient.confirm(...))
    TossPaymentsPaymentResponse response = tossPaymentsPaymentClient.confirm(
            BasicAuth.of(storeSecretKey),
            new TossPaymentsConfirmRequest(paymentKey, orderId, expectedAmount),
            orderId
    );
    // 2. 상위 애플리케이션에서 원장 금액·상태 검증 수행
    verifyLedgerAndComplete(orderId, expectedAmount, response.totalAmount(), response.status());
} catch (ExternalApiException ex) {
    // 필요 시 특정 PG 예외로 다운캐스팅 또는 matches(...) 헬퍼로 세부 에러 코드 분기
    if (ex.is5xxServerError()) {
        markUnknownForReconciliation(orderId, ex.getHttpStatus().value(), ex.getErrorCode());
    } else if (ex.is4xxClientError()) {
        handleClientRejection(orderId, ex.getErrorCode(), ex.getErrorMessage());
    }
} catch (ExternalTransportException ex) {
    // ex.getMessage()는 민감 경로(/v1/billing/[MASKED] 등)가 이미 마스킹되어 안전하게 로깅 가능
    log.warn("PG 전송 장애 발생 operation={} orderId={} msg={}", ex.getOperation(), orderId, ex.getMessage());
    markUnknownForReconciliation(orderId, null, "TRANSPORT_" + ex.getOperation());
}
```

---

## 5. 코어 HTTP · 보안 유틸리티 상세 (`v2.core`)

### 5.1 [`RestClientFactory`](../src/main/java/com/nebp/pginterface/v2/core/http/RestClientFactory.java), [`RestClientOptions`](../src/main/java/com/nebp/pginterface/v2/core/http/RestClientOptions.java) & [`RestClientSupport`](../src/main/java/com/nebp/pginterface/v2/core/http/RestClientSupport.java)
- **기반 클라이언트 생성 (`createClient` / `createJsonClient`)**:
  - `JdkClientHttpRequestFactory`(Java `HttpClient` 기반 `connectTimeout` + `readTimeout`)를 구성하고, `@RestClientTest`용 `RestClientCustomizer`를 먼저 적용한 뒤 `.baseUrl(...)`, 미디어 타입(`application/json`, `RestClientOptions.xml(...)`, `RestClientOptions.formUrlEncoded(...)` 등), 공통 기본 헤더(`withDefaultHeaders`, 예: `WP-Api-Version`, `Omise-Version`, `Stripe-Version`), [`RestClientLoggingInterceptor`](../src/main/java/com/nebp/pginterface/v2/core/http/RestClientLoggingInterceptor.java)(INFO 레벨 가드·로그 본문 `16_384`자 상한 절단)를 설정합니다.
- **동적 인증·Base URL 클라이언트 파생 (`withAuth` / `withBasicAuth` / `withBearerAuth`)**:
  - 기반 `RestClient`의 `.mutate().defaultHeaders(auth::apply).build()`를 사용하므로 매 요청마다 새 TCP 커넥션 풀이나 로깅 인터셉터를 만들지 않고 하부 리소스를 안전하게 공유하며, `withAuth(baseClient, auth, baseUrlOverride)`로 가맹점별 서브도메인 Base URL을 요청 단위로 오버라이드할 수 있습니다.
- **공통 호출·오류 헬퍼 (`RestClientSupport`)**:
  - `execute` / `executeVoid`: `RestClientException`을 공급사 전송 예외로 일괄 변환합니다.
  - `applyHeaderIfHasText`: 공백·`null` 값은 생략하고 CRLF·ISO 제어문자가 포함된 헤더 값은 즉시 차단합니다.
  - `readBodyBytes` / `extractMaskedErrorText`: 오류 응답 본문을 안전하게 읽어 공급사 마스킹 정책으로 정화합니다.

### 5.2 [`PathSegmentValidator`](../src/main/java/com/nebp/pginterface/v2/core/support/PathSegmentValidator.java) & [`ActionUriValidator`](../src/main/java/com/nebp/pginterface/v2/core/support/ActionUriValidator.java)
- **단일 경로 변수 검증 (`PathSegmentValidator`)**: URI 경로 세그먼트(`paymentKey`, `billingKey`, `orderId` 등)를 템플릿에 삽입하기 전에 `PathSegmentValidator.requireSafe(value, "fieldName")`를 호출해 `null`/공백, `/`, `\`, `..`, 공백 문자, ISO 제어 문자 포함 여부를 차단합니다.
- **HATEOAS 액션 링크 검증 (`ActionUriValidator`)**: 응답의 `_links.*.href` / `_actions.*.href`처럼 암호화 토큰이 퍼센트 인코딩되어 포함된 전체 URL을 저장해 두었다가 그대로 호출하는 PG(예: Worldpay Access)는 `ActionUriValidator.requireSameOrigin(...)` 또는 `requireAllowedUri(...)`로 동일 Origin·허용 HTTPS 다중 레이블 도메인 및 세그먼트 단위 점 탐색(`.`,`..`,`%2e`)을 검증한 뒤, 반드시 **`RestClient.uri(URI)`** 오버로드로 전송해 이중 인코딩(`%3D` → `%253D`)과 SSRF·인증 헤더 유출을 방지합니다.

### 5.3 [`SensitiveDataMasker`](../src/main/java/com/nebp/pginterface/v2/core/support/SensitiveDataMasker.java) (불변 정책 기반 4대 누출 차단)
코어는 특정 PG의 URI 패턴을 내장하지 않으며, 공급사가 `SensitiveDataMasker.standard()`에 `withUriPattern(...)`, `withSensitiveHeaders(...)`, `withSensitiveFields(...)`를 추가해 로깅 인터셉터·오류 파서·전송 예외에 일관 주입합니다.

1. **HTTP 헤더**: `Authorization` 헤더는 인증 스킴만 보존하고 값을 가리며(`Basic [MASKED]`, `Bearer [MASKED]`, 그 외 `[MASKED]`), `Cookie`, `Set-Cookie`, `X-Api-Key` 및 추가 등록 민감 헤더는 값 전체를 `[MASKED]`로 치환합니다.
2. **URI 경로·쿼리**: 공급사가 등록한 정규식 규칙(예: 토스페이먼츠 `TossPaymentsMasking.MASKER`의 `/v1/billing/{billingKey}` → `/v1/billing/[MASKED]`) 및 민감 쿼리 파라미터(`?client_secret=...` 등)가 요청/응답·전송 오류 로그와 `ExternalTransportException` 메시지에 동일하게 적용됩니다.
3. **JSON·XML·Form-UrlEncoded 본문**: `billingKey`, `secretKey`, `clientKey`, `authKey`, `accessToken`, `refreshToken`, `cardNumber`, `cvc`, `cvv`, `securityCode`, `cardPassword`, `accountNumber`, `account_number`, `client_secret`, `clientSecret`, `payment_session_secret`, `payment_session_token` 등 JSON 필드, XML 태그 및 Form-UrlEncoded 브래킷 파라미터(원문 `[...]` 및 URL 인코딩 `%5B...%5D`, `card[number]` 포함) 값을 `[MASKED]`로 치환합니다.
4. **자유 텍스트 및 원인 예외 트리(`cause`·`suppressed`)**: `ExternalTransportException` 생성자에서 지정된 마스커로 `maskFreeText(...)`를 적용하며, `sanitizeCause(...)`가 `cause`와 `suppressed` 예외 트리 전체를 재귀 검사해 한 곳이라도 민감 패턴이 포함되어 있으면 원인 예외를 제거(`null`)해 스택트레이스 유출을 차단합니다.

---

## 6. 호스트 애플리케이션 테스트 작성 가이드

### 6.1 비즈니스 서비스 단위 테스트 (클라이언트 Mocking)
상위 애플리케이션의 결제 서비스 단위 테스트에서는 `TossPaymentsPaymentClient` 등 프로바이더 클라이언트를 `@Mock` / `@MockitoBean`으로 대체하여 원장 검증·예외 분기·대사 적재 로직을 검증합니다.

```java
@ExtendWith(MockitoExtension.class)
class PaymentConfirmServiceTest {

    @Mock
    private TossPaymentsPaymentClient tossPaymentsPaymentClient;

    @Test
    void marksTransactionUnknownWhenTransportExceptionOccurs() {
        when(tossPaymentsPaymentClient.confirm(any(), any(), anyString()))
                .thenThrow(new TossPaymentsTransportException("confirm", "Read timed out", null));

        // 상위 서비스가 실패(FAILED)가 아닌 미확정(UNKNOWN) 상태로 저장하는지 검증
    }
}
```

### 6.2 HTTP 계약/통합 슬라이스 테스트 (`@RestClientTest`)
프로바이더 클라이언트 호출부 및 설정 프로퍼티 바인딩을 검증할 때는 `@RestClientTest`와 `MockRestServiceServer`를 함께 사용할 수 있습니다.

```java
@RestClientTest(TossPaymentsPaymentClient.class)
@Import(TossPaymentsRestClientConfig.class)
@ExtendWith(OutputCaptureExtension.class)
class TossPaymentsIntegrationSliceTest {

    @Autowired
    private TossPaymentsPaymentClient client;

    @Autowired
    private MockRestServiceServer server;
}
```
- `OutputCaptureExtension`으로 캡처한 로그(`CapturedOutput`)에 스토어 시크릿 키, Base64 인코딩 토큰, 평문 `billingKey`가 포함되지 않는지 함께 검증하는 것을 권장합니다.
