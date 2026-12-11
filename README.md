# PGInterface v2 — 토스페이먼츠 v2 백엔드 API 연동 라이브러리

**Java 17** 및 **Spring Boot 3.3.13** 기반 라이브러리 모듈(`com.nebp.pginterface.v2`)입니다.  
사내 기존 레거시(`com.nebp.pginterface.tosspayments`)와 동일 애플리케이션 컨텍스트에 공존할 수 있도록 패키지와 Spring Bean 이름(`v2*`), 설정 프로퍼티(`nebp.pg.v2.*`), `RestClient` 인스턴스를 완전히 분리했습니다.

- HTTP 클라이언트는 **Spring `RestClient` 전용**(`RestTemplate`, `WebClient`, `FeignClient` 미사용)
- 일반 라이브러리 JAR(`bootJar` 비활성화, `AutoConfiguration` 미사용, `src/main/resources/application.yml` 미포함)

## 패키지 구조

### 1. 공통 계층 (`com.nebp.pginterface.v2.core`) — PG 독립 영역
- `config.PgCoreConfig`: `v2BillingKeyCrypto`, `v2SavedPaymentMethodPort` 기본 Bean 등록 (`@ConditionalOnMissingBean` 적용)
- `domain`: `PgCredentials`(요청별 동적 인증 키), `PaymentMethodType`(PG 독립 결제수단 인터페이스), `PaymentExecutionResult`, `SavedPaymentMethod`, `SavedPaymentMethodPort`, `InMemorySavedPaymentMethodRepository`
- `security`: `BillingKeyCrypto`, `AesGcmBillingKeyCrypto` (AES-256-GCM 암복호화)
- `exception`: `PgBusinessException`, `PaymentAmountMismatchException`, `PaymentErrorAction`
- `support.SensitiveDataMasker`: `Authorization` 헤더, `/v1/billing/[MASKED]` 경로, JSON 내 민감 필드 마스킹

### 2. 토스페이먼츠 공급사 계층 (`com.nebp.pginterface.v2.provider.tosspayments`)
- `domain`: `TossPaymentsMethodType` (`TOSSPAY`, `QUICK_TRANSFER` 및 빌링 지원 여부 정의)
- `config`: `TossPaymentsProperties` (`nebp.pg.v2.tosspayments` 공통 URL·타임아웃), `TossPaymentsRestClientConfig` (`v2TossPaymentsRestClient` 전용 빌드), `TossPaymentsLoggingInterceptor`
- `client.TossPaymentsClient` (`v2TossPaymentsClient`): 요청별 `PgCredentials` 기반 Basic 인증 주입 및 `confirm`, `issueBillingKey`, `chargeBilling`, `cancel`, `getPaymentByOrderId`
- `adapter.TossPaymentsAdapter` (`v2TossPaymentsAdapter`): 단일 책임 협력 클래스(`TossPaymentsValidator`, `TossPaymentsBillingKeyManager`, `TossPaymentsResponseMapper`, `TossPaymentsErrorTranslator`) 조합 및 직접 실행 API(`confirm`, `registerMethod`, `registerMethodAndCharge`, `chargeSavedMethod`, `cancel`, `reconcileByOrderId`) 제공
- `dto` / `exception`: `@JsonIgnoreProperties(ignoreUnknown = true)` DTO 및 `TossPaymentsApiException`, `TossPaymentsErrorCode`

## 사내 프로젝트 적용 방법

1. **소스 복사 또는 라이브러리 의존**: `src/main/java/com/nebp/pginterface/v2` 디렉터리를 사내 프로젝트로 복사하거나 JAR(`build/libs/pg-interface-0.1.0-SNAPSHOT.jar`)로 참조합니다.
   - 사내 `@SpringBootApplication` 스캔 범위가 `com.nebp.pginterface` 이하라면 별도 설정 없이 v2 Bean들이 스캔됩니다.
2. **레거시 공존 설계**:
   - 모든 Bean에 `v2*` 명시적 이름 부여(`v2TossPaymentsRestClient`, `v2TossPaymentsClient`, `v2TossPaymentsAdapter`, `v2BillingKeyCrypto`, `v2SavedPaymentMethodPort`, `v2PgCoreConfig`, `v2TossPaymentsRestClientConfig`)
   - 전역 `RestClientCustomizer`를 등록하지 않고 독립 `RestClient` 인스턴스를 빌드하므로 타 모듈 `RestClient` 설정에 영향을 주지 않습니다.
3. **운영 커스터마이징(선택)**:
   - DB 영속화가 필요하면 `SavedPaymentMethodPort` 구현체(JPA 등)를 Bean으로 등록하면 기본 인메모리 구현이 자동으로 대체됩니다.
   - KMS 등을 사용하려면 `BillingKeyCrypto` 구현체를 Bean으로 등록하면 기본 AES-GCM 구현이 대체됩니다.

## 사내 `application.yml` 설정 및 멀티 스토어 호출 예시

멀티 스토어 환경에서는 가맹점별 `secretKey`를 `application.yml`에 고정하지 않고 공통 URL·타임아웃 및 암호화 키만 설정합니다.

```yaml
nebp:
  pg:
    v2:
      security:
        encryption-key: ${NEBP_PG_V2_ENCRYPTION_KEY} # Base64 인코딩 16/24/32 bytes AES 키
      tosspayments:
        base-url: https://api.tosspayments.com
        connect-timeout: 5s
        read-timeout: 20s
```

요청 시점에는 앞단(EVP 서비스)에서 스토어에 해당하는 키를 조회해 `PgCredentials`와 함께 `TossPaymentsAdapter` 메서드를 직접 호출합니다.

```java
PgCredentials storeCredentials = PgCredentials.ofSecretKey(storeSecretKey);

PaymentExecutionResult result = tossPaymentsAdapter.confirm(
        storeCredentials,
        TossPaymentsMethodType.TOSSPAY,
        paymentKey,
        orderId,
        expectedAmount,
        amount
);
```

## 빌드 및 테스트

```bash
./gradlew clean build
```

## 개발 및 리뷰 규칙

- 라이브러리 설계·보안·결제 정합성·Javadoc 문서화·단일 책임/복잡도 규칙과 PR 12대 병합 체크리스트는 [AGENTS.md](./AGENTS.md)를 참고하세요(`PgArchitectureTest`, `SourceDocumentationTest`, `CodeComplexityTest`, `javadoc` 태스크로 자동 검증 포함).
