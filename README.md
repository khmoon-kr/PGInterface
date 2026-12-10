# PGInterface — 토스페이먼츠 v2 백엔드 API 연동

Java 21 및 Spring Boot 3.4 기반의 토스페이먼츠 v2 백엔드 연동 모듈입니다.  
HTTP 클라이언트는 **Spring `RestClient` 전용**(`RestTemplate`, `WebClient`, `FeignClient` 미사용)으로 구현되어 있으며 Basic Authentication(`Base64(secretKey + ":")`)을 사용합니다.

## 패키지 구조

- `com.ebp.pginterface.tosspayments.config`
  - `TossPaymentsProperties`: `toss.payments.*` 설정 바인딩(`baseUrl`, `secretKey`, `connectTimeout`, `readTimeout`, `encryptionKey`) 및 `toString()` 마스킹
  - `TossPaymentsRestClientConfig`: `JdkClientHttpRequestFactory` 타임아웃 구성, Basic Auth 기본 헤더, 로깅 인터셉터 등록
  - `TossPaymentsLoggingInterceptor`: 요청/응답 로깅 시 `Authorization` 헤더, URI 경로의 `billingKey`, JSON 내 민감 필드 마스킹
- `com.ebp.pginterface.tosspayments.client`
  - `TossPaymentsClient`: 토스 v2 엔드포인트 5종(`confirm`, `issueBillingKey`, `chargeBilling`, `cancel`, `getPaymentByOrderId`) 호출 및 에러 응답(`TossErrorResponse`) 변환
- `com.ebp.pginterface.tosspayments.adapter`
  - `TossPaymentsAdapter`: 결제 수단(`TOSSPAY`, `QUICK_TRANSFER`) 및 실행 모드(`PAY_NOW`, `REGISTER_METHOD`, `CHARGE_SAVED`) 라우팅, 원장 금액(`expectedAmount`) 사전 검증, `5xx`/타임아웃 시 `UNKNOWN`(`PENDING_RECONCILE`) 반환, 에러 코드별 도메인 정책 처리
- `com.ebp.pginterface.tosspayments.security`
  - `BillingKeyCrypto` / `AesGcmBillingKeyCrypto`: `billingKey` 저장 전 AES-256-GCM 암호화/복호화
- `com.ebp.pginterface.tosspayments.domain` / `dto` / `exception` / `support`
  - 도메인 명령/결과/저장소 포트, `@JsonIgnoreProperties(ignoreUnknown = true)` DTO, 예외 계층 및 마스킹 유틸리티

## 설정 (`application.yml`)

| 프로퍼티 | 기본값 | 설명 |
| :--- | :--- | :--- |
| `toss.payments.base-url` | `https://api.tosspayments.com` | 토스페이먼츠 API Base URL |
| `toss.payments.secret-key` | `${TOSS_PAYMENTS_SECRET_KEY}` | 시크릿 키 (운영 환경 변수 주입 권장) |
| `toss.payments.connect-timeout` | `5s` | HTTP Connect Timeout |
| `toss.payments.read-timeout` | `20s` | HTTP Read Timeout |
| `toss.payments.encryption-key` | `${TOSS_PAYMENTS_ENCRYPTION_KEY}` | Base64 인코딩된 AES 키 (16/24/32 bytes) |

## 지원 시나리오

1. **단건 즉시결제 (`PAY_NOW`)**: `TOSSPAY` / `QUICK_TRANSFER` 대상 원장 금액 검증 후 `POST /v1/payments/confirm`
2. **결제수단 등록 (`REGISTER_METHOD`)**: `QUICK_TRANSFER` 대상 `POST /v1/billing/authorizations/issue` 호출 및 `billingKey` 암호화 저장
   - **Case A**: 수단 사전 등록(`METHOD_REGISTERED`)
   - **Case B**: 발급·저장 직후 `POST /v1/billing/{billingKey}` 첫 결제 동시 승인
3. **저장 수단 청구 (`CHARGE_SAVED`)**: 암호화된 `billingKey` 복호화 후 `POST /v1/billing/{billingKey}` 호출
4. **결제 취소 / 환불**: `POST /v1/payments/{paymentKey}/cancel` (전액 취소 시 `cancelAmount` 생략, 부분 취소 지원)
5. **미확정 거래 대사**: `5xx` 또는 `ResourceAccessException` 발생 시 즉시 실패 처리하지 않고 `UNKNOWN` 반환 후 `GET /v1/payments/orders/{orderId}`로 상태 확인

## 테스트 실행

```bash
./gradlew test
```
