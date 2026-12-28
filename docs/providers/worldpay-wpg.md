# 월드페이 WPG(Worldpay WPG XML Direct) 프로바이더 사용 설명서

`com.nebp.pginterface.v2.provider.worldpaywpg` 패키지는 **월드페이 WPG(Worldwide Payment Gateway) XML Direct API (`POST /jsp/merchant/xml/paymentService.jsp`, `paymentService` v1.4)** 를 1:1로 호출하기 위한 프로바이더 구현체입니다.  
내부에서 JDK 표준 StAX/DOM 기반의 **XXE(XML External Entity) 및 외부 DTD 네트워크 로딩 차단 XML 코덱**을 사용하므로 외부 의존성 추가 없이 동작하며, 호출 애플리케이션에는 다른 JSON 프로바이더와 동일하게 **불변 Java `record` 요청·응답 계약**만 노출합니다.

- 공통 인증·예외·대사 규칙: [공통 사용 설명서](../common-usage-guide.md)
- Worldpay WPG Direct 공식 문서: https://docs.worldpay.com/apis/wpg/directintegration/quickstart

---

## 1. Spring Bean 구성 및 설정 프로퍼티

### 1.1 등록 Bean 이름 (역할별 2분할)

| Bean 이름 | 타입 | 역할 |
|---|---|---|
| `worldpayWpgPaymentClient` | `WorldpayWpgPaymentClient` | 카드 Direct 승인(`<CARD-SSL>`), 토큰 동시 발급(`<createToken>`), 저장 토큰 CIT/MIT 과금(`<TOKEN-SSL>`), 3DS Challenge 2차 완료(`completeThreeDs`) |
| `worldpayWpgModificationClient` | `WorldpayWpgModificationClient` | 주문 변경(`<modify>`: `capture`, `cancel`, `refund`, `cancelOrRefund`) 및 주문 상태 단건 조회(`<inquiry><orderInquiry>`) |
| `worldpayWpgRestClient` | `RestClient` | `text/xml; charset=UTF-8` 미디어 타입·타임아웃·마스킹 로깅 인터셉터가 적용된 격리 기반 `RestClient` (`@Qualifier("worldpayWpgRestClient")`) |

### 1.2 `application.yml` 프로퍼티 (`nebp.pg.v2.worldpaywpg`)

가맹점별 XML Basic 인증 자격 증명(`xmlUsername` / `xmlPassword`)은 설정 파일에 두지 않고 요청마다 `BasicAuth.of(xmlUsername, xmlPassword)`로 전달합니다. 운영(`secure.worldpay.com`)과 샌드박스(`secure-test.worldpay.com`) URL을 모두 프로퍼티에 보유하며, `environment` 설정 또는 `client.forEnvironment(EndpointEnvironment.SANDBOX | LIVE)`로 요청마다 동적 전환할 수 있습니다.

| 프로퍼티 키 | 기본값 | 설명 |
|---|---|---|
| `nebp.pg.v2.worldpaywpg.base-url` | `https://secure.worldpay.com` | 월드페이 WPG 운영(Live) 기본 URL |
| `nebp.pg.v2.worldpaywpg.sandbox-base-url` | `https://secure-test.worldpay.com` | 월드페이 WPG 테스트(Secure-Test) 기본 URL |
| `nebp.pg.v2.worldpaywpg.environment` | `LIVE` | 기본 활성 엔드포인트 환경 (`LIVE` 또는 `SANDBOX`) |
| `nebp.pg.v2.worldpaywpg.connect-timeout` | `5s` | TCP 연결 타임아웃 (양수 필수) |
| `nebp.pg.v2.worldpaywpg.read-timeout` | `30s` | HTTP 응답 읽기 타임아웃 (양수 필수) |

```java
EndpointEnvironment env = EndpointEnvironment.ofSandbox(store.isSandbox());
WorldpayWpgPaymentResponse res = worldpayWpgPaymentClient
        .forEnvironment(env)
        .authorize(storeAuth, wpgRequest, orderCode);
```

---

## 2. 지원 API 및 DTO 매핑 표

### 2.1 [`WorldpayWpgPaymentClient`](../../src/main/java/com/nebp/pginterface/v2/provider/worldpaywpg/client/WorldpayWpgPaymentClient.java)

| 메서드 | XML 명령 구조 | 요청 DTO | 응답 DTO | 부가 헤더 | 공식 문서 |
|---|---|---|---|---|---|
| `authorize` | `<submit><order>` (`<CARD-SSL>` / `<TOKEN-SSL>`) | `WorldpayWpgPaymentRequest` | `WorldpayWpgPaymentResponse` | 선택 `Idempotency-Key` | [Direct Payment Requests](https://docs.worldpay.com/apis/wpg/directintegration/quickstart) |
| `completeThreeDs` | `<submit><order><info3DSecure>` (`<completedAuthentication/>` / `<paResponse>`) | `WorldpayWpgThreeDsCompleteRequest` | `WorldpayWpgPaymentResponse` | 1차 응답 `Cookie` (`machine=...`) | [3DS Flex (Direct)](https://docs.worldpay.com/apis/wpg/directintegration/3ds2) |

### 2.2 [`WorldpayWpgModificationClient`](../../src/main/java/com/nebp/pginterface/v2/provider/worldpaywpg/client/WorldpayWpgModificationClient.java)

| 메서드 | XML 명령 구조 | 요청 DTO | 응답 DTO | 공식 문서 |
|---|---|---|---|---|
| `capture` | `<modify><orderModification><capture>` | `WorldpayWpgCaptureRequest` | `WorldpayWpgModificationResponse` (`captureReceived`) | [Modification Requests](https://docs.worldpay.com/apis/wpg/manage/modificationrequests) |
| `cancel` | `<modify><orderModification><cancel>` | `WorldpayWpgCancelRequest` | `WorldpayWpgModificationResponse` (`cancelReceived`) | [Modification Requests](https://docs.worldpay.com/apis/wpg/manage/modificationrequests) |
| `refund` | `<modify><orderModification><refund>` | `WorldpayWpgRefundRequest` | `WorldpayWpgModificationResponse` (`refundReceived`) | [Modification Requests](https://docs.worldpay.com/apis/wpg/manage/modificationrequests) |
| `cancelOrRefund` | `<modify><orderModification><cancelOrRefund>` | `WorldpayWpgCancelOrRefundRequest` | `WorldpayWpgModificationResponse` (`voidReceived`) | [Modification Requests](https://docs.worldpay.com/apis/wpg/manage/modificationrequests) |
| `inquireOrder` | `<inquiry><orderInquiry orderCode="..."/>` | `WorldpayWpgOrderInquiryRequest` | `WorldpayWpgPaymentResponse` | [Inquiry Requests](https://docs.worldpay.com/apis/wpg/manage/inquiryrequests) |

---

## 3. Java 호출 예제

### 3.1 카드 Direct 결제 + 3DS Flex + 구매자 토큰 발급 및 Challenge 2차 완료

```java
BasicAuth storeAuth = BasicAuth.of(wpgXmlUsername, wpgXmlPassword);

// 1) 브라우저 DDC 완료 후 수신한 SessionId를 dfReferenceId로 포함해 1차 승인 요청
WorldpayWpgPaymentRequest firstReq = new WorldpayWpgPaymentRequest(
        merchantCode,
        orderCode,
        null,
        "Subscription Initial Order",
        WorldpayWpgAmountInfo.of("GBP", 2, 5000L),
        null,
        WorldpayWpgCardDetails.cardSsl(
                cardNumber,
                WorldpayWpgExpiryDateInfo.of(5, 2032),
                cardHolderName,
                cvc,
                billingAddress
        ),
        null,
        new WorldpayWpgSessionInfo(shopperIp, sessionId),
        WorldpayWpgStoredCredentialsInfo.firstRecurring(),
        null,
        new WorldpayWpgShopperInfo(shopperEmail, shopperId, browserInfo),
        WorldpayWpgCreateTokenOption.shopper("TOK-EVT-01", "SUBSCRIPTION"),
        new WorldpayWpgThreeDsFlexOption(ddcSessionId, "390x400", "noPreference"),
        null,
        "ECOMMERCE"
);

WorldpayWpgPaymentResponse step1 = worldpayWpgPaymentClient.authorize(storeAuth, firstReq, orderCode);

// 2) 3DS Challenge가 요구된 경우:
//    step1.challenge() (acsUrl, payload, transactionId3Ds)로 고객 챌린지 수행 후
//    step1.machineCookie()와 동일한 orderCode·sessionId로 2차 완료 요청
if (step1.isChallengeRequired()) {
    WorldpayWpgPaymentResponse finalRes = worldpayWpgPaymentClient.completeThreeDs(
            storeAuth,
            WorldpayWpgThreeDsCompleteRequest.threeDs2(merchantCode, orderCode, sessionId),
            step1.machineCookie()
    );
    // finalRes.lastEvent() == "AUTHORISED", finalRes.token().paymentTokenId() 암호화 저장
}
```

### 3.2 저장된 토큰(`<TOKEN-SSL>`) MIT 정기 과금 및 매입·환불·조회

```java
// 1) 저장된 구매자 토큰 + 최초 승인 schemeTransactionIdentifier로 후속 MIT 과금
WorldpayWpgPaymentRequest mitReq = WorldpayWpgPaymentRequest.ofToken(
        merchantCode,
        renewalOrderCode,
        "Monthly Renewal",
        WorldpayWpgAmountInfo.of("GBP", 2, 5000L),
        WorldpayWpgTokenInstrument.shopperToken(savedPaymentTokenId, null),
        WorldpayWpgStoredCredentialsInfo.subsequentRecurringMit(initialSchemeTxId),
        new WorldpayWpgShopperInfo(null, shopperId, null)
);

WorldpayWpgPaymentResponse mitRes = worldpayWpgPaymentClient.authorize(storeAuth, mitReq, renewalOrderCode);

// 2) 매입 요청 (<captureReceived>)
WorldpayWpgModificationResponse captured = worldpayWpgModificationClient.capture(
        storeAuth,
        WorldpayWpgCaptureRequest.of(merchantCode, renewalOrderCode, WorldpayWpgAmountInfo.credit("GBP", 2, 5000L))
);

// 3) 주문 상태 단건 조회 (<orderInquiry>)
WorldpayWpgPaymentResponse inquired = worldpayWpgModificationClient.inquireOrder(
        storeAuth,
        new WorldpayWpgOrderInquiryRequest(merchantCode, renewalOrderCode)
);
```

---

## 4. 보안(XXE 차단·Zero-Leak) 및 오류(`WorldpayWpgApiException`) 처리

- **HTTP 200 내 `<reply><error code="...">` 자동 변환**:
  - WPG는 스키마·주문·결제수단 오류를 HTTP `200 OK` 본문 내 `<reply><error code="...">` 또는 `<reply><orderStatus><error code="...">`로 반환합니다.
  - 클라이언트는 이를 자동으로 `WorldpayWpgApiException`(`ExternalApiException` 상속)으로 변환하며, `isXmlReplyError()`, `getOrderCode()`, `matches(WorldpayWpgErrorCode)`로 일관되게 분기할 수 있습니다.
- **XXE & 외부 DTD 로딩 완전 차단**:
  - `DocumentBuilderFactory`에서 외부 일반·파라미터 엔티티와 외부 DTD 네트워크 로딩을 모두 비활성화하고 빈 `EntityResolver`를 적용해 WPG `<!DOCTYPE paymentService ...>` 응답을 외부 네트워크 호출이나 로컬 파일 노출 없이 안전하게 파싱합니다.
- **Zero-Leak 마스킹**:
  - `WorldpayWpgMasking.MASKER`가 `Authorization`, `Cookie`, `Set-Cookie` 헤더와 `<cardNumber>`, `<cvc>`, `<paymentTokenID>`, `<encryptedData>`, `<payload>`, `<paRequest>`, `<paResponse>`, `<cavv>` XML 태그 및 DTO `toString()` 출력을 모두 `[MASKED]`로 치환합니다.
