# 월드페이 엑세스(Worldpay Access) 프로바이더 사용 설명서

`com.nebp.pginterface.v2.provider.worldpayaccess` 패키지는 **월드페이 엑세스(Worldpay Access) Payments API (`WP-Api-Version: 2024-06-01`)** 를 1:1로 호출하기 위한 프로바이더 구현체입니다.  
원장 금액·상태 대조, HATEOAS 액션 링크(`_links`, `_actions`) 및 발급 토큰의 DB 영속화·암복호화는 상위 빌링 애플리케이션에서 수행하며, 본 프로바이더는 **카드 결제 생성·Integrated 3DS 인증(`WorldpayAccessPaymentClient`)** 과 **HATEOAS 액션 링크 기반 조회·매입·취소·환불·역거래·증액 승인(`WorldpayAccessManagementClient`)** 2개 클라이언트로 분리되어 순수 API 호출·DTO 매핑·마스킹·예외 변환을 담당합니다.

- 공통 인증·예외·대사 규칙: [공통 사용 설명서](../common-usage-guide.md)
- Worldpay Access Payments API 공식 문서: https://docs.worldpay.com/access/products/payments/openapi

---

## 1. Spring Bean 구성 및 설정 프로퍼티

### 1.1 등록 Bean 이름 (역할별 2분할)

| Bean 이름 | 타입 | 역할 |
|---|---|---|
| `worldpayAccessPaymentClient` | `WorldpayAccessPaymentClient` | 카드 결제 생성(일반 PAN·Checkout 세션·저장 토큰 CIT/MIT·토큰 발급) 및 Integrated 3DS 후속 액션(`supply3dsDeviceData`, `complete3dsChallenge`) (3개 API) |
| `worldpayAccessManagementClient` | `WorldpayAccessManagementClient` | HATEOAS 링크 기반 단건 조회, 전액·부분 매입, 전액·부분 취소, 전액·부분 환불, 역거래, 증액 승인 (9개 엔드포인트 · 10개 메서드) |
| `worldpayAccessRestClient` | `RestClient` | 타임아웃·JSON 미디어 타입·`WP-Api-Version` 기본 헤더·마스킹 로깅 인터셉터가 적용된 기반 `RestClient` (`@Qualifier("worldpayAccessRestClient")`) |

### 1.2 `application.yml` 프로퍼티 (`nebp.pg.v2.worldpayaccess`)

가맹점·엔티티별 HTTP Basic 자격 증명(`username` / `password`)은 설정 파일에 고정하지 않고 요청마다 `BasicAuth.of(username, password)`로 전달합니다. 운영(`access.worldpay.com`)과 샌드박스(`try.access.worldpay.com`) URL이 모두 기본 내장되어 있으며, `environment` 프로퍼티로 전역 기본 환경을 지정하거나 런타임에 `client.forEnvironment(EndpointEnvironment.SANDBOX | LIVE)`로 스토어별 요청 단위로 전환할 수 있습니다.

| 프로퍼티 키 | 기본값 | 설명 |
|---|---|---|
| `nebp.pg.v2.worldpayaccess.base-url` | `https://access.worldpay.com` | 월드페이 엑세스 운영(Live) 기본 URL |
| `nebp.pg.v2.worldpayaccess.sandbox-base-url` | `https://try.access.worldpay.com` | 월드페이 엑세스 샌드박스(Try) 기본 URL |
| `nebp.pg.v2.worldpayaccess.environment` | `LIVE` | 기본 활성 엔드포인트 환경 (`LIVE` 또는 `SANDBOX`) |
| `nebp.pg.v2.worldpayaccess.api-version` | `2024-06-01` | 모든 요청에 전송할 `WP-Api-Version` 헤더 값 |
| `nebp.pg.v2.worldpayaccess.connect-timeout` | `5s` | TCP 연결 타임아웃 (양수 필수) |
| `nebp.pg.v2.worldpayaccess.read-timeout` | `30s` | HTTP 응답 읽기 타임아웃 (양수 필수) |

```java
// 스토어 설정(운영/샌드박스)에 따라 하부 커넥션 풀을 공유하는 클라이언트 뷰 선택
EndpointEnvironment env = EndpointEnvironment.ofSandbox(store.isSandbox());
WorldpayAccessPaymentResponse res = worldpayAccessPaymentClient
        .forEnvironment(env)
        .createPayment(storeAuth, paymentRequest);
```

---

## 2. 지원 API 및 DTO 매핑 표

### 2.1 [`WorldpayAccessPaymentClient`](../../src/main/java/com/nebp/pginterface/v2/provider/worldpayaccess/client/WorldpayAccessPaymentClient.java)

| 메서드 | HTTP 메서드 & 대상 | 요청 DTO | 응답 DTO | 공식 API 문서 |
|---|---|---|---|---|
| `createPayment` | `POST /api/payments` | `WorldpayAccessPaymentRequest` | `WorldpayAccessPaymentResponse` | [Payment Request](https://docs.worldpay.com/access/products/payments/openapi/payment/payment) |
| `supply3dsDeviceData` | `POST {supply3dsDeviceDataHref}` (`_actions.supply3dsDeviceData.href`) | `WorldpayAccessThreeDsDeviceDataRequest` | `WorldpayAccessPaymentResponse` | [3DS Actions - Supply DDC](https://docs.worldpay.com/access/products/payments/openapi/3ds-actions) |
| `complete3dsChallenge` | `POST {complete3dsChallengeHref}` (`_actions.complete3dsChallenge.href`) | 없음 (빈 본문) | `WorldpayAccessPaymentResponse` | [3DS Actions - Complete Challenge](https://docs.worldpay.com/access/products/payments/openapi/3ds-actions) |

### 2.2 [`WorldpayAccessManagementClient`](../../src/main/java/com/nebp/pginterface/v2/provider/worldpayaccess/client/WorldpayAccessManagementClient.java)

| 메서드 | HTTP 메서드 & HATEOAS 액션 키 | 요청 DTO | 응답 DTO | 공식 API 문서 |
|---|---|---|---|---|
| `queryPayment` | `GET {selfHref}` (`_links.self.href`) | 없음 | `WorldpayAccessQueryResponse` | [Payment Query](https://docs.worldpay.com/access/products/payments/openapi/manage-payments) |
| `settle` | `POST {settleHref}` (`_actions.settlePayment.href`) | 없음 (빈 본문) | `WorldpayAccessManagementResponse` | [Settle Payment](https://docs.worldpay.com/access/products/payments/openapi/manage-payments/settle) |
| `partialSettle` | `POST {partialSettleHref}` (`_actions.partiallySettlePayment.href`) | `WorldpayAccessPartialSettleRequest` | `WorldpayAccessManagementResponse` | [Partial Settle](https://docs.worldpay.com/access/products/payments/openapi/manage-payments) |
| `cancel(auth, href)` | `POST {cancelHref}` (`_actions.cancelPayment.href`) | 없음 (빈 본문) | `WorldpayAccessManagementResponse` | [Cancel Payment](https://docs.worldpay.com/access/products/payments/openapi/manage-payments/cancel) |
| `cancel(auth, href, req)` | `POST {cancelHref}` (`_actions.cancelPayment.href`) | `WorldpayAccessCancelRequest` | `WorldpayAccessManagementResponse` | [Cancel Payment](https://docs.worldpay.com/access/products/payments/openapi/manage-payments/cancel) |
| `partialCancel` | `POST {partialCancelHref}` (`_actions.partiallyCancelPayment.href`) | `WorldpayAccessPartialCancelRequest` | `WorldpayAccessManagementResponse` | [Partial Cancel](https://docs.worldpay.com/access/products/payments/openapi/manage-payments) |
| `refund` | `POST {refundHref}` (`_actions.refundPayment.href`) | 없음 (빈 본문) | `WorldpayAccessManagementResponse` | [Refund Payment](https://docs.worldpay.com/access/products/payments/openapi/manage-payments) |
| `partialRefund` | `POST {partialRefundHref}` (`_actions.partiallyRefundPayment.href`) | `WorldpayAccessPartialRefundRequest` | `WorldpayAccessManagementResponse` | [Partial Refund](https://docs.worldpay.com/access/products/payments/openapi/manage-payments/partialrefund) |
| `reverse` | `POST {reverseHref}` (`_actions.reversePayment.href`) | 없음 (빈 본문) | `WorldpayAccessManagementResponse` | [Reverse Payment](https://docs.worldpay.com/access/products/payments/openapi/manage-payments) |
| `incrementalAuthorize` | `POST {incrementalAuthHref}` (`_actions.increaseAuthorizedAmount.href`) | `WorldpayAccessIncrementalAuthRequest` | `WorldpayAccessPaymentResponse` | [Incremental Auth](https://docs.worldpay.com/access/products/payments/openapi/manage-payments) |

---

## 3. HATEOAS 액션 링크 보관 및 Integrated 3DS 호출 흐름

월드페이 엑세스 `2024-06-01` API는 결제 생성 응답의 `_links` 및 `_actions`에 암호화된 `linkData`가 포함된 전체 URL(`href`)을 반환합니다.

1. 상위 애플리케이션은 응답의 `response.selfHref()`, `response.supply3dsDeviceDataHref()`, `response.complete3dsChallengeHref()`, `response.actionHref("settlePayment")` 등을 원문 그대로 DB에 보관합니다.
2. 후속 단계 호출 시 저장해 둔 `href` 문자열을 그대로 클라이언트 메서드 인자로 전달합니다.
3. 클라이언트는 내부에서 `ActionUriValidator.requireAllowedUri(...)`로 설정된 `baseUrl` 동일 Origin 또는 공식 `https://*.access.worldpay.com`(포트 443) 도메인 및 점 세그먼트 경로 탐색 여부를 검증한 뒤, `RestClient.uri(URI)`로 호출해 사전 퍼센트 인코딩된 `linkData`의 이중 인코딩과 SSRF·인증 헤더 유출을 차단합니다.

### 3.1 카드 결제 + Integrated 3DS (DDC → Challenge → 승인) + 토큰 발급 예제

```java
BasicAuth storeAuth = BasicAuth.of(wpUsername, wpPassword);

// 1) 최초 결제 생성 요청 (Integrated 3DS + Worldpay 토큰 발급)
WorldpayAccessPaymentRequest createReq = WorldpayAccessPaymentRequest.of(
        "TX-20261227-0001",
        WorldpayAccessMerchantInfo.of(merchantEntity),
        new WorldpayAccessInstructionInfo(
                "card",
                WorldpayAccessCardInstrument.checkoutSession(checkoutSessionHref, "Hong Gildong", billingAddress),
                WorldpayAccessNarrativeInfo.of("NEBP STORE"),
                WorldpayAccessValueInfo.of("GBP", 4200L),
                WorldpayAccessAutoSettlementInfo.disable(),
                WorldpayAccessThreeDsOption.integrated(
                        WorldpayAccessThreeDsChallengeOption.ofReturnUrl("https://pay.example.com/3ds/return"),
                        deviceDataOption
                ),
                WorldpayAccessTokenCreationInfo.worldpay(),
                WorldpayAccessCustomerAgreementInfo.firstSubscription(),
                customerInfo,
                null,
                null,
                null
        )
);

WorldpayAccessPaymentResponse step1 = worldpayAccessPaymentClient.createPayment(storeAuth, createReq);

// 2) outcome == "3dsDeviceDataRequired" 인 경우:
//    프런트엔드에서 step1.deviceDataCollection() (url, jwt, bin)으로 DDC 수행 후
//    저장해 둔 step1.supply3dsDeviceDataHref()로 collectionReference 제출
if ("3dsDeviceDataRequired".equals(step1.outcome())) {
    String ddcHref = step1.supply3dsDeviceDataHref();
    WorldpayAccessPaymentResponse step2 = worldpayAccessPaymentClient.supply3dsDeviceData(
            storeAuth,
            ddcHref,
            WorldpayAccessThreeDsDeviceDataRequest.of(collectionReference) // DDC 실패 시 .empty()
    );

    // 3) outcome == "3dsChallenged" 인 경우:
    //    프런트엔드에서 step2.challenge() (url, jwt, payload)로 챌린지 완료 후
    //    저장해 둔 step2.complete3dsChallengeHref() 호출 (요청 본문 없음)
    if ("3dsChallenged".equals(step2.outcome())) {
        WorldpayAccessPaymentResponse finalRes = worldpayAccessPaymentClient.complete3dsChallenge(
                storeAuth,
                step2.complete3dsChallengeHref()
        );
        // finalRes.outcome() == "authorized", finalRes.token().href(), finalRes.actionHref("settlePayment") 저장
    }
}
```

### 3.2 저장된 토큰 기반 후속 MIT 정기 과금 및 HATEOAS 매입·환불 예제

```java
// 1) 저장된 Worldpay 토큰 href + 최초 승인 schemeReference로 MIT 후속 과금
WorldpayAccessPaymentRequest mitReq = WorldpayAccessPaymentRequest.of(
        "TX-MIT-20270127-0001",
        WorldpayAccessMerchantInfo.of(merchantEntity),
        new WorldpayAccessInstructionInfo(
                "card",
                WorldpayAccessCardInstrument.storedToken(savedTokenHref, null),
                WorldpayAccessNarrativeInfo.of("NEBP SUBSCRIPTION"),
                WorldpayAccessValueInfo.of("GBP", 4200L),
                WorldpayAccessAutoSettlementInfo.disable(),
                null,
                null,
                WorldpayAccessCustomerAgreementInfo.subsequentSubscription(initialSchemeReference),
                null,
                null,
                null,
                null
        )
);

WorldpayAccessPaymentResponse authorized = worldpayAccessPaymentClient.createPayment(storeAuth, mitReq);

// 2) 보관된 HATEOAS 링크로 전액 매입 (HTTP 202 Accepted -> outcome: "sentForSettlement")
String settleHref = authorized.actionHref("settlePayment");
WorldpayAccessManagementResponse settled = worldpayAccessManagementClient.settle(storeAuth, settleHref);

// 3) 결제 상태 단건 조회 (GET _links.self.href -> lastEvent 확인)
WorldpayAccessQueryResponse status = worldpayAccessManagementClient.queryPayment(storeAuth, settled.selfHref());

// 4) 부분 환불
String partialRefundHref = settled.actionHref("partiallyRefundPayment");
WorldpayAccessManagementResponse refunded = worldpayAccessManagementClient.partialRefund(
        storeAuth,
        partialRefundHref,
        new WorldpayAccessPartialRefundRequest(WorldpayAccessValueInfo.of("GBP", 1000L), "REF-0001")
);
```

---

## 4. 오류 응답(`WorldpayAccessApiException`) 및 전송 장애 분기

- **HTTP `4xx` / `5xx` 오류 (`WorldpayAccessApiException`)**:
  - `getErrorCode()`로 월드페이 `errorName`(예: `"bodyDoesNotMatchSchema"`, `"actionIsNotAvailable"`, `"internalErrorOccurred"`)을 반환하며, `matches(WorldpayAccessErrorCode)`로 안전하게 분기합니다.
  - `getCorrelationId()`로 응답 헤더의 `WP-CorrelationId`를, `getValidationErrors()`로 필드별 `jsonPath`·`errorName`·`message` 검증 실패 목록을 확인할 수 있습니다.
- **타임아웃·네트워크 장애 (`WorldpayAccessTransportException`)**:
  - 즉시 실패로 확정하지 않고 상위 애플리케이션에서 미확정(`UNKNOWN`) 상태로 적재한 뒤, 보관된 `selfHref`가 있는 경우 `queryPayment`로 실제 처리 상태를 대사합니다.
- **Zero-Leak 마스킹**:
  - `WorldpayAccessMasking.MASKER`가 `/api/payments/[MASKED]`, `/tokens/[MASKED]`, `/sessions/[MASKED]` 경로와 `cardNumber`, `cvc`, `href`, `sessionHref`, `tokenId`, `jwt`, `payload`, `cryptogram` JSON 필드 및 각 민감 모델의 `toString()` 출력을 모두 마스킹합니다.
