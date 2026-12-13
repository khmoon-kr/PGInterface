# 신규 PG 프로바이더 확장 가이드

이 문서는 `com.nebp.pginterface.v2` 라이브러리에 새로운 PG 프로바이더(예: `MavewayPay`)를 추가할 때 반드시 따라야 할 **패키지 구성, 네이밍 규칙, 5단계 메서드 작성 표준, 코드 템플릿 및 검증 절차**를 정리한 개발자 가이드입니다.

- 전체 아키텍처·리뷰 규칙 원문: [AGENTS.md](../AGENTS.md)
- 공통 코어 컴포넌트 사용법: [공통 사용 설명서](./common-usage-guide.md)

---

## 1. 표준 패키지 디렉터리 구조

신규 PG 프로바이더는 `com.nebp.pginterface.v2.provider.<pg>` 아래에 4개 하위 패키지로 구성합니다.  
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
 ├── dto/
 │    ├── package-info.java
 │    ├── MavewayPayApproveRequest.java
 │    ├── MavewayPayApproveResponse.java
 │    └── MavewayPayErrorResponse.java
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
| **코어 참조** | HTTP·인증·경로검증·예외는 `v2.core.*` 재사용 | `RestClientFactory`, `BasicAuth` / `BearerAuth`, `PathSegmentValidator` | `RestTemplate`, `WebClient`, `FeignClient` |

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
- 코어 `RestClientFactory.createJsonClient(options, customizers)`에 위임하며, 메서드 이름이 곧 기본 Bean 이름(`mavewayPayRestClient`)이 됩니다.
- PG 고유 민감 URI 경로가 있다면 `new RestClientOptions(...)` 마지막 인자에 커스텀 URI 마스커를 전달합니다.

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
                props.readTimeout()
        );
        return RestClientFactory.createJsonClient(options, customizers);
    }
}
```

### 3.3 불변 `record` DTO (`dto` 패키지)
- 모든 최상위 DTO는 Java `record` + `@JsonIgnoreProperties(ignoreUnknown = true)`로 선언합니다 (`PgArchitectureTest` 자동 검증).
- 생략 가능한 선택 요청 필드에는 `@JsonInclude(JsonInclude.Include.NON_NULL)`을 적용합니다.
- 응답의 `List` 필드는 Compact Constructor에서 null-safe `List.copyOf(...)`로 방어적 복사합니다.
- 비밀값(`authKey`, `billingKey`, `accessToken` 등)을 가진 DTO는 반드시 `toString()`을 오버라이드해 `[MASKED]`로 출력합니다.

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
- `PgApiException`과 `PgTransportException`을 상속해 상위 앱이 공통 예외 또는 PG 전용 예외(`matches(...)`)로 모두 분기할 수 있게 합니다.
- `MavewayPayTransportException.from(...)`에서는 원인 예외(`cause`) 메시지가 `SensitiveDataMasker.maskFreeText(...)`로 바뀌는 민감 문자열을 포함하면 `cause`를 `null`로 제거해야 합니다.

```java
public class MavewayPayApiException extends PgApiException {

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
public class MavewayPayTransportException extends PgTransportException {

    public MavewayPayTransportException(String operation, String maskedMessage, Throwable cause) {
        super(operation, maskedMessage, cause);
    }

    public static MavewayPayTransportException from(String operation, RestClientException ex) {
        String rawMessage = (ex != null) ? ex.getMessage() : null;
        String message = "MavewayPay transport error during " + operation + ": "
                + SensitiveDataMasker.maskFreeText(rawMessage);
        Throwable root = (ex != null) ? ex.getCause() : null;
        Throwable safeCause = isSafeCause(root) ? root : null;
        return new MavewayPayTransportException(operation, message, safeCause);
    }

    private static boolean isSafeCause(Throwable cause) {
        if (cause == null) {
            return false;
        }
        String causeMessage = cause.getMessage();
        return causeMessage == null || causeMessage.equals(SensitiveDataMasker.maskFreeText(causeMessage));
    }
}
```

### 3.5 클라이언트 5단계 메서드 표준 (`MavewayPayClient`)
각 메서드는 PG 공식 REST 엔드포인트와 1:1로 매핑하며 아래 5단계를 지킵니다.

1. **시그니처 순서 통일**: `(Auth auth, [String pathVar...], [RequestDto request], [String idempotencyKey]) -> ResponseDto` (PG 전용 식별자 예: `mid`는 Request DTO 또는 전용 파라미터로 전달)
2. **호출 전 Fail-Fast 검증**: `RestClientFactory.withBasicAuth`/`withBearerAuth`로 인증 뷰 파생, `PathSegmentValidator.requireSafe(...)` 경로 검증, `Objects.requireNonNull(request, ...)` 확인
3. **멱등성 헤더 지원**: 상태 변경 API에서 PG 스펙이 지원할 때 비어 있지 않은 `idempotencyKey` 전달
4. **HTTP 오류 보존**: `.onStatus(HttpStatusCode::isError, this::handleErrorResponse)`에서 `<Pg>ApiException`으로 변환 (비정형 본문 `SensitiveDataMasker.maskFreeText(...)` 마스킹)
5. **전송 장애 마스킹**: `executeRequest("operation", () -> ...)`로 감싸 `RestClientException`을 `<Pg>TransportException`으로 변환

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
        return executeRequest("approve", () -> authenticatedClient.post()
                .uri("/v1/payments/{tid}/approve", safeTid)
                .headers(headers -> applyIdempotencyKey(headers, idempotencyKey))
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::handleErrorResponse)
                .body(MavewayPayApproveResponse.class));
    }
}
```

---

## 4. 마스킹 · 복잡도 · 테스트 체크리스트

신규 PG를 추가한 뒤 PR을 생성하기 전 아래 항목을 반드시 완료합니다.

1. **`SensitiveDataMasker` 확인**: 새 PG의 인증 헤더, 민감 URI 패턴, JSON 비밀 필드(`secret`, `pin` 등)가 있다면 `SensitiveDataMasker` 또는 `RestClientOptions.uriMasker`에 마스킹 규칙을 추가합니다.
2. **`PgArchitectureTest` 규칙 등록**: 신규 프로바이더 패키지 최상위 타입이 `<Pg>*` 접두사로 시작하는지 검증하는 `@ArchTest` 규칙을 추가합니다.
3. **`CodeComplexityTest` 한도 준수**: 프로덕션 소스 파일 ≤ **320줄**, 클래스당 메서드·생성자 ≤ **12개**, 메서드 본문 ≤ **45줄**, McCabe 순환 복잡도 ≤ **10**. (엔드포인트가 많다면 `*PaymentClient`, `*BillingClient` 등으로 분리합니다.)
4. **`@RestClientTest` 슬라이스 테스트 작성**: 멀티 스토어 인증 헤더 분리, `unknown` JSON 필드 무시, 경로 탐색 차단, `4xx`/`5xx` 에러 파싱, 타임아웃 전송 예외 및 로그 마스킹 검증 테스트를 작성합니다.
5. **최종 빌드 검증**: `./gradlew clean build`로 단위/슬라이스 테스트, `PgArchitectureTest`, `SourceDocumentationTest`, `CodeComplexityTest`, `:javadoc` (`-Xdoclint:syntax,html,reference`) 전체 통과를 확인합니다.
