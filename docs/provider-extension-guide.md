# 신규 PG 프로바이더 확장 가이드

이 문서는 `com.nebp.pginterface.v2` 라이브러리에 새로운 PG 프로바이더(예: `MavewayPay`)를 추가할 때 반드시 따라야 할 **패키지 구성, 네이밍 규칙, 5단계 메서드 작성 표준, 코드 템플릿 및 검증 절차**를 정리한 개발자 가이드입니다.

- 전체 아키텍처·리뷰 규칙 원문: [AGENTS.md](../AGENTS.md)
- 공통 코어 컴포넌트 사용법: [공통 사용 설명서](./common-usage-guide.md)

---

## 1. 표준 패키지 디렉터리 구조

신규 PG 프로바이더는 `com.nebp.pginterface.v2.provider.<pg>` 아래에 6개 하위 패키지(`client`, `config`, `request`, `response`, `model`, `exception`)로 구성합니다(`dto` 단일 패키지 사용 금지).  
**모든 패키지 디렉터리**(상위 `provider.<pg>` 포함)에는 반드시 한글 Javadoc이 작성된 `package-info.java`를 두어야 합니다(`SourceDocumentationTest` 자동 검증).

```text
src/main/java/com/nebp/pginterface/v2/provider/mavewaypay/
 ├── package-info.java
 ├── client/
 │    ├── package-info.java
 │    └── MavewayPayClient.java
 ├── config/
 │    ├── package-info.java
 │    ├── MavewayPayProperties.java
 │    └── MavewayPayRestClientConfig.java
 ├── request/
 │    ├── package-info.java
 │    └── MavewayPayApproveRequest.java
 ├── response/
 │    ├── package-info.java
 │    ├── MavewayPayApproveResponse.java
 │    └── MavewayPayErrorResponse.java
 ├── model/
 │    ├── package-info.java
 │    └── MavewayPayCardInfo.java
 └── exception/
      ├── package-info.java
      ├── MavewayPayApiException.java
      ├── MavewayPayErrorCode.java
      └── MavewayPayTransportException.java
```

---

## 2. 네이밍 및 경계 규칙 요약

| 구분 | 규칙 | 올바른 예 (`MavewayPay`) | 금지 예 |
|---|---|---|---|
| **클래스명 접두사** | 정식 PG사명 통일, **`V2` 미포함** | `MavewayPayClient`, `MavewayPayProperties` | `V2MavewayPayClient`, `MavewayClient` |
| **Spring Bean 이름** | `@Configuration`/`@Component`/`@Bean`에 명시적 이름 미지정 (`@Qualifier`만 사용) | `@Component` (`mavewayPayClient`), `@Bean RestClient mavewayPayRestClient(...)` | `@Component("v2MavewayPayClient")`, `@Bean("v2...")` |
| **설정 프로퍼티** | `nebp.pg.v2.<pg>` prefix 사용 | `nebp.pg.v2.mavewaypay` | `secretKey` 고정 설정 |
| **요청·응답 DTO** | `<Pg><Action>Request` / `<Pg><Action>Response` (**`Outbound` 생략**, `*Payload` 금지) | `MavewayPayApproveRequest`, `MavewayPayApproveResponse` | `MavewayPayApproveOutboundPayload`, `OutboundRequest` |
| **하위·오류 DTO** | `<Pg><Name>Info` / `<Pg><Name>Detail`, 오류 `<Pg>ErrorResponse` (`*WebhookPayload`는 수신 웹훅 전용) | `MavewayPayCardInfo`, `MavewayPayErrorResponse` | 일반 응답 DTO에 `Payload` 접미사 |
| **코어 참조** | HTTP·인증·경로·액션 URI 검증·예외는 `v2.core.*` 재사용 | `RestClientFactory`, `BasicAuth` / `BearerAuth`, `PathSegmentValidator`, `ActionUriValidator` | `RestTemplate`, `WebClient`, `FeignClient` |

---

## 3. 단계별 구현 템플릿 (`MavewayPay` 예시)

### 3.1 설정 프로퍼티 (`MavewayPayProperties`)
- `@DefaultValue`로 기본값을 제공해 YAML 설정이 비어 있어도 기동 가능하게 작성합니다.
- 가맹점별 인증 키(`secretKey` 등)는 프로퍼티에 두지 않습니다.

```java
@ConfigurationProperties(prefix = "nebp.pg.v2.mavewaypay")
public record MavewayPayProperties(
        @DefaultValue(DEFAULT_BASE_URL) String baseUrl,
        @DefaultValue("5s") Duration connectTimeout,
        @DefaultValue("20s") Duration readTimeout
) {
    public static final String DEFAULT_BASE_URL = "https://api.mavewaypay.example";
    public static final Duration DEFAULT_CONNECT_TIMEOUT = Duration.ofSeconds(5);
    public static final Duration DEFAULT_READ_TIMEOUT = Duration.ofSeconds(20);

    public MavewayPayProperties {
        // http/https 스킴 및 connectTimeout/readTimeout 양수 검증
    }
}
```

### 3.2 격리 `RestClient` 설정 (`MavewayPayRestClientConfig`)
- 코어 `RestClientFactory.createClient(options, customizers)`(JSON 전용 시 `createJsonClient`도 동일)에 위임하며, 메서드 이름이 곧 기본 Bean 이름(`mavewayPayRestClient`)이 됩니다.
- PG 고유 민감 URI 패턴·헤더·필드는 `<Pg>Masking.MASKER`로 정의해 `RestClientOptions.of(..., masker)`, `RestClientOptions.xml(..., masker)` 또는 `RestClientOptions.formUrlEncoded(..., masker)`에 전달하고, API 버전 헤더가 필요하면 `.withDefaultHeaders(Map.of(...))`를 체이닝합니다.

```java
@Configuration
@EnableConfigurationProperties(MavewayPayProperties.class)
public class MavewayPayRestClientConfig {

    @Bean
    public RestClient mavewayPayRestClient(
            MavewayPayProperties props,
            ObjectProvider<RestClientCustomizer> customizers
    ) {
        RestClientOptions options = RestClientOptions.of(
                "MavewayPay",
                props.baseUrl(),
                props.connectTimeout(),
                props.readTimeout(),
                MavewayPayMasking.MASKER
        ).withDefaultHeaders(Map.of("X-Api-Version", "2024-06-01"));
        return RestClientFactory.createClient(options, customizers);
    }
}
```

### 3.3 불변 `record` 모델 (`request` / `response` / `model` 패키지)
- 최상위 요청은 `request`(`*Request`), 최상위 응답·오류 본문은 `response`(`*Response`), 중첩·공통 하위 객체는 `model`(`*Info`, `*Detail`) 패키지에 분리해 배치합니다(`dto` 단일 패키지 금지).
- 세 패키지의 모든 최상위 타입은 Java `record` + `@JsonIgnoreProperties(ignoreUnknown = true)`로 선언합니다 (`PgArchitectureTest` 자동 검증).
- 생략 가능한 선택 요청 필드에는 `@JsonInclude(JsonInclude.Include.NON_NULL)`을 적용합니다.
- 응답의 `List` 필드는 Compact Constructor에서 null-safe `List.copyOf(...)`로 방어적 복사합니다.
- 비밀값(`authKey`, `billingKey`, `accessToken` 등)을 가진 레코드는 반드시 `toString()`을 오버라이드해 `[MASKED]`로 출력합니다.

```java
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record MavewayPayApproveRequest(
        String mid,
        String tid,
        long amount
) {
}
```

### 3.4 공급사 예외 (`MavewayPayApiException` / `MavewayPayTransportException`)
- `ExternalApiException`과 `ExternalTransportException`을 상속해 상위 앱이 공통 예외 또는 PG 전용 예외(`matches(...)`)로 모두 분기할 수 있게 합니다.
- `MavewayPayTransportException`은 4-인자 `super(operation, maskedMessage, cause, MavewayPayMasking.MASKER)`를 호출해 메시지 마스킹과 `cause`·`suppressed` 재귀 정화를 코어에 위임합니다.

```java
public class MavewayPayApiException extends ExternalApiException {

    public MavewayPayApiException(HttpStatusCode httpStatus, String errorCode, String errorMessage) {
        super("MavewayPay API error [" + httpStatus.value() + "] " + errorCode + ": " + errorMessage,
                httpStatus, errorCode, errorMessage);
    }

    public boolean matches(MavewayPayErrorCode code) {
        return code != null && code.name().equals(getErrorCode());
    }
}
```

```java
public class MavewayPayTransportException extends ExternalTransportException {

    public MavewayPayTransportException(String operation, String maskedMessage, Throwable cause) {
        super(operation, maskedMessage, cause, MavewayPayMasking.MASKER);
    }

    public static MavewayPayTransportException from(String operation, RestClientException ex) {
        String rawMessage = (ex != null) ? ex.getMessage() : null;
        String message = "MavewayPay transport error during " + operation + ": "
                + MavewayPayMasking.MASKER.maskFreeText(rawMessage);
        Throwable root = (ex != null) ? ex.getCause() : null;
        return new MavewayPayTransportException(operation, message, root);
    }
}
```

### 3.5 클라이언트 5단계 메서드 표준 (`MavewayPayClient`)
각 메서드는 PG 공식 REST 엔드포인트와 1:1로 매핑하며 아래 5단계를 지킵니다.

1. **시그니처 순서 통일**: `(Auth auth, [String pathVar...], [RequestDto request], [String idempotencyKey]) -> ResponseDto` (PG 전용 식별자 예: `mid`는 Request DTO 또는 전용 파라미터로 전달)
2. **호출 전 Fail-Fast 검증**: `RestClientFactory.withBasicAuth`/`withBearerAuth`/`withAuth`로 인증 뷰(및 선택적 `baseUrlOverride`) 파생, 경로 변수는 `PathSegmentValidator.requireSafe(...)`, HATEOAS 전체 액션 링크(`_links`/`_actions`)는 `ActionUriValidator.requireSameOrigin(...)` / `requireAllowedUri(...)` 검증 후 `RestClient.uri(URI)` 호출, `Objects.requireNonNull(request, ...)` 확인
3. **멱등성 헤더 지원**: 상태 변경 API에서 PG 스펙이 지원할 때 `RestClientSupport.applyHeaderIfHasText(...)`로 비어 있지 않은 `idempotencyKey` 전달(CRLF 제어문자 차단)
4. **HTTP 오류 보존**: `.onStatus(HttpStatusCode::isError, this::handleErrorResponse)`에서 `<Pg>ApiException`으로 변환 (비정형 본문 `RestClientSupport.extractMaskedErrorText(..., MavewayPayMasking.MASKER)`)
5. **전송 장애 마스킹**: `RestClientSupport.execute(...)` / `executeVoid(...)`로 감싸 `RestClientException`을 `<Pg>TransportException`으로 변환

또한 클래스와 모든 API 호출 메서드 상단 Javadoc에는 **해당 PG 공식 API 레퍼런스 `@see <a href="...">...</a>` 링크**를 작성합니다(한글 등 비ASCII 앵커는 RFC 3986 퍼센트 인코딩 필수).

```java
@Component
public class MavewayPayClient {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public MavewayPayClient(
            @Qualifier("mavewayPayRestClient") RestClient restClient,
            ObjectMapper objectMapper
    ) {
        this.restClient = restClient;
        this.objectMapper = objectMapper;
    }

    /**
     * 메브웨이페이 결제를 승인하기 위해 {@code POST /v1/payments/approve}를 호출합니다.
     *
     * @param auth 스토어별 Bearer 인증 정보
     * @param tid PG 거래 식별자
     * @param request 승인 요청 DTO
     * @param idempotencyKey 멱등성 키(선택)
     * @return 승인 응답 {@link MavewayPayApproveResponse}
     * @see <a href="https://docs.mavewaypay.example/reference#approve">메브웨이페이 API 문서 - 결제 승인</a>
     */
    public MavewayPayApproveResponse approve(
            BearerAuth auth,
            String tid,
            MavewayPayApproveRequest request,
            String idempotencyKey
    ) {
        RestClient authenticatedClient = RestClientFactory.withBearerAuth(restClient, auth);
        String safeTid = PathSegmentValidator.requireSafe(tid, "tid");
        Objects.requireNonNull(request, "request must not be null");
        return RestClientSupport.execute(
                () -> authenticatedClient.post()
                        .uri("/v1/payments/{tid}/approve", safeTid)
                        .headers(headers -> RestClientSupport.applyHeaderIfHasText(
                                headers, "Idempotency-Key", idempotencyKey))
                        .body(request)
                        .retrieve()
                        .onStatus(HttpStatusCode::isError, this::handleErrorResponse)
                        .body(MavewayPayApproveResponse.class),
                ex -> MavewayPayTransportException.from("approve", ex)
        );
    }
}
```

---

## 4. 신규 PG 프로바이더 추가 병합 체크리스트

신규 PG(`v2.provider.<pg>`)를 구현한 뒤 `main` 병합 PR을 생성할 때는 [AGENTS.md](../AGENTS.md) **8.1 공통 12대 체크리스트**와 함께 아래 **신규 PG 프로바이더 추가 전용 10대 병합 체크리스트**를 모두 확인하고 통과해야 합니다.

### 4.1 10대 필수 점검 항목

1. **패키지 구조 및 `package-info.java` 완비**: `v2.provider.<pg>` 및 하위 `config`, `client`, `request`, `response`, `model`, `exception` 모든 패키지 디렉터리에 역할·아키텍처 경계를 설명하는 한글 `package-info.java`가 존재하며 빈 디렉터리나 `dto` 단일 패키지가 없는가? (`SourceDocumentationTest`, `PgArchitectureTest` 자동 검증)
2. **정식 PG사 접두사 통일 & `PgArchitectureTest` 규칙 등록**: 모든 최상위 타입이 결제수단·약칭과 혼동되지 않는 정식 PG사명(`<Pg>*`)으로 시작하고 `V2`가 없으며, `PgArchitectureTest`에 신규 프로바이더 접두사 검증 `@ArchTest`가 추가되었는가?
3. **프로퍼티 기본값 무설정 기동 & 격리 `RestClient` 구성**: `<Pg>Properties`가 `nebp.pg.v2.<pg>` prefix와 `@DefaultValue`(양수 타임아웃, `RestClientOptions.validateBaseUrl` 호스트·스킴 검증, 스토어 인증 키 미포함)를 제공해 YAML 설정 없이도 기동되며, `<Pg>RestClientConfig`가 전역 `RestClientCustomizer` 등록 없이 `RestClientFactory.createClient(...)`(또는 `createJsonClient(...)`)와 기본 Bean 이름(`<pg>RestClient`)으로 격리 구성되었는가?
4. **순수 1:1 엔드포인트 매핑 & 비즈니스 로직 완전 배제**: `<Pg>Client`가 원장 대조·결제수단 DB 저장·빌링키 암복호화·복합 조율·재시도 판단 없이 공식 REST 엔드포인트와 1:1 매핑되고, `(Auth auth, [pathVars...], [RequestDto], [idempotencyKey]) -> ResponseDto` 시그니처 순서 및 호출 전 Fail-Fast 검증(`RestClientFactory.withBasicAuth`/`withBearerAuth`/`withAuth`, `PathSegmentValidator.requireSafe`, `Objects.requireNonNull`)을 지키는가?
5. **멱등성 헤더 조건부 전송**: 상태 변경 API(`approve`/`confirm`/`chargeBilling`/`cancel` 등)가 PG 스펙의 멱등성 헤더를 지원할 때 비어 있지 않은 `idempotencyKey`에 한해 `RestClientSupport.applyHeaderIfHasText(...)`로 PG 규격 멱등 헤더를 전송하는가?
6. **요청·응답·모델 패키지 분리, 네이밍 대칭 & 역직렬화 안전성**: `request`(`<Pg><Action>Request`), `response`(`<Pg><Action>Response`, `<Pg>ErrorResponse`), `model`(중첩·공통 하위 객체 `<Pg><Name>Info`/`Detail`) 패키지로 분리되어(`Outbound`/`Payload` 미사용, 단방향 웹훅만 `*WebhookPayload`), 불변 `record` + `@JsonIgnoreProperties(ignoreUnknown = true)` + 선택 요청 필드 `@JsonInclude(JsonInclude.Include.NON_NULL)` + 응답 리스트 `List.copyOf(...)` 방어적 복사가 적용되었는가?
7. **공통 예외 계층 상속 및 원인 예외 트리(`cause`·`suppressed`) 민감정보 차단**: `<Pg>ApiException`(`ExternalApiException` 상속, `matches(...)` 헬퍼 제공)과 `<Pg>TransportException`(`ExternalTransportException` 상속, `RestClientSupport.execute` 변환 및 `<Pg>Masking.MASKER` 기반 `sanitizeCause` 재귀 제거)이 구현되었는가?
8. **신규 PG 민감정보 Zero-Leak 4대 경로 점검**: 새 PG 고유의 인증 헤더, 민감 URI 패턴·필드/태그(`<Pg>Masking.MASKER`를 `RestClientOptions`, 오류 파서, 전송 예외에 공통 주입), JSON·XML·자유 텍스트, 민감 필드를 보유한 요청/응답 `record`의 `toString()` `[MASKED]` 오버라이드가 모두 적용되었는가?
9. **공식 API 레퍼런스 `@see` Javadoc & SRP·복잡도 한도 준수**: 모든 클래스·레코드·열거형·메서드·생성자의 한글 Javadoc과 공식 문서 `@see <a href="...">`(비ASCII 앵커 RFC 3986 퍼센트 인코딩)가 작성되었고, 파일 ≤ **320줄**, 클래스당 메서드·생성자 ≤ **12개**, 메서드 본문 ≤ **45줄**, McCabe 순환 복잡도 ≤ **10** 한도를 지키는가(엔드포인트 다수 시 역할별 `*Client` 분리)?
10. **슬라이스·컨텍스트 테스트 및 사용 설명서 동기화**: `@RestClientTest(<Pg>Client.class)`(멀티 스토어 인증 헤더 분리, `unknown` JSON 필드 무시, 경로 탐색 차단, `4xx`/`5xx` 에러 파싱, 타임아웃 전송 예외 및 로그 마스킹 검증), `PgContextBindingTest`(YAML 무설정 기본값 기동·기본 Bean 이름 등록 검증), `docs/providers/<pg>.md` 사용 설명서 작성 및 `README.md` 문서 가이드 표 연결이 함께 완료되었는가?

### 4.2 PR 본문 복사용 점검표 템플릿

신규 PG 추가 PR을 열 때 아래 마크다운 체크리스트를 PR 본문에 복사해 자가 점검 결과를 기록합니다. (공통 12대 체크리스트는 [AGENTS.md](../AGENTS.md) 8.1을 함께 첨부합니다.)

````markdown
## 신규 PG 프로바이더 추가 병합 체크리스트 (`v2.provider.<pg>`)

- [ ] **1. 패키지 · `package-info.java`**: `v2.provider.<pg>` 및 `config`, `client`, `request`, `response`, `model`, `exception` 하위 패키지 전체에 한글 `package-info.java` 작성 및 빈 디렉터리·`dto` 단일 패키지 없음
- [ ] **2. 정식 PG사 접두사 · `PgArchitectureTest`**: 모든 최상위 타입 `<Pg>*` 접두사 통일(`V2` 미포함) 및 `PgArchitectureTest`에 신규 `@ArchTest` 접두사 규칙 등록
- [ ] **3. 프로퍼티 · 격리 `RestClient`**: `<Pg>Properties` (`nebp.pg.v2.<pg>`, `@DefaultValue` 무설정 기동, 시크릿 키 미포함) 및 `<Pg>RestClientConfig` (`RestClientFactory.createClient`/`createJsonClient`, 기본 Bean 이름 `<pg>RestClient`) 구성
- [ ] **4. 순수 1:1 Client · Fail-Fast**: 비즈니스 로직 배제, `(Auth, [pathVars], [RequestDto], [idempotencyKey])` 시그니처 순서, `RestClientFactory.withBasicAuth`/`withBearerAuth`/`withAuth` + `PathSegmentValidator.requireSafe` + `Objects.requireNonNull` 검증
- [ ] **5. 멱등성 헤더**: 상태 변경 API에서 비어 있지 않은 `idempotencyKey` 전달 시 `RestClientSupport.applyHeaderIfHasText`로 PG 규격 멱등 헤더 전송
- [ ] **6. 요청·응답·모델 분리 · 불변 `record`**: `request`(`*Request`) / `response`(`*Response`) / `model`(`*Info`, `*Detail`) 분리(`Outbound`/`Payload` 미사용), `@JsonIgnoreProperties(ignoreUnknown = true)`, 선택 요청 필드 `@JsonInclude(NON_NULL)`, 응답 리스트 `List.copyOf`
- [ ] **7. 공통 예외 · `cause` 트리 차단**: `<Pg>ApiException` (`ExternalApiException` 상속) 및 `<Pg>TransportException` (`ExternalTransportException` 상속, `RestClientSupport.execute` 및 `sanitizeCause` 재귀 제거) 구현
- [ ] **8. Zero-Leak 4대 마스킹**: 인증 헤더, 민감 URI·JSON/XML 필드(`<Pg>Masking.MASKER` 공통 주입), 민감 `record`의 `toString()` `[MASKED]` 오버라이드 완료
- [ ] **9. `@see` Javadoc · 복잡도 한도**: 한글 Javadoc + 공식 API `@see` 링크(RFC 3986 퍼센트 인코딩) 작성 및 `CodeComplexityTest` 한도(파일 ≤320줄, 메서드 ≤12개/45줄, CC ≤10) 준수
- [ ] **10. 테스트 · 사용 설명서 동기화**: `@RestClientTest` + `PgContextBindingTest` 추가, `docs/providers/<pg>.md` 작성 및 `README.md` 문서 가이드 연결 완료

### 빌드 검증 결과
- `./gradlew clean build` 통과 (`PgArchitectureTest`, `SourceDocumentationTest`, `CodeComplexityTest`, `:javadoc` 포함)
````

