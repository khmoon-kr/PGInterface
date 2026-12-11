# PGInterface v2 — 토스페이먼츠 v2 백엔드 API 연동 라이브러리

**Java 17** 및 **Spring Boot 3.3.13** 기반의 **순수 PG API 클라이언트 SDK 라이브러리**(`com.nebp.pginterface.v2`)입니다.  
사내 기존 레거시(`com.nebp.pginterface.tosspayments`)와 동일 애플리케이션 컨텍스트에 공존할 수 있도록 패키지와 Spring Bean 이름(`v2*`), 설정 프로퍼티(`nebp.pg.v2.*`), `RestClient` 인스턴스를 완전히 분리했습니다.

```text
[페이먼트 / 배치 / 어드민 애플리케이션]  ← 원장 검증, 결제수단 DB 저장·암복호화, PG/액션 어댑터
                 │
                 ▼
[PGInterface v2]                         ← 1:1 PG API 호출, DTO 직렬화/역직렬화, 마스킹 로깅, API/전송 예외
                 │
                 ▼
[TossPayments REST API]
```

- HTTP 클라이언트는 **Spring `RestClient` 전용**(`RestTemplate`, `WebClient`, `FeignClient` 미사용)
- 일반 라이브러리 JAR(`bootJar` 비활성화, `AutoConfiguration` 미사용, `src/main/resources/application.yml` 미포함)

## 패키지 구조

### 1. 공통 계층 (`com.nebp.pginterface.v2.core`) — PG·도메인 독립 HTTP/보안 인프라
- `http`: `RestClientFactory`, `RestClientOptions`, `RestClientLoggingInterceptor`, `HttpAuth`(`BasicAuth`, `BearerAuth`) — 타임아웃·JSON 헤더·커스터마이저 격리가 적용된 기반 `RestClient` 생성, 요청 단위 동적 `Basic`/`Bearer` 인증 파생 및 마스킹 로깅
- `exception`: `PgApiException`, `PgTransportException` — PG 서버 HTTP `4xx`/`5xx` 예외 및 마스킹된 전송 장애 예외 기본 클래스
- `support`: `SensitiveDataMasker`, `PathSegmentValidator` — `Authorization`(`Basic`/`Bearer`) 헤더, `/v1/billing/[MASKED]` 경로, JSON 민감 필드·예외 메시지 마스킹 및 경로 세그먼트 검증

### 2. 토스페이먼츠 공급사 계층 (`com.nebp.pginterface.v2.provider.tosspayments`)
- `config`: `TossPaymentsProperties` (`nebp.pg.v2.tosspayments` 공통 URL·타임아웃), `TossPaymentsRestClientConfig` (`RestClientFactory`로 `v2TossPaymentsRestClient` 전용 빌드)
- `client.TossPaymentsClient` (`v2TossPaymentsClient`): 5개 토스페이먼츠 API와 1:1 매칭
  - `confirm` (`POST /v1/payments/confirm`)
  - `issueBillingKey` (`POST /v1/billing/authorizations/issue`)
  - `chargeBilling` (`POST /v1/billing/{billingKey}`)
  - `cancel` (`POST /v1/payments/{paymentKey}/cancel`)
  - `getPaymentByOrderId` (`GET /v1/payments/orders/{orderId}`)
- `dto`: `@JsonIgnoreProperties(ignoreUnknown = true)` 기반 불변 `record` DTO (`TossPaymentsConfirmRequest`, `TossPaymentsPaymentResponse`, `TossPaymentsBillingIssueRequest`, `TossPaymentsBillingIssueResponse`, `TossPaymentsBillingChargeRequest`, `TossPaymentsCancelRequest` 등)
- `exception`: `TossPaymentsApiException`(`PgApiException` 하위), `TossPaymentsTransportException`(`PgTransportException` 하위), `TossPaymentsErrorCode`

## 사내 프로젝트 적용 방법

1. **소스 복사 또는 라이브러리 의존**: `src/main/java/com/nebp/pginterface/v2` 디렉터리를 사내 프로젝트로 복사하거나 JAR(`build/libs/pg-interface-0.1.0-SNAPSHOT.jar`)로 참조합니다.
   - 사내 `@SpringBootApplication` 스캔 범위가 `com.nebp.pginterface` 이하라면 별도 설정 없이 v2 Bean들이 스캔됩니다.
2. **레거시 공존 설계**:
   - 모든 Bean에 `v2*` 명시적 이름 부여(`v2TossPaymentsRestClient`, `v2TossPaymentsClient`, `v2TossPaymentsRestClientConfig`)
   - 전역 `RestClientCustomizer`를 등록하지 않고 독립 `RestClient` 인스턴스를 빌드하므로 타 모듈 `RestClient` 설정에 영향을 주지 않습니다.

## 사내 `application.yml` 설정 및 호출 예시

멀티 스토어 환경에서는 가맹점별 `secretKey`를 `application.yml`에 고정하지 않고 공통 URL·타임아웃만 설정합니다.

```yaml
nebp:
  pg:
    v2:
      tosspayments:
        base-url: https://api.tosspayments.com
        connect-timeout: 5s
        read-timeout: 20s
```

페이먼트·배치·어드민 애플리케이션의 어댑터/서비스 계층에서는 스토어별 `BasicAuth`와 요청 DTO를 조립해 `TossPaymentsClient`를 직접 호출하고, 반환된 DTO 또는 예외를 비즈니스 규칙에 맞게 처리합니다.

```java
BasicAuth storeAuth = BasicAuth.of(storeSecretKey);

try {
    TossPaymentsPaymentResponse response = tossPaymentsClient.confirm(
            storeAuth,
            new TossPaymentsConfirmRequest(paymentKey, orderId, amount),
            orderId
    );
    // 상위 페이먼트 앱에서 원장 금액(response.totalAmount()) 및 status("DONE") 검증·반영
} catch (TossPaymentsApiException ex) {
    if (ex.matches(TossPaymentsErrorCode.ALREADY_PROCESSED_PAYMENT)) {
        TossPaymentsPaymentResponse existing = tossPaymentsClient.getPaymentByOrderId(storeAuth, orderId);
        // 기존 승인 결과 기반 멱등 처리
    } else if (ex.is5xxServerError()) {
        // 미확정(UNKNOWN) 적재 후 배치 대사 대상으로 전환
    } else {
        // 4xx 에러 코드 기반 비즈니스 예외 매핑
    }
} catch (TossPaymentsTransportException ex) {
    // 타임아웃·네트워크 장애 시 즉시 실패 확정하지 않고 미확정(UNKNOWN) 적재
}
```

## 빌드 및 테스트

```bash
./gradlew clean build
```

## 개발 및 리뷰 규칙

- 라이브러리 설계·보안·예외 처리·Javadoc 문서화·복잡도 규칙과 PR 12대 병합 체크리스트는 [AGENTS.md](./AGENTS.md)를 참고하세요(`PgArchitectureTest`, `SourceDocumentationTest`, `CodeComplexityTest`, `javadoc` 태스크로 자동 검증 포함).
