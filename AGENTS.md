# AGENTS.md — PGInterface v2 개발 및 코드 리뷰 규칙

이 문서는 AI 에이전트와 개발자가 `com.nebp.pginterface.v2` 라이브러리를 구현·확장·코드 리뷰할 때 반드시 준수해야 하는 규칙입니다.  
업계 표준([Azure Java SDK Guidelines](https://azure.github.io/azure-sdk/java_introduction.html), [Google Java Library Best Practices (JLBP)](https://jlbp.dev/), [Google Java Style Guide](https://github.com/google/styleguide/blob/gh-pages/javaguide.md), [stripe/stripe-java](https://github.com/stripe/stripe-java), [github/awesome-copilot Spring Boot](https://github.com/github/awesome-copilot/blob/main/skills/java-springboot/SKILL.md))과 PG 결제 정합성·보안 원칙을 기반으로 합니다.

---

## 1. 런타임·빌드·라이브러리 원칙 (JLBP-1, JLBP-9)

- **언어 및 프레임워크**: **Java 17**(`options.release = 17`), **Spring Boot 3.3.13** 기준으로만 작성한다. Java 21 전용 API(`SequencedCollection`, 가상 스레드 직접 의존 등)나 Spring Boot 3.4+ / 4.x 전용 API를 사용하지 않는다.
- **순수 라이브러리 패키징**:
  - `java-library` 플러그인을 사용하며 `bootJar`는 비활성화하고 일반 `jar`만 생성한다.
  - `src/main`에는 `@SpringBootApplication`, `AutoConfiguration.imports`, `application.yml`/`application.properties`를 두지 않는다. 테스트용 부트스트랩과 설정은 `src/test`에만 둔다.
- **최소 의존성 원칙 (`JLBP-1`)**:
  - `src/main`은 `spring-boot-starter-web`(내장 Tomcat, `spring-webmvc`)을 전이 의존성으로 노출하지 않는다. 필요한 최소 API(`spring-web`, `spring-context`, `jackson-databind`, `jakarta.validation-api`, `spring-boot-autoconfigure`, `slf4j-api`)만 선언한다.

---

## 2. 아키텍처 경계 및 네이밍 규칙 (JLBP-2, JLBP-6)

- **패키지 계층 분리 및 순수 SDK 경계**:
  - `com.nebp.pginterface.v2.core.*`: 공급사·도메인 독립 공통 HTTP 클라이언트 팩토리(`RestClientFactory`, `RestClientOptions`, `RestClientSupport`, `RestClientLoggingInterceptor`), HTTP 인증 모델(`HttpAuth`, `BasicAuth`, `BearerAuth`, `HeaderAuth`), API·전송 예외(`ExternalApiException`, `ExternalTransportException`), 정책 기반 민감정보 마스킹 및 경로·액션 URI 검증 유틸리티(`SensitiveDataMasker`, `PathSegmentValidator`, `ActionUriValidator`)
  - `com.nebp.pginterface.v2.provider.<pg>.*`: 특정 PG사 전용 설정(`config`), 1:1 API 클라이언트(`client`), 요청(`request`)·응답(`response`)·중첩/공통 하위 모델(`model`), PG별 API·전송 예외(`exception`)
  - **책임 경계**: `PGInterface`에는 비즈니스 로직(원장 금액 대조, 결제수단 DB 영속화 및 빌링키 암복호화, 복합 결제 시나리오 조율, 멱등 재시도 판단)을 두지 않으며, 이는 상위 애플리케이션(페이먼트·배치·어드민)에서 담당한다. `PGInterface`는 PG API 호출, DTO 직렬화/역직렬화, 민감정보 마스킹 로깅, 예외 변환에만 집중한다.
- **의존성 단방향 및 프로바이더 격리 원칙**: `v2.core`는 절대로 `v2.provider.*`를 import하거나 특정 PG DTO·URI 패턴을 내장/노출하지 않으며, 각 공급사(`v2.provider.<pgA>`)는 다른 공급사(`v2.provider.<pgB>`)를 직접 참조하지 않는다(`PgArchitectureTest` 자동 검증).
- **Spring Bean·프로퍼티 네이밍 규칙**:
  - `@Configuration`, `@Component`, `@Service`, `@Bean`에는 `"v2..."` 등 불필요한 명시적 Bean 이름을 지정하지 않고 Spring 기본 Bean 이름(클래스·메서드명 기준, 예: `tossPaymentsPaymentClient`, `tossPaymentsBillingClient`, `tossPaymentsRestClient`)을 사용한다(`PgArchitectureTest` 자동 검증).
  - 설정 프로퍼티는 `nebp.pg.v2.<pg>` prefix를 사용한다.
- **클래스명 네이밍 원칙**:
  - 패키지 경로(`com.nebp.pginterface.v2.*`)로 세대가 구분되므로, 클래스·인터페이스·레코드·열거형 이름에는 `V2` 명칭을 포함하지 않는다(예: `V2TossPaymentsPaymentClient` 금지 → `TossPaymentsPaymentClient` 사용, `PgArchitectureTest` 자동 검증).
  - `v2.provider.<pg>.*` 패키지의 모든 최상위 타입은 결제수단명·약칭과 혼동되지 않도록 **정식 PG사명 접두사**로 통일한다(예: `TossPayments*`, `MavewayPay*`). 신규 PG 프로바이더 추가 시 `PgArchitectureTest`에도 해당 접두사 규칙을 함께 등록한다.
  - 반면 도메인·공급사 독립적인 `v2.core.*` 클래스(`RestClientFactory`, `RestClientOptions`, `RestClientSupport`, `RestClientLoggingInterceptor`, `HttpAuth`, `BasicAuth`, `BearerAuth`, `HeaderAuth`, `ExternalApiException`, `ExternalTransportException`, `PathSegmentValidator`, `ActionUriValidator`, `SensitiveDataMasker`)에는 불필요한 `Pg` 또는 `Provider` 접두사를 붙이지 않는다(`PgArchitectureTest` 자동 검증).
- **단일 책임 원칙(SRP) 및 복잡도 제한**: 하나의 클래스나 메서드가 여러 책임을 동시에 갖지 않도록 협력 클래스·메서드로 분리한다. 프로덕션 소스는 파일당 최대 320줄, 클래스당 메서드·생성자 최대 12개, 메서드 본문 최대 45줄, McCabe 순환 복잡도(Cyclomatic Complexity) 최대 10 이하를 유지한다(`CodeComplexityTest` 자동 검증).

---

## 3. HTTP 클라이언트 설계 규칙 (Spring `RestClient` & Azure SDK 기준)

- **클라이언트 단일화**: **`org.springframework.web.client.RestClient`만** 사용한다. `RestTemplate`, `WebClient`, `FeignClient` 사용을 금지한다.
- **멀티 스토어 동적 인증 및 Base URL 원칙**:
  - EVP 등 멀티 스토어 환경에서는 가맹점마다 인증 키나 테넌트 엔드포인트가 달라지므로 `secretKey` 등 스토어별 PG 인증 키를 `application.yml` 프로퍼티나 싱글턴 `RestClient.defaultHeaders`에 고정하지 않는다.
  - 호출 앞단에서 요청마다 `BasicAuth` / `BearerAuth` / `HeaderAuth`(`HttpAuth`, 필요 시 `andThen`으로 다중 헤더 조합)로 인증 정보를 전달받아 `RestClientFactory.withBasicAuth(...)` · `withBearerAuth(...)` · `withAuth(baseClient, auth, baseUrlOverride)` 등을 통해 요청 단위 인증 헤더 및 선택적 Base URL을 동적으로 적용한다.
- **호스트 앱 비침투 격리**:
  - 전역 `RestClientCustomizer` Bean을 등록하지 않는다.
  - 공급사 설정 클래스(`TossPaymentsRestClientConfig`) 내부에서 코어 `RestClientFactory.createClient(...)`(또는 JSON 전용 `createJsonClient(...)`)를 호출해 `@Bean` 메서드(`<pg>RestClient`, 예: `tossPaymentsRestClient`)로 등록하고 `@Qualifier("<pg>RestClient")`로 주입한다.
  - 주입받은 `ObjectProvider<RestClientCustomizer>`는 `requestFactory` 설정 직후, 그리고 `.baseUrl(...)` / `.defaultHeaders(...)` / `.requestInterceptor(...)` 지정 **이전에** 적용해 `@RestClientTest`의 `MockServerRestClientCustomizer`는 수용하되 외부 커스터마이저가 기본 URL·공통 헤더를 덮어쓰지 못하게 한다.
- **필수 타임아웃 및 설정 검증**:
  - `connectTimeout`과 `readTimeout`은 모두 양수(`> 0`)여야 하며 `baseUrl`은 `RestClientOptions.validateBaseUrl(...)`로 `http`/`https` 스킴과 호스트 존재 여부를 함께 검증한다.
- **경로 변수(Path Segment) 검증**:
  - URI 경로에 삽입되는 `paymentKey`, `billingKey`, `orderId` 등은 HTTP 호출 전 `PathSegmentValidator.requireSafe(...)`를 통해 `null`/공백, `/`, `\`, `..`, 제어문자 포함 여부를 검증한다.
- **HATEOAS 액션 링크 검증**:
  - 외부 PG가 응답으로 반환한 `_links.*.href` / `_actions.*.href` 전체 URL을 그대로 재호출할 때는 `ActionUriValidator.requireSameOrigin(...)` 또는 `requireAllowedUri(...)`로 허용 Origin·HTTPS 도메인 및 점 세그먼트 경로 탐색을 검증하고, `RestClient.uri(URI)` 오버로드로 호출해 퍼센트 이중 인코딩과 SSRF·인증 헤더 유출을 차단한다.

---

## 4. 요청·응답·모델 패키지 분리, 네이밍 및 역직렬화 유연성 규칙

- **역할별 패키지 분리 (`dto` 단일 패키지 금지)**:
  - `v2.provider.<pg>.request`: 최상위 API 요청 본문 레코드(`<Pg><Action>Request`)
  - `v2.provider.<pg>.response`: 최상위 API 응답 및 오류 본문 레코드(`<Pg><Action>Response`, `<Pg>ErrorResponse`)
  - `v2.provider.<pg>.model`: 요청·응답 내부에 중첩되거나 양쪽에서 공통으로 참조하는 하위 객체 레코드(`<Pg><Name>Info`, `<Pg><Name>Detail` 등)
- **DTO 네이밍 원칙 (`<Pg><Action>Request` / `<Pg><Action>Response`)**:
  - `PGInterface`는 라이브러리 전체가 외부 PG 호출(100% 아웃바운드) 전용이며 모든 프로바이더 타입이 `<Pg>*` 접두사로 시작하므로, 불필요한 `Outbound`를 붙이지 않고 **`<Pg><Action>Request` / `<Pg><Action>Response`**(오류 본문은 `<Pg>ErrorResponse`)로 명명한다(예: `TossPaymentsConfirmRequest` / `TossPaymentsPaymentResponse`, `MavewayPayApproveRequest` / `MavewayPayApproveResponse`).
  - 요청 DTO에 `*Payload`를 섞어 쓰지 않고 `Request ↔ Response` 대칭을 유지한다.
  - 중첩·공통 하위 객체는 `<Pg><Name>Info` / `<Pg><Name>Detail`로 명명해 `model` 패키지에 두며, `*WebhookPayload` 접미사는 추후 PG사로부터 수신하는 단방향 웹훅 이벤트 본문에만 한정해 사용한다.
- **불변 레코드 & Forward-Compatibility**:
  - `request`·`response`·`model` 패키지의 모든 최상위 타입은 Java `record`로 작성하고 `@JsonIgnoreProperties(ignoreUnknown = true)`를 반드시 부여한다(`PgArchitectureTest` 자동 검증).
  - 응답 DTO의 컬렉션 필드는 Compact Constructor에서 `List.copyOf(...)`로 방어적 복사한다(`null` 허용 시 null-safe 유지).
  - 선택 요청 필드는 `@JsonInclude(JsonInclude.Include.NON_NULL)`을 사용해 불필요한 `null` 직렬화를 방지한다(예: 전액 취소 시 `cancelAmount` 생략).

---

## 5. 프로바이더 클라이언트 작성 표준 · HTTP 멱등성·오류·전송 장애 전달 규칙 (PG SDK 표준)

- **프로바이더 클라이언트 메서드 5단계 작성 표준 (`v2.provider.<pg>.client.*Client`)**:
  1. **1:1 엔드포인트 매핑 및 시그니처 통일**: 메서드 하나당 PG사의 공식 REST 엔드포인트 하나와 1:1로 매핑하며, 파라미터 순서는 `(Auth auth, [String pathVar...], [RequestDto request], [String idempotencyKey]) -> ResponseDto`로 통일한다. 비즈니스 로직이나 미사용 필드를 포함한 래퍼 인증 객체를 두지 않고, 특정 PG 전용 파라미터(예: `mid`)는 해당 PG의 Request DTO 또는 전용 인자로 받는다.
  2. **HTTP 호출 전 즉시 검증 (Fail-Fast)**: `RestClientFactory.withBasicAuth(...)` / `withBearerAuth(...)` / `withAuth(...)`로 인증 뷰를 파생하고, URI 경로 변수는 `PathSegmentValidator.requireSafe(value, "fieldName")`로 검증하며, HATEOAS 전체 액션 링크(`_links`/`_actions`)는 `ActionUriValidator.requireSameOrigin(...)` / `requireAllowedUri(...)`로 검증한 뒤 `RestClient.uri(URI)`로 호출하고, 요청 본문 DTO는 `Objects.requireNonNull(request, ...)`로 확인한 뒤 HTTP 호출을 실행한다.
  3. **멱등성 헤더 지원**: 상태 변경 API(`confirm`, `chargeBilling`, `cancel` 등)는 PG 스펙이 멱등 헤더를 지원할 때 선택 인자 `idempotencyKey`가 비어 있지 않은 경우에만 `RestClientSupport.applyHeaderIfHasText(...)`로 PG 규격 멱등 헤더를 전송한다.
  4. **공급사 HTTP 오류 응답 보존 (`ExternalApiException`)**: `4xx` / `5xx` HTTP 오류 응답 본문(`code`, `message` 등)을 파싱(실패 시 `RestClientSupport.extractMaskedErrorText(..., <Pg>Masking.MASKER)`)해 `<Pg>ApiException`(`ExternalApiException` 하위)으로 전달한다. 상위 애플리케이션이 `is4xxClientError()`, `is5xxServerError()`, `matches(...)`를 통해 비즈니스 예외 변환, 멱등 조회, 수단 비활성화 또는 대사 대상 적재를 직접 결정한다.
  5. **전송 장애 마스킹 (`ExternalTransportException`)**: 호출 전체를 `RestClientSupport.execute(...)` / `executeVoid(...)`로 감싸 타임아웃·네트워크 I/O 장애(`RestClientException`) 발생 시 공급사 마스커가 적용된 `<Pg>TransportException`(`ExternalTransportException` 하위)을 던지되, `cause`·`suppressed` 트리 전체에 민감 정보가 포함되어 있으면 `cause` 자체를 제거(`null`)해 상위 애플리케이션이 미확정(`UNKNOWN`) 대사 대상으로 안전하게 분기할 수 있게 한다.

---

## 6. 보안 및 민감정보 비노출 (Zero-Leak Policy)

- **4대 누출 경로 완전 차단**:
  1. HTTP 헤더: `Authorization` 헤더는 `Basic [MASKED]`, `Bearer [MASKED]` 등 인증 스킴만 남기고 마스킹하며, `Cookie`, `Set-Cookie`, `X-Api-Key` 및 공급사 추가 민감 헤더는 값 전체를 `[MASKED]`로 로깅한다.
  2. URI 경로·쿼리: 코어 `SensitiveDataMasker`는 특정 PG의 URI 패턴을 내장하지 않으며, 각 공급사는 `<Pg>Masking.MASKER`(`withUriPattern(...)`, 예: 토스페이먼츠 `/v1/billing/{billingKey}` → `/v1/billing/[MASKED]`, 발급 경로 제외)를 로깅 인터셉터·오류 파서·전송 예외에 일관 주입한다. `client_secret` 등 민감 쿼리 파라미터는 기본 마스킹된다.
  3. JSON·XML·Form-UrlEncoded 본문 및 자유 텍스트: `SensitiveDataMasker`의 민감 필드·태그·브래킷 파라미터(`billingKey`, `secretKey`, `clientKey`, `authKey`, `accessToken`, `cardNumber`, `cvc`, `cvv`, `cardPassword`, `accountNumber`, `account_number`, `client_secret`, `payment_session_secret`, `payment_session_token` 등)는 로그 및 `maskFreeText(...)`에서 반드시 치환하며, 원인 예외 트리(`cause`·`suppressed`) 역시 `sanitizeCause(...)`로 재귀 검사해 민감 텍스트가 포함된 경우 첨부하지 않는다.
  4. `toString()` 차단: `username`, `password`, `token`, `headerValue`, `billingKey`, `authKey` 등 민감 인증정보를 보유한 모든 `record`(`BasicAuth`, `BearerAuth`, `HeaderAuth`, `TossPaymentsBillingIssueRequest`, `TossPaymentsBillingIssueResponse`)는 `toString()`을 오버라이드해 `[MASKED]`로 출력한다.

---

## 7. 코드 문서화(Javadoc) 규칙

모든 프로덕션 코드(`src/main/java/com/nebp/pginterface/v2`)는 신규 작성 및 수정 시 아래 3단계 문서화 및 공식 레퍼런스 링크 규칙을 반드시 충족해야 한다.

- **패키지별 문서화 (`package-info.java`)**:
  - `com.nebp.pginterface.v2` 이하 모든 패키지 디렉터리(상위 그룹 패키지 포함)에는 `package-info.java`를 두어 해당 패키지의 역할, 주요 구성요소 및 아키텍처 의존 경계를 한글 Javadoc(`/** ... */`)으로 설명한다.
  - (`src/test`에는 `src/main`과 동일 패키지의 중복 `package-info.java`를 두지 않는다.)
- **파일(클래스·인터페이스·레코드·열거형) 책임 주석**:
  - 모든 최상위·중첩 클래스, 인터페이스, `record`, `enum` 선언부 상단에 해당 타입이 담당하는 책임과 주요 불변성·보안 제약을 한글 Javadoc으로 작성한다.
  - `record`는 모든 컴포넌트 설명(`@param`)을 레코드 헤더 Javadoc에 명시하고, `enum`은 주요 상수의 의미도 함께 기록한다.
- **메서드 및 생성자 동작 주석**:
  - 모든 메서드(`public`, package-private, `private` 헬퍼, 정적 팩토리, `toString()` 오버라이드 포함)와 명시적 생성자 상단에 수행 동작, 파라미터·반환·예외 의미를 한글 Javadoc으로 작성한다.
  - 단, `record` Compact 생성자(`public Foo { ... }`)에는 파라미터 목록이 없으므로 `@param` 태그를 쓰지 않고 검증·방어적 복사 동작만 기술한다.
  - 제네릭 기호(`<T>`)나 태그성 표기는 `{@code ...}`로 감싸 Javadoc HTML 파싱 오류를 방지한다.
- **PG 공식 API 문서 링크 명시 (`@see`)**:
  - 프로바이더 `*Client` 클래스와 각 API 호출 메서드의 Javadoc에는 해당 PG 공식 API 레퍼런스 문서 섹션을 가리키는 `@see <a href="...">...</a>` 링크를 반드시 명시한다.
  - URL 프래그먼트(`#...`)에 한글 등 비ASCII 문자가 포함된 경우 Gradle `javadoc` 태스크(`-Xdoclint:syntax,html,reference`)의 URI 검증을 통과하도록 RFC 3986 퍼센트 인코딩을 적용한다.
- **자동 검증 및 PR 점검**:
  - `SourceDocumentationTest`(AST `DocTrees` 전수 검사)와 Gradle `javadoc` 태스크(`check` 연동, `-Xdoclint:syntax,html,reference`)를 통해 누락이나 문법 오류가 있으면 `./gradlew clean build`가 실패한다.

---

## 8. PR / 병합 리뷰 체크리스트

코드 변경 및 병합 전 아래 항목을 확인하고, 전체 테스트·문서화·복잡도·아키텍처 검증(`PgArchitectureTest`, `SourceDocumentationTest`, `CodeComplexityTest`, `javadoc`)을 통과해야 한다.

### 8.1 공통 PR / 병합 리뷰 12대 체크리스트

1. `src/main`이 `spring-boot-starter-web`이나 `application.yml`, `@SpringBootApplication`을 포함하지 않는가?
2. `v2.core`가 `v2.provider.*`를 참조하지 않고 `v2.provider.<pgA>`가 `v2.provider.<pgB>`를 참조하지 않으며, 클래스명에 `V2`가 포함되지 않고 `provider.<pg>` 타입이 정식 PG사 접두사(`TossPayments*`, `MavewayPay*` 등)로 통일되었으며 `v2.core` 클래스에 불필요한 `Pg` 또는 `Provider` 접두사가 없는가? (`PgArchitectureTest` 자동 검증)
3. `@Configuration`·`@Component`·`@Service`·`@Bean`이 `"v2..."` 등 불필요한 명시적 Bean 이름을 선언하지 않고 기본 Bean 이름을 사용하며, `@ConfigurationProperties`가 `nebp.pg.v2.*` 프로퍼티를 사용하는가? (`PgArchitectureTest` 자동 검증)
4. `RestTemplate`, `WebClient`, `FeignClient`가 전혀 사용되지 않았는가? (`PgArchitectureTest` 자동 검증)
5. 모든 `provider` 하위의 `request` / `response` / `model` 패키지가 `dto` 단일 패키지 없이 역할별로 분리되었으며 네이밍과 `record` + `@JsonIgnoreProperties(ignoreUnknown = true)`를 따르는가? (`PgArchitectureTest` 자동 검증)
6. 외부 HTTP 클라이언트에 양수 `connectTimeout` / `readTimeout`이 명시되었으며, 스토어별 인증 키가 설정 파일에 고정되지 않고 요청마다 `HttpAuth`(`BasicAuth`, `BearerAuth`, `HeaderAuth`) 및 `RestClientFactory`로 동적 전달되는가?
7. Path Variable 입력값에 대한 공백·경로 탐색(`..`, `/`, `\`) 검증이 `PathSegmentValidator.requireSafe(...)`로, HATEOAS 전체 액션 링크(`_links`/`_actions`) 검증 및 호출이 `ActionUriValidator` + `RestClient.uri(URI)`로 수행되는가?
8. 상태 변경 API(`confirm`, `chargeBilling`, `cancel`)가 `Idempotency-Key` 등 PG 규격 멱등 헤더를 지원하며 비즈니스 로직 없이 순수 1:1 요청·응답 DTO 계약을 지키는가?
9. HTTP 오류(`4xx`/`5xx`)가 `ExternalApiException`(`TossPaymentsApiException`)으로, Timeout/네트워크 장애가 마스킹된 `ExternalTransportException`(`TossPaymentsTransportException`)으로 변환되어 상위 애플리케이션이 안전하게 분기할 수 있는가?
10. 헤더, URI 경로, JSON·XML 바디, 예외 메시지·원인 예외 트리, `toString()`(`BasicAuth`, `BearerAuth`, `HeaderAuth` 포함) 어디에도 평문 비밀값이 남지 않는가?
11. 모든 패키지의 `package-info.java`, 모든 파일(클래스·인터페이스·`record`·`enum`)의 책임 주석, 모든 메서드·생성자의 동작 주석(프로바이더 `*Client` API 메서드의 공식 문서 `@see` 링크 포함)이 누락 및 doclint 오류 없이 작성되었는가? (`SourceDocumentationTest`, `./gradlew javadoc` 자동 검증)
12. 하나의 클래스나 메서드가 과도한 복잡도를 가지거나 여러 책임(SRP 위반)을 동시에 가지고 있지 않는가? (`CodeComplexityTest` 자동 검증 및 단일 책임 분리 리뷰)

### 8.2 신규 PG 프로바이더 추가 전용 병합 체크리스트 (10대 항목)

신규 PG 프로바이더(`v2.provider.<pg>`)를 추가하거나 기존 PG에 신규 엔드포인트를 확장하는 PR은 위 **8.1 공통 12대 체크리스트**에 더해 아래 10대 항목을 **모두** 통과해야 병합할 수 있다. PR 본문 복사용 점검표 템플릿은 [신규 PG 프로바이더 확장 가이드](./docs/provider-extension-guide.md) 4장을 참고한다.

1. **패키지 구조 및 `package-info.java` 완비**: `v2.provider.<pg>` 및 하위 `config`, `client`, `request`, `response`, `model`, `exception` 모든 디렉터리에 역할과 아키텍처 의존 경계를 설명하는 한글 `package-info.java`가 존재하며 빈 패키지 디렉터리나 `dto` 단일 패키지가 없는가? (`SourceDocumentationTest`, `PgArchitectureTest` 자동 검증)
2. **정식 PG사 접두사 통일 & `PgArchitectureTest` 규칙 등록**: 모든 최상위 클래스·레코드·열거형이 결제수단·약칭과 혼동되지 않는 정식 PG사명(`<Pg>*`, 예: `TossPayments*`, `MavewayPay*`)으로 시작하고 `V2`가 포함되지 않았으며, `PgArchitectureTest`에 해당 프로바이더 접두사 검증 `@ArchTest`가 추가되었는가?
3. **프로퍼티 기본값 무설정 기동 & 격리 `RestClient` 구성**: `<Pg>Properties`가 `nebp.pg.v2.<pg>` prefix와 `@DefaultValue`(양수 `connectTimeout`/`readTimeout`, `RestClientOptions.validateBaseUrl` 호스트·스킴 검증, 스토어별 시크릿·인증 키 미포함)를 사용해 YAML 설정 없이도 기동되며, `<Pg>RestClientConfig`가 전역 `RestClientCustomizer` 등록 없이 `RestClientFactory.createClient(...)`(또는 `createJsonClient(...)`)와 기본 Bean 이름(`<pg>RestClient`, `@Qualifier("<pg>RestClient")`)으로 격리 구성되었는가?
4. **순수 1:1 엔드포인트 매핑 & 비즈니스 로직 완전 배제**: `<Pg>Client`가 원장 금액 대조·결제수단 DB 영속화·빌링키 암복호화·복합 시나리오 조율·재시도 판단 없이 공식 REST 엔드포인트와 1:1 매핑되고, `(Auth auth, [String pathVar...], [RequestDto request], [String idempotencyKey]) -> ResponseDto` 시그니처 순서와 호출 전 Fail-Fast 검증(`RestClientFactory.withBasicAuth`/`withBearerAuth`/`withAuth`, `PathSegmentValidator.requireSafe`, HATEOAS 링크 시 `ActionUriValidator` + `RestClient.uri(URI)`, `Objects.requireNonNull`)을 지키는가?
5. **멱등성 헤더 조건부 전송**: 상태 변경 API(승인, 빌링 과금, 취소 등)가 해당 PG 스펙의 멱등성 헤더를 지원할 때 선택 인자 `idempotencyKey`가 비어 있지 않은 경우에만 `RestClientSupport.applyHeaderIfHasText(...)`로 PG 규격 멱등 헤더를 전송하는가?
6. **요청·응답·모델 패키지 분리, 네이밍 대칭 & 역직렬화 안전성**: `request`(`<Pg><Action>Request`), `response`(`<Pg><Action>Response`, `<Pg>ErrorResponse`), `model`(중첩·공통 하위 객체 `<Pg><Name>Info` / `<Pg><Name>Detail`) 패키지로 분리되어(`Outbound`/`Payload` 미사용, 단방향 수신 웹훅만 `*WebhookPayload`), 불변 `record` + `@JsonIgnoreProperties(ignoreUnknown = true)` + 선택 요청 필드 `@JsonInclude(JsonInclude.Include.NON_NULL)` + 응답 컬렉션 `List.copyOf(...)` 방어적 복사가 적용되었는가?
7. **공통 예외 계층 상속 및 원인 예외 트리(`cause`·`suppressed`) 민감정보 차단**: `<Pg>ApiException`(`ExternalApiException` 상속, 에러 코드 매칭 헬퍼 제공)과 `<Pg>TransportException`(`ExternalTransportException` 상속, `RestClientSupport.execute` 감싸기 및 `<Pg>Masking.MASKER` 기반 `sanitizeCause` 재귀 제거)이 구현되어 상위 애플리케이션이 `4xx`/`5xx`/전송 장애(`UNKNOWN` 대사)를 일관되게 분기할 수 있는가?
8. **신규 PG 민감정보 Zero-Leak 4대 경로 점검**: 신규 PG 고유의 인증 헤더, 민감 URI 패턴·필드/태그(`<Pg>Masking.MASKER`를 `RestClientOptions`, 오류 파서, 전송 예외에 공통 주입), JSON·XML·자유 텍스트, 민감 인증·키 필드를 보유한 요청/응답 `record`의 `toString()` `[MASKED]` 오버라이드가 빠짐없이 적용되었는가?
9. **공식 API 레퍼런스 `@see` Javadoc & SRP·복잡도 한도 준수**: 모든 클래스·레코드·열거형·메서드·생성자에 한글 Javadoc과 공식 PG API 레퍼런스 `@see <a href="...">`(비ASCII `#...` 프래그먼트 RFC 3986 퍼센트 인코딩)가 작성되었고, 파일 ≤ 320줄·클래스당 메서드/생성자 ≤ 12개·메서드 본문 ≤ 45줄·순환 복잡도 ≤ 10 한도를 준수하는가(엔드포인트 다수 시 역할별 `*Client` 분리)? (`SourceDocumentationTest`, `CodeComplexityTest`, `./gradlew javadoc` 자동 검증)
10. **슬라이스·컨텍스트 테스트 및 프로바이더 사용 설명서 동기화**: `@RestClientTest(<Pg>Client.class)`(멀티 스토어 인증 헤더 격리, 미지 JSON 필드 무시, 경로 탐색 차단, `4xx`/`5xx` 에러 변환, 타임아웃 전송 예외 및 로그 마스킹 검증), `PgContextBindingTest`(YAML 무설정 기본값 기동·기본 Bean 이름 등록 검증), 그리고 `docs/providers/<pg>.md` 사용 설명서 작성 및 `README.md` 문서 가이드 표 연결이 함께 완료되었는가?

### 8.3 필수 검증 명령

```bash
./gradlew clean build
```

---

## 9. 브랜치 전략 및 PR 워크플로우 규칙

- **`main` 직접 커밋/푸시 금지**: 모든 기능 추가·수정·리팩터링·문서 작업은 목적별 별도 브랜치(`feat/*`, `fix/*`, `refactor/*`, `chore/*`, `docs/*`)를 생성해 작업한다.
- **PR 생성 전 변경점(Diff) 필수 리뷰**:
  1. PR을 열기 전 반드시 `git diff origin/main...HEAD`(또는 전체 스테이징 변경점)를 위 **8.1 공통 12대 병합 체크리스트**와 대조해 변경점 셀프 리뷰를 수행한다.
  2. 신규 PG 프로바이더를 추가(`v2.provider.<pg>`)하거나 PG 엔드포인트를 확장하는 작업이라면 **8.2 신규 PG 프로바이더 추가 전용 10대 병합 체크리스트**까지 함께 대조해 셀프 리뷰한다.
  3. 특히 **패키지별 `package-info.java` 설명, 파일(클래스) 책임 주석, 메서드·생성자 주석** 및 **단일 책임·복잡도 분리 여부**가 변경·추가된 코드에 모두 정확히 반영되었는지 확인한다.
  4. `./gradlew clean build`를 실행해 컴파일, 단위/슬라이스 테스트, `PgArchitectureTest`, `SourceDocumentationTest`, `CodeComplexityTest`, `javadoc` 검증이 모두 통과하는지 확인한다.
  5. 셀프 리뷰에서 발견된 누락·위반 사항은 PR 생성 전에 즉시 수정하고 재검증한다.
- **PR 생성 및 리뷰 요청**:
  1. 검증이 완료된 작업 브랜치를 원격에 푸시(`git push -u origin <branch>`)한다.
  2. `gh pr create --base main --head <branch>`로 PR을 생성하며, PR 본문에 **변경 요약**, **PR 전 변경점 리뷰 결과(8.1 공통 12대 병합 체크리스트 점검표, 신규 PG 추가·확장 시 8.2 신규 PG 프로바이더 추가 전용 10대 병합 체크리스트 점검표 추가 포함)**, **테스트/문서화/복잡도/빌드 검증 결과**를 포함해 리뷰를 요청한다.

