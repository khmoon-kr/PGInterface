# pg-interface — 백엔드 PG API 연동 클라이언트 SDK

**Java 17** 및 **Spring Boot 3.3.13** 기반의 **순수 1:1 PG API 클라이언트 SDK 라이브러리**(`com.nebp.pginterface.v2`)입니다.  
PG 도메인에 독립적인 공통 HTTP·인증·보안·예외 코어(`core`) 위에 개별 PG 공급사 모듈(`provider.<pg>`)을 확장하는 구조로 설계되어 있습니다.

```text
[페이먼트 / 배치 / 어드민 애플리케이션]  ← 원장 검증, 결제수단 DB 저장·암복호화, PG/액션 조율, 대사 판단
                 │
                 ▼
[PGInterface (v2.core + v2.provider.*)]   ← 1:1 PG API 호출, 동적 인증 헤더, 마스킹 로깅, API/전송 예외
                 │
                 ▼
[외부 PG사 REST/XML/Form API]             ← TossPayments, Naver Pay, PayPal, Worldpay Access, Worldpay WPG, Checkout.com, Omise, Stripe
```

- **HTTP 클라이언트 단일화**: **Spring `RestClient` 전용**(`RestTemplate`, `WebClient`, `FeignClient` 미사용)
- **순수 라이브러리 패키징**: `bootJar` 비활성화, `AutoConfiguration` 및 `src/main/resources/application.yml` 미포함
- **호스트 앱 비침투 격리**: 전역 `RestClientCustomizer`를 등록하지 않고 PG별 격리된 `RestClient`를 구성하며, 멀티 스토어 인증 키(`BasicAuth`, `BearerAuth`, `HeaderAuth`)와 선택적 Base URL 오버라이드를 요청 단위로 동적 주입
- **Zero-Leak 마스킹**: 인증·민감 헤더(`Basic [MASKED]`, `Bearer [MASKED]`, `Cookie`/`X-Api-Key`/`X-Naver-Client-Secret`/`PayPal-Auth-Assertion` 등), 공급사별 민감 URI 패턴·쿼리 파라미터, JSON·XML·Form-UrlEncoded 민감 필드(`client_secret`, `access_token`, `vault_id`, `recurrentId`, 브래킷 카드 정보 등), DTO `toString()`, 전송 예외 및 원인 예외 트리(`cause`·`suppressed`) 마스킹 보장

---

## 문서 가이드 (사용 설명서)

| 문서 | 대상 독자 | 주요 내용 |
|---|---|---|
| [**공통 사용 설명서**](./docs/common-usage-guide.md) | 페이먼트·배치·어드민 앱 개발자 | 책임 경계, Spring 연동 및 `application.yml`, 멀티 스토어 `HttpAuth`(`BasicAuth`·`BearerAuth`·`HeaderAuth`), `ExternalApiException`·`ExternalTransportException` 기반 대사 분기, `RestClientFactory`·`RestClientSupport`·보안 마스킹·테스트 가이드 |
| [**토스페이먼츠 프로바이더 가이드**](./docs/providers/tosspayments.md) | 토스페이먼츠 연동 개발자 | `TossPaymentsPaymentClient` · `TossPaymentsBillingClient` 2분할 Bean·프로퍼티(`read-timeout: 60s`), 7개 API 상세 매핑, 호출 예제, `TossPaymentsErrorCode` 대응 표 |
| [**네이버페이 프로바이더 가이드**](./docs/providers/naverpay.md) | 네이버페이 연동 개발자 | `NaverPayPaymentClient`(단건 예약·승인 v2.2·취소·내역 v2.3·현금영수증·거래완료) · `NaverPayRecurrentClient`(자동결제 등록·해지·목록·과금 v3) 2분할, Live/Sandbox URL 분리, `NaverPayAuth`, `read-timeout: 60s` |
| [**페이팔 프로바이더 가이드 (Web SDK v6)**](./docs/providers/paypal.md) | PayPal 직연동 개발자 | `PayPalAuthClient`(OAuth2 서버 토큰 & Web SDK v6 `client_token`) · `PayPalOrderClient`(Orders v2) · `PayPalPaymentClient`(Payments v2 매입·취소·환불) · `PayPalVaultClient`(Vault v3 수단 저장·정기결제) 4분할, Live/Sandbox URL 분리 |
| [**월드페이 엑세스 프로바이더 가이드**](./docs/providers/worldpay-access.md) | Worldpay Access 연동 개발자 | `WP-Api-Version: 2024-06-01`, `WorldpayAccessPaymentClient` · `WorldpayAccessManagementClient` 2분할, Integrated 3DS(DDC·Challenge) 및 HATEOAS `_links`/`_actions` 원문 `URI` 호출 예제 |
| [**월드페이 WPG 프로바이더 가이드**](./docs/providers/worldpay-wpg.md) | Worldpay WPG 연동 개발자 | XML Direct(`paymentService` v1.4), XXE 차단 내부 코덱 + 외부 불변 `record`, `WorldpayWpgPaymentClient` · `WorldpayWpgModificationClient` 2분할, 3DS Flex `Cookie` 세션 및 HTTP 200 `<error>` 처리 |
| [**체크아웃닷컴 프로바이더 가이드**](./docs/providers/checkoutcom.md) | Checkout.com 연동 개발자 | `CheckoutComSessionClient`(Flow 세션 생성·제출·완료) · `CheckoutComPaymentClient`(승인·MIT·조회·액션·매입·취소·환불) 2분할, `BearerAuth`, `Cko-Idempotency-Key`, 스토어별 동적 서브도메인 `withBaseUrl` |
| [**오미세 프로바이더 가이드**](./docs/providers/omise.md) | Omise 연동 개발자 | `Omise-Version: 2019-05-29`, `OmiseChargeClient`(카드 승인·3DS `authorize_uri`·매입·역거래·환불) · `OmiseCustomerClient`(빌링 고객·저장 카드 관리) 2분할, `BasicAuth(skey_...:)` |
| [**스트라이프 프로바이더 가이드**](./docs/providers/stripe.md) | Stripe 연동 개발자 | `Stripe-Version: 2026-12-16.endive`, Form-UrlEncoded 브래킷 요청 → JSON 응답, `StripePaymentIntentClient`(PaymentIntents·환불) · `StripePaymentMethodClient`(SetupIntents·고객·PaymentMethods) 2분할, `BearerAuth` + Connect `Stripe-Account` |
| [**신규 PG 프로바이더 확장 가이드**](./docs/provider-extension-guide.md) | 신규 PG(`MavewayPay` 등) 추가 개발자 | 표준 디렉터리 구조, `<Pg><Action>Request`/`Response` 네이밍, 5단계 클라이언트 구현 템플릿, **신규 PG 추가 10대 병합 체크리스트 및 PR 점검표 템플릿** |
| [**개발 및 코드 리뷰 규칙 (AGENTS.md)**](./AGENTS.md) | 라이브러리 기여자·리뷰어 | 설계·보안·Javadoc·복잡도 규칙, **공통 12대 병합 체크리스트 & 신규 PG 추가 10대 병합 체크리스트** |

---

## 패키지 구조 요약

### 1. 공통 계층 (`com.nebp.pginterface.v2.core`) — PG·도메인 독립 인프라
- `http`: `RestClientFactory`, `RestClientOptions`, `RestClientSupport`, `RestClientLoggingInterceptor`, `EndpointEnvironment`, `HttpAuth`(`BasicAuth`, `BearerAuth`, `HeaderAuth`)
- `exception`: `ExternalApiException`(HTTP `4xx`/`5xx`), `ExternalTransportException`(타임아웃·네트워크 장애 마스킹 및 원인 트리 정화)
- `support`: `SensitiveDataMasker`(불변 정책 기반 JSON·XML·Form-UrlEncoded·헤더·URI/쿼리·원인 트리 마스킹), `PathSegmentValidator`, `ActionUriValidator`(HATEOAS 액션 링크 Same-Origin·허용 도메인 검증 및 재인코딩 없는 `URI` 변환)

### 2. 공급사 계층 (`com.nebp.pginterface.v2.provider.<pg>`)
- **`tosspayments`**: `TossPaymentsMasking`, `TossPaymentsProperties`, `TossPaymentsRestClientConfig`, `TossPaymentsPaymentClient` (`confirm`, `cancel`, `getPaymentByPaymentKey`, `getPaymentByOrderId`), `TossPaymentsBillingClient` (`issueBillingKey`, `chargeBilling`, `deleteBillingKey`), `request`·`response`·`model` 불변 `record`, `TossPaymentsApiException` / `TossPaymentsTransportException` / `TossPaymentsErrorCode`
- **`naverpay`**: `NaverPayMasking`, `NaverPayProperties` (Live `pay.paygate.naver.com` / Sandbox `dev-pay.paygate.naver.com`, `read-timeout: 60s`), `NaverPayRestClientConfig`, `NaverPayAuth` (`X-Naver-Client-Id` / `X-Naver-Client-Secret` / `X-NaverPay-Chain-Id`), `NaverPayPaymentClient` (`reservePayment`, `applyPayment`, `cancelPayment`, `getPaymentHistoryById`, `listPaymentHistory`, `getCashReceiptAmount`, `confirmPurchase`), `NaverPayRecurrentClient` (`reserveRegistration`, `approveRegistration`, `expireRegistration`, `listRegistrations`, `reserveRecurrentPayment`, `approveRecurrentPayment`), `request`·`response`·`model` 불변 `record`, `NaverPayApiException` / `NaverPayTransportException` / `NaverPayErrorCode`
- **`paypal`**: `PayPalMasking`, `PayPalProperties` (Live `api-m.paypal.com` / Sandbox `api-m.sandbox.paypal.com`, `Prefer: return=representation`), `PayPalRestClientConfig`, `PayPalAuth`, `PayPalAuthClient` (`issueToken` — 서버 토큰 & Web SDK v6 `client_token`), `PayPalOrderClient` (`createOrder`, `getOrder`, `updateOrder`, `authorizeOrder`, `captureOrder`), `PayPalPaymentClient` (`getAuthorization`, `captureAuthorization`, `reauthorizeAuthorization`, `voidAuthorization`, `getCapture`, `refundCapture`, `getRefund`), `PayPalVaultClient` (`createSetupToken`, `getSetupToken`, `createPaymentToken`, `getPaymentToken`, `listCustomerPaymentTokens`, `deletePaymentToken`), `request`·`response`·`model` 불변 `record`, `PayPalApiException` / `PayPalTransportException` / `PayPalErrorCode`
- **`worldpayaccess`**: `WorldpayAccessMasking`, `WorldpayAccessProperties` (`WP-Api-Version: 2024-06-01`), `WorldpayAccessRestClientConfig`, `WorldpayAccessPaymentClient` (`createPayment`, `supply3dsDeviceData`, `complete3dsChallenge`), `WorldpayAccessManagementClient` (`queryPayment`, `settle`, `partialSettle`, `cancel`, `partialCancel`, `refund`, `partialRefund`, `reverse`, `incrementalAuthorize`), `request`·`response`·`model` 불변 `record`, `WorldpayAccessApiException` / `WorldpayAccessTransportException` / `WorldpayAccessErrorCode`
- **`worldpaywpg`**: `WorldpayWpgMasking`, `WorldpayWpgProperties`, `WorldpayWpgRestClientConfig` (`text/xml; charset=UTF-8`), `WorldpayWpgPaymentClient` (`authorize`, `completeThreeDs`), `WorldpayWpgModificationClient` (`capture`, `cancel`, `refund`, `cancelOrRefund`, `inquireOrder`), XXE 차단 내부 XML 코덱 + 외부 `request`·`response`·`model` 불변 `record`, `WorldpayWpgApiException` / `WorldpayWpgTransportException` / `WorldpayWpgErrorCode`
- **`checkoutcom`**: `CheckoutComMasking`, `CheckoutComProperties` (테넌트 서브도메인 URL 빌더 포함), `CheckoutComRestClientConfig`, `CheckoutComSessionClient` (`createSession`, `submitSession`, `completeSession`), `CheckoutComPaymentClient` (`requestPayment`, `getPayment`, `getPaymentActions`, `capturePayment`, `voidPayment`, `refundPayment`), `request`·`response`·`model` 불변 `record`, `CheckoutComApiException` / `CheckoutComTransportException` / `CheckoutComErrorCode`
- **`omise`**: `OmiseMasking`, `OmiseProperties` (`Omise-Version: 2019-05-29`), `OmiseRestClientConfig`, `OmiseChargeClient` (`createCharge`, `getCharge`, `captureCharge`, `reverseCharge`, `createRefund`, `getRefund`), `OmiseCustomerClient` (`createCustomer`, `getCustomer`, `updateCustomer`, `deleteCustomer`, `getCard`, `updateCard`, `deleteCard`), `request`·`response`·`model` 불변 `record`, `OmiseApiException` / `OmiseTransportException` / `OmiseErrorCode`
- **`stripe`**: `StripeMasking`, `StripeProperties` (`Stripe-Version: 2026-12-16.endive`), `StripeRestClientConfig` (`application/x-www-form-urlencoded` → `application/json`), `StripePaymentIntentClient` (`createPaymentIntent`, `confirmPaymentIntent`, `capturePaymentIntent`, `cancelPaymentIntent`, `getPaymentIntent`, `createRefund`, `getRefund`), `StripePaymentMethodClient` (`createSetupIntent`, `getSetupIntent`, `createCustomer`, `getCustomer`, `getPaymentMethod`, `attachPaymentMethod`, `detachPaymentMethod`), 내부 브래킷 Form 인코더 + 외부 `request`·`response`·`model` 불변 `record`, `StripeApiException` / `StripeTransportException` / `StripeErrorCode`

---

## Quick Start

### 1. `application.yml` 공통 설정 (시크릿 키 고정 금지)

```yaml
nebp:
  pg:
    v2:
      tosspayments:
        base-url: https://api.tosspayments.com
        connect-timeout: 5s
        read-timeout: 60s
```

### 2. 동적 인증 기반 호출 및 공통·전송 예외 분기

```java
BasicAuth storeAuth = BasicAuth.of(storeSecretKey);

try {
    TossPaymentsPaymentResponse response = tossPaymentsPaymentClient.confirm(
            storeAuth,
            new TossPaymentsConfirmRequest(paymentKey, orderId, amount),
            orderId
    );
    // 상위 애플리케이션에서 원장 금액(response.totalAmount()) 및 status("DONE") 검증·반영
} catch (ExternalApiException ex) {
    if (ex instanceof TossPaymentsApiException tossEx
            && tossEx.matches(TossPaymentsErrorCode.ALREADY_PROCESSED_PAYMENT)) {
        TossPaymentsPaymentResponse existing = tossPaymentsPaymentClient.getPaymentByOrderId(storeAuth, orderId);
        // 기존 승인 결과 기반 멱등 처리
    } else if (ex.is5xxServerError()) {
        // 미확정(UNKNOWN) 적재 후 배치 대사 대상으로 전환
    } else {
        // 4xx 에러 코드 기반 비즈니스 예외 매핑
    }
} catch (ExternalTransportException ex) {
    // 타임아웃·네트워크 장애 시 즉시 실패 확정하지 않고 미확정(UNKNOWN) 적재
}
```

상세한 연동·테스트·대사 방법은 [공통 사용 설명서](./docs/common-usage-guide.md)와 [토스페이먼츠 프로바이더 가이드](./docs/providers/tosspayments.md)를 참고하세요.

---

## 빌드 및 검증

```bash
./gradlew clean build
```

컴파일, 단위·슬라이스 테스트, 아키텍처 규칙(`PgArchitectureTest`), Javadoc 누락 검사(`SourceDocumentationTest`), 복잡도·SRP 검사(`CodeComplexityTest`), Gradle `:javadoc`(`-Xdoclint:syntax,html,reference`) 태스크 및 플레이그라운드 E2E 통합 테스트(`:playground:test`)를 일괄 검증합니다.

---

## E2E API 플레이그라운드 웹 테스트베드 (`playground` 서브모듈)

루트 `pg-interface` 순수 SDK(`src/main` 무침투 유지)를 의존하는 별도 Spring Boot 서브프로젝트(`playground/`)를 통해 **8개 PG · 18개 Client · 94개 전체 API**를 웹 화면에서 End-to-End로 테스트할 수 있습니다.

- **PG별 페이지 전환 & API 목록 탐색**: `TossPayments`, `Naver Pay`, `PayPal`, `Worldpay Access`, `Worldpay WPG`, `Checkout.com`, `Omise`, `Stripe` 탭별 전체 엔드포인트 및 공식 API 레퍼런스 문서 바로가기 제공
- **JSON 에디터 & 시나리오 프리셋**: 줄 번호·실시간 JSON 문법 검사·자동 정렬이 포함된 에디터에서 요청 DTO를 편집해 즉시 호출
- **내장 Mock PG 시뮬레이터 & 실제 외부 PG 호출 겸용**: 별도 키 없이도 내장 루프백 Mock PG를 통해 JSON / WPG XML / Form-UrlEncoded 직렬화·응답 DTO·`RestClientLoggingInterceptor` 마스킹 로그·`4xx`/`5xx` 예외 변환을 즉시 검증하거나, Sandbox/Live 인증키로 실제 PG 서버를 호출 가능

```bash
# 기본 포트: 18080 (일반 8080 애플리케이션과 포트 충돌 방지, PLAYGROUND_PORT 환경변수로 변경 가능)
./gradlew :playground:bootRun
```
