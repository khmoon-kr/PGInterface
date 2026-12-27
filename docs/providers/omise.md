# 오미세(Omise) 프로바이더 사용 설명서

`com.nebp.pginterface.v2.provider.omise` 패키지는 **오미세(Omise) REST API (`Omise-Version: 2019-05-29`)** 기반 **카드 결제·매입·역거래·환불(`OmiseChargeClient`)** 및 **빌링 고객·저장 카드 관리(`OmiseCustomerClient`)** 를 1:1로 호출하기 위한 프로바이더 구현체입니다.  
원장 금액·상태 대조, 고객(`cust_...`)·저장 카드(`card_...`) 식별자의 DB 영속화 및 대사 판단은 상위 빌링 애플리케이션에서 수행합니다.

- 공통 인증·예외·대사 규칙: [공통 사용 설명서](../common-usage-guide.md)
- Omise Charges API 공식 문서: https://www.omise.co/charges-api
- Omise Customers / Cards API 공식 문서: https://www.omise.co/customers-api · https://www.omise.co/cards-api
- Omise Refunds API 공식 문서: https://www.omise.co/refunds-api

---

## 1. Spring Bean 구성 및 설정 프로퍼티

### 1.1 등록 Bean 이름 (역할별 2분할)

| Bean 이름 | 타입 | 역할 |
|---|---|---|
| `omiseChargeClient` | `OmiseChargeClient` | 카드 결제 생성(일회용 토큰·저장 카드·3DS 리다이렉트), 단건 조회, 전액·부분 수동 매입(Capture), 미매입 승인 역거래(Reverse), 환불 생성·조회 (6개 엔드포인트 · 7개 메서드) |
| `omiseCustomerClient` | `OmiseCustomerClient` | 빌링 고객 생성(카드 토큰 부착)·조회·수정(카드 추가·기본 카드 변경)·삭제 및 저장 카드 조회·수정·삭제 (7개 API) |
| `omiseRestClient` | `RestClient` | 타임아웃·JSON 미디어 타입·`Omise-Version: 2019-05-29` 기본 헤더·마스킹 로깅 인터셉터가 적용된 기반 `RestClient` (`@Qualifier("omiseRestClient")`) |

### 1.2 `application.yml` 프로퍼티 (`nebp.pg.v2.omise`)

가맹점별 시크릿 키(`skey_test_...` / `skey_live_...`)는 설정 파일에 고정하지 않고 호출 시점에 `BasicAuth.of(storeSecretKey)`로 동적 전달합니다. 설정이 전혀 없더라도 기본값으로 즉시 기동됩니다.

| 프로퍼티 키 | 기본값 | 설명 |
|---|---|---|
| `nebp.pg.v2.omise.base-url` | `https://api.omise.co` | 오미세 백엔드 REST API 기본 URL (일회용 토큰 발급은 프런트엔드 `https://vault.omise.co`에서 `pkey_...`로 수행) |
| `nebp.pg.v2.omise.api-version` | `2019-05-29` | 모든 요청에 전송할 `Omise-Version` 헤더 값 |
| `nebp.pg.v2.omise.connect-timeout` | `5s` | TCP 연결 타임아웃 (양수 필수) |
| `nebp.pg.v2.omise.read-timeout` | `30s` | HTTP 응답 읽기 타임아웃 (양수 필수) |

---

## 2. 지원 API 및 DTO 매핑 표

### 2.1 [`OmiseChargeClient`](../../src/main/java/com/nebp/pginterface/v2/provider/omise/client/OmiseChargeClient.java)

| 메서드 | HTTP 메서드 & 경로 | 요청 DTO | 응답 DTO | 공식 API 문서 |
|---|---|---|---|---|
| `createCharge` | `POST /charges` | `OmiseChargeCreateRequest` (`ref_id` 멱등 참조 지원) | `OmiseChargeResponse` | [Charges API](https://www.omise.co/charges-api) |
| `getCharge` | `GET /charges/{id}` | 없음 | `OmiseChargeResponse` | [Charges API](https://www.omise.co/charges-api) |
| `captureCharge(auth, id)` | `POST /charges/{id}/capture` | 없음 (전액 수동 매입) | `OmiseChargeResponse` | [Charges API](https://www.omise.co/charges-api) |
| `captureCharge(auth, id, req)` | `POST /charges/{id}/capture` | `OmiseChargeCaptureRequest` (`capture_amount` 부분 매입) | `OmiseChargeResponse` | [Charges API](https://www.omise.co/charges-api) |
| `reverseCharge` | `POST /charges/{id}/reverse` | 없음 (미매입 승인 취소) | `OmiseChargeResponse` | [Charges API](https://www.omise.co/charges-api) |
| `createRefund` | `POST /charges/{id}/refunds` | `OmiseRefundCreateRequest` (`ref_id` 멱등 참조 지원) | `OmiseRefundResponse` | [Refunds API](https://www.omise.co/refunds-api) |
| `getRefund` | `GET /charges/{id}/refunds/{refund_id}` | 없음 | `OmiseRefundResponse` | [Refunds API](https://www.omise.co/refunds-api) |

### 2.2 [`OmiseCustomerClient`](../../src/main/java/com/nebp/pginterface/v2/provider/omise/client/OmiseCustomerClient.java)

| 메서드 | HTTP 메서드 & 경로 | 요청 DTO | 응답 DTO | 공식 API 문서 |
|---|---|---|---|---|
| `createCustomer` | `POST /customers` | `OmiseCustomerCreateRequest` | `OmiseCustomerResponse` | [Customers API](https://www.omise.co/customers-api) |
| `getCustomer` | `GET /customers/{id}` | 없음 | `OmiseCustomerResponse` | [Customers API](https://www.omise.co/customers-api) |
| `updateCustomer` | `PATCH /customers/{id}` | `OmiseCustomerUpdateRequest` | `OmiseCustomerResponse` | [Customers API](https://www.omise.co/customers-api) |
| `deleteCustomer` | `DELETE /customers/{id}` | 없음 | `OmiseCustomerResponse` | [Customers API](https://www.omise.co/customers-api) |
| `getCard` | `GET /customers/{id}/cards/{card_id}` | 없음 | `OmiseCardResponse` | [Cards API](https://www.omise.co/cards-api) |
| `updateCard` | `PATCH /customers/{id}/cards/{card_id}` | `OmiseCardUpdateRequest` | `OmiseCardResponse` | [Cards API](https://www.omise.co/cards-api) |
| `deleteCard` | `DELETE /customers/{id}/cards/{card_id}` | 없음 | `OmiseCardResponse` | [Cards API](https://www.omise.co/cards-api) |

---

## 3. 주요 호출 예제

### 3.1 일회용 토큰(`tokn_...`) 기반 3DS 카드 승인 및 수동 매입 예제

```java
BasicAuth storeAuth = BasicAuth.of(storeOmiseSecretKey); // skey_live_...:

// 1) 수동 매입 대기(capture = false) + 3DS return_uri + ref_id 멱등 참조로 결제 생성
OmiseChargeResponse charge = omiseChargeClient.createCharge(
        storeAuth,
        OmiseChargeCreateRequest.ofToken(
                100000L, // THB 1,000.00 (사탕 단위)
                "THB",
                omiseJsCardToken,
                false,
                "https://pay.example.com/omise/3ds-return",
                "order-ref-20261227-001"
        )
);

// 2) status == "pending" && charge.authorizeUri() != null 이면 고객을 authorizeUri로 리다이렉트
// 3) 복귀 또는 charge.complete 웹훅 수신 후 단건 조회 및 수동 매입
OmiseChargeResponse verified = omiseChargeClient.getCharge(storeAuth, charge.id());
if (Boolean.TRUE.equals(verified.authorized()) && Boolean.TRUE.equals(verified.capturable())) {
    OmiseChargeResponse captured = omiseChargeClient.captureCharge(storeAuth, verified.id());
}
```

### 3.2 빌링 고객 저장 카드 등록 및 정기 과금·카드 삭제 예제

```java
// 1) 고객 생성과 동시에 일회용 카드 토큰(tokn_...)을 저장 카드로 등록
OmiseCustomerResponse customer = omiseCustomerClient.createCustomer(
        storeAuth,
        OmiseCustomerCreateRequest.of("member@example.com", "Store Member #101", omiseJsCardToken)
);
String customerId = customer.id();           // cust_...
String savedCardId = customer.defaultCard(); // card_...

// 2) 저장된 고객 + 카드 식별자로 정기 과금 실행
OmiseChargeResponse recurringCharge = omiseChargeClient.createCharge(
        storeAuth,
        OmiseChargeCreateRequest.ofCustomerCard(
                100000L, "THB", customerId, savedCardId, true, "sub-ref-20270127-001"
        )
);

// 3) 결제수단 해지 시 저장 카드 삭제 (deleted == true 확인)
OmiseCardResponse deletedCard = omiseCustomerClient.deleteCard(storeAuth, customerId, savedCardId);
```

---

## 4. 오류 응답(`OmiseApiException`) 및 전송 장애 분기

- **HTTP `4xx` / `5xx` 오류 (`OmiseApiException`)**:
  - 오미세 오류 객체(`"object": "error"`)의 `code`(예: `authentication_failure`, `invalid_card_token`, `expired_charge`, `failed_capture`, `not_found`), 마스킹된 `message`, 오류 안내 URL `location`(`getErrorLocation()`)을 모두 보존합니다.
  - 또한 `POST /charges`는 카드 발급사 거절 시 HTTP `200 OK`와 함께 `status = "failed"`, `failureCode`(예: `insufficient_fund`, `payment_rejected`, `expired_card`), `failureMessage`를 반환할 수 있으므로 상위 애플리케이션은 `OmiseChargeResponse.status()` 및 `failureCode()`를 함께 확인합니다.
- **타임아웃·네트워크 장애 (`OmiseTransportException`)**:
  - 타임아웃 발생 시 즉시 실패 확정하지 않고 미확정(`UNKNOWN`)으로 적재한 뒤, `getCharge` 또는 동일 `ref_id` 기반으로 대사합니다.
- **Zero-Leak 마스킹**:
  - `OmiseMasking.MASKER`가 `Authorization: Basic [MASKED]` 헤더, 요청 JSON의 `"card"`(일회용 토큰)·`"number"`·`"security_code"` 문자열 필드, 자유 텍스트·오류 본문 내 `skey_*` → `skey_[MASKED]` 및 `tokn_*` → `tokn_[MASKED]` 패턴, `OmiseChargeCreateRequest` / `OmiseCustomerCreateRequest` / `OmiseCustomerUpdateRequest`의 `toString()` 출력을 모두 마스킹합니다.
