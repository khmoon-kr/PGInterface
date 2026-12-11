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

## 2. 아키텍처 경계 및 레거시 공존 규칙 (JLBP-2, JLBP-6)

- **패키지 계층 분리**:
  - `com.nebp.pginterface.v2.core.*`: PG 독립 공통 도메인, 포트, 예외, 암복호화, 마스킹 유틸리티
  - `com.nebp.pginterface.v2.provider.<pg>.*`: 특정 PG사 전용 설정, HTTP 클라이언트, DTO, 어댑터
- **의존성 단방향 원칙**: `v2.core`는 절대로 `v2.provider.*`를 import하거나 특정 PG DTO를 Public 반환 타입에 노출하지 않는다(`PaymentExecutionResult.rawResponseAs(Class<T>)` 패턴 사용).
- **레거시 공존 (`v2*` 네임스페이스 격리)**:
  - 사내 레거시(`com.nebp.pginterface.tosspayments.*`)와 동일 Spring 컨텍스트에 공존하므로, 모든 `@Configuration`, `@Bean`, `@Component`, `@Service`에는 반드시 **`"v2..."`로 시작하는 명시적 Bean 이름**을 지정한다.
  - 설정 프로퍼티는 `nebp.pg.v2.*` prefix만 사용한다.
  - 영속화·암호화 등 인프라 확장 포트(`BillingKeyCrypto`, `SavedPaymentMethodPort`)는 `@ConditionalOnMissingBean`으로 등록해 호스트 앱의 JPA/KMS Bean으로 즉시 대체할 수 있게 한다.
- **클래스명 네이밍 원칙**: 패키지 경로(`com.nebp.pginterface.v2.*`)로 세대가 구분되므로, 클래스·인터페이스·레코드·열거형 이름에는 `V2` 명칭을 포함하지 않는다(예: `V2PgCoreConfig` 금지 → `PgCoreConfig` 사용, `PgArchitectureTest` 자동 검증). 단, 레거시 충돌 방지를 위한 Spring Bean 이름(`"v2..."`)과 설정 prefix(`nebp.pg.v2.*`)는 유지한다.

---

## 3. HTTP 클라이언트 설계 규칙 (Spring `RestClient` & Azure SDK 기준)

- **클라이언트 단일화**: **`org.springframework.web.client.RestClient`만** 사용한다. `RestTemplate`, `WebClient`, `FeignClient` 사용을 금지한다.
- **호스트 앱 비침투 격리**:
  - 전역 `RestClientCustomizer` Bean을 등록하지 않는다.
  - 공급사 설정 클래스(`TossPaymentsRestClientConfig`) 내부에서 전용 `RestClient.Builder`를 생성해 `@Bean("v2<Pg>RestClient")`를 만들고 `@Qualifier`로 주입한다.
  - 주입받은 `ObjectProvider<RestClientCustomizer>`는 `requestFactory` 설정 직후, 그리고 `.baseUrl(...)` / `.defaultHeaders(...)` / `.requestInterceptor(...)` 지정 **이전에** 적용해 `@RestClientTest`의 `MockServerRestClientCustomizer`는 수용하되 외부 커스터마이저가 인증 헤더·Base URL을 덮어쓰지 못하게 한다.
- **필수 타임아웃 및 설정 검증**:
  - `connectTimeout`과 `readTimeout`은 모두 양수(`> 0`)여야 하며 `baseUrl`은 `http`/`https` 스킴을 검증한다.
- **경로 변수(Path Segment) 검증**:
  - URI 경로에 삽입되는 `paymentKey`, `billingKey`, `orderId` 등은 HTTP 호출 전 `null`/공백, `/`, `\`, `..`, 제어문자 포함 여부를 검증한다.

---

## 4. DTO 및 역직렬화 유연성 규칙

- **불변 레코드 & Forward-Compatibility**:
  - 외부 API 요청/응답 DTO는 모두 Java `record`로 작성하고 `@JsonIgnoreProperties(ignoreUnknown = true)`를 반드시 부여한다.
  - 응답 DTO의 컬렉션 필드는 Compact Constructor에서 `List.copyOf(...)`로 방어적 복사한다(`null` 허용 시 null-safe 유지).
  - 선택 요청 필드는 `@JsonInclude(JsonInclude.Include.NON_NULL)`을 사용해 불필요한 `null` 직렬화를 방지한다(예: 전액 취소 시 `cancelAmount` 생략).

---

## 5. 결제 정합성·멱등성·장애 복구 규칙 (Stripe / PG 표준)

- **이중 금액·상태 검증**:
  1. **호출 전**: 원장 기대 금액(`expectedAmount`)과 요청 금액(`amount`)이 양수이며 정확히 일치하지 않으면 PG 호출 없이 즉시 `PaymentAmountMismatchException`을 발생시킨다.
  2. **호출 및 멱등 조회 후**: 응답 `totalAmount`와 `expectedAmount` 불일치 시 `PaymentAmountMismatchException`을 발생시키고, `status`가 `DONE`인지 확인한다(`ABORTED`/`EXPIRED` 등 종결 실패 상태는 즉시 승인 처리 금지).
- **멱등성 보장**:
  - 상태 변경 POST API(`confirm`, `billing/{billingKey}`, `cancel`)는 `Idempotency-Key` 헤더를 전달한다.
  - `ALREADY_PROCESSED_PAYMENT` 수신 시 `GET /v1/payments/orders/{orderId}`로 실제 거래를 조회해 금액·상태 검증 후 멱등 처리한다.
- **미확정 상태(Timeout / `5xx`) 안전성**:
  - `confirm`, `chargeBilling`, `cancel` 중 `ResourceAccessException` 또는 HTTP `5xx` 발생 시 **절대 실패로 확정하지 않고** `PaymentResultStatus.UNKNOWN` / `ReconcileState.PENDING_RECONCILE`을 반환해 대사(`reconcileByOrderId`) 대상으로 넘긴다.
- **4xx 비즈니스 예외 매핑**:
  - `INVALID_BILLING_KEY`, `DELETED_BILLING_KEY` 발생 시 해당 `SavedPaymentMethod` 상태를 `INACTIVE`로 전환한 뒤 재시도 불가(`retryable = false`) 예외를 발생시킨다.

---

## 6. 보안 및 민감정보 비노출 (Zero-Leak Policy)

- **4대 누출 경로 완전 차단**:
  1. HTTP 헤더: `Authorization` 헤더는 `Basic [MASKED]`로만 로깅한다.
  2. URI 경로: `/v1/billing/{billingKey}` 로깅 및 예외 메시지 기록 시 `/v1/billing/[MASKED]`로 마스킹한다(`/v1/billing/authorizations/...` 제외).
  3. JSON 본문 및 자유 텍스트: `billingKey`, `secretKey`, `authKey` 필드는 로그 및 `SensitiveDataMasker.maskFreeText(...)`(예: `ResourceAccessException.getMessage()` → `unresolvedReason`)에서 반드시 치환한다.
  4. `toString()` 차단: `secretKey`, `encryptionKey`, `billingKey`, `encryptedBillingKey`, `authKey`를 보유한 모든 `record`/도메인 모델은 `toString()`을 오버라이드해 `[MASKED]`로 출력한다.
- **저장 시 암호화**: 평문 `billingKey`는 저장소(`SavedPaymentMethodPort`)에 전달하기 전에 반드시 `BillingKeyCrypto`로 암호화한다.

---

## 7. PR / 코드 리뷰 10대 체크리스트

코드 변경 후 아래 항목을 확인하고, 전체 테스트 및 아키텍처 테스트(`PgArchitectureTest`)를 통과해야 한다.

1. `src/main`이 `spring-boot-starter-web`이나 `application.yml`, `@SpringBootApplication`을 포함하지 않는가?
2. `v2.core`가 `v2.provider.*`를 참조하지 않으며, 클래스명에 `V2`가 포함되지 않는가? (`PgArchitectureTest` 자동 검증)
3. 모든 Spring Bean이 `"v2..."` 명시적 이름과 `nebp.pg.v2.*` 프로퍼티를 사용하는가? (`PgArchitectureTest` 자동 검증)
4. `RestTemplate`, `WebClient`, `FeignClient`가 전혀 사용되지 않았는가? (`PgArchitectureTest` 자동 검증)
5. 모든 `provider..dto` 클래스가 `record` + `@JsonIgnoreProperties(ignoreUnknown = true)`인가? (`PgArchitectureTest` 자동 검증)
6. 외부 HTTP 클라이언트에 양수 `connectTimeout` / `readTimeout`이 명시되었는가?
7. Path Variable 입력값에 대한 공백·경로 탐색(`..`, `/`, `\`) 검증이 있는가?
8. PG 호출 전 원장 금액 검증과 PG 응답(및 멱등 조회 응답) 후 금액·상태 재검증이 모두 존재하는가?
9. Timeout / `5xx` 시 실패 확정이 아닌 `UNKNOWN`(`PENDING_RECONCILE`)으로 안전하게 반환되는가?
10. 헤더, URI 경로, JSON 바디, 예외 메시지(`unresolvedReason`), `toString()`, 저장소 어디에도 평문 비밀값이 남지 않는가?

### 필수 검증 명령

```bash
./gradlew clean build
```

---

## 8. 브랜치 전략 및 PR 워크플로우 규칙

- **`main` 직접 커밋/푸시 금지**: 모든 기능 추가·수정·리팩터링·문서 작업은 목적별 별도 브랜치(`feat/*`, `fix/*`, `refactor/*`, `chore/*`, `docs/*`)를 생성해 작업한다.
- **PR 생성 전 변경점(Diff) 필수 리뷰**:
  1. PR을 열기 전 반드시 `git diff origin/main...HEAD`(또는 전체 스테이징 변경점)를 위 **7장 10대 체크리스트**와 대조해 변경점 셀프 리뷰를 수행한다.
  2. `./gradlew clean build`를 실행해 컴파일, 단위/슬라이스 테스트, `PgArchitectureTest`가 모두 통과하는지 검증한다.
  3. 셀프 리뷰에서 발견된 누락·위반 사항은 PR 생성 전에 즉시 수정하고 재검증한다.
- **PR 생성 및 리뷰 요청**:
  1. 검증이 완료된 작업 브랜치를 원격에 푸시(`git push -u origin <branch>`)한다.
  2. `gh pr create --base main --head <branch>`로 PR을 생성하며, PR 본문에 **변경 요약**, **PR 전 변경점 리뷰 결과(10대 체크리스트 점검표)**, **테스트/빌드 검증 결과**를 포함해 리뷰를 요청한다.

