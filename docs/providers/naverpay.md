# 네이버페이(Naver Pay) 프로바이더 가이드

`com.nebp.pginterface.v2.provider.naverpay` 패키지는 **네이버페이 온라인 단건결제(v2 / v2.2 / v2.3)** 및 **자동·정기결제(Recurrent v1 / v3)** 공식 백엔드 REST API를 **1:1로 호출하는 클라이언트 모듈**입니다.

- 공통 설정·인증·예외 처리 가이드: [공통 사용 설명서](../common-usage-guide.md)
- 공식 레퍼런스 포털: [네이버페이 개발자센터 온라인 결제 문서](https://docs.pay.naver.com/docs/common/online-payment-overview)

---

## 1. 제공 Spring Bean 및 프로토콜 특징

| Spring Bean 이름 | 클래스 | 역할 |
|---|---|---|
| `naverPayRestClient` | [`NaverPayRestClientConfig`](../../src/main/java/com/nebp/pginterface/v2/provider/naverpay/config/NaverPayRestClientConfig.java) | 타임아웃(`connectTimeout=5s`, `readTimeout=60s`) 및 [`NaverPayMasking.MASKER`](../../src/main/java/com/nebp/pginterface/v2/provider/naverpay/NaverPayMasking.java)가 적용된 격리 `RestClient` |
| `naverPayPaymentClient` | [`NaverPayPaymentClient`](../../src/main/java/com/nebp/pginterface/v2/provider/naverpay/client/NaverPayPaymentClient.java) | 단건결제 예약(v2)·승인(v2.2)·취소(v1)·결제내역 단건/기간 조회(v2.3)·현금영수증 금액 조회(v2)·거래완료(v1) 7개 API |
| `naverPayRecurrentClient` | [`NaverPayRecurrentClient`](../../src/main/java/com/nebp/pginterface/v2/provider/naverpay/client/NaverPayRecurrentClient.java) | 자동결제 등록 예약(v1)·등록 완료(`recurrentId` 발급, v1)·해지(v1)·등록 내역 조회(v1)·과금 예약(v3)·과금 승인(v3) 6개 API |

### 핵심 프로토콜 처리 포인트
1. **Live / Sandbox URL 분리 및 파트너 경로 접두사(`EndpointEnvironment`)**:
   - 운영(Live): `https://pay.paygate.naver.com`
   - 개발(Sandbox): `https://dev-pay.paygate.naver.com`
   - 경로 포맷: `/{partnerPrefix}/naverpay/payments/...` (기본 `partnerPrefix = "naverpay-partner"`, 가맹점 계약별 커스텀 파트너 세그먼트는 `.forPartner(partnerPrefix, env)`로 동적 전환 가능)
2. **Form-UrlEncoded + JSON 혼용 요청 → JSON 응답**:
   - `applyPayment`, `cancelPayment`, `confirmPurchase`, `reserveRegistration`, `approveRegistration`, `expireRegistration`, `reserveRecurrentPayment`, `approveRecurrentPayment`는 `application/x-www-form-urlencoded; charset=UTF-8`로 직렬화하여 전송합니다.
   - `reservePayment`, `getPaymentHistoryById`, `listPaymentHistory`, `getCashReceiptAmount`, `listRegistrations`는 `application/json`으로 전송합니다.
   - 상위 애플리케이션은 인코딩 차이를 신경 쓰지 않고 모두 불변 Java `record` DTO만 전달합니다.
3. **HTTP 200 내 실패 `code` 자동 예외 변환 & `CancelNotComplete` 수용**:
   - 네이버페이는 HTTP `200 OK` 응답 본문에 `{"code": "Fail", "message": "...", "error": {"type": "insufficient_funds"}}`와 같이 비즈니스 거절 코드를 담아 반환할 수 있습니다. SDK는 비정상 `code`를 자동으로 [`NaverPayApiException`](../../src/main/java/com/nebp/pginterface/v2/provider/naverpay/exception/NaverPayApiException.java)(`isBusinessReplyError() == true`)으로 변환합니다.
   - 단, 취소 API(`cancelPayment`)의 `CancelNotComplete`(원천사 지연으로 네이버페이가 백그라운드 자동 재취소를 보장하며 취소 `body`를 반환하는 상태)는 공식 규격에 따라 정상 [`NaverPayCancelResponse`](../../src/main/java/com/nebp/pginterface/v2/provider/naverpay/response/NaverPayCancelResponse.java)(`response.isCancelNotComplete() == true`)로 반환합니다.
4. **공식 권장 타임아웃 60초 & 멱등성 헤더**:
   - 결제 승인·취소 API의 공식 권장 타임아웃인 **60초**(`read-timeout: 60s`)가 기본값으로 적용됩니다.
   - 상태 변경 API는 `idempotencyKey`가 전달된 경우 `X-NaverPay-Idempotency-Key` 헤더를 조건부 전송하며, 중복 요청 시 반환되는 HTTP `409 Conflict`는 `NaverPayApiException#isIdempotentConflict()`로 판별할 수 있습니다.

---

## 2. `application.yml` 설정 (`nebp.pg.v2.naverpay`)

스토어별 `Client ID` / `Client Secret` / `Chain ID`는 설정 파일에 두지 않습니다. 모든 프로퍼티는 `@DefaultValue`가 선언되어 있어 설정을 생략해도 기본값으로 기동됩니다.

```yaml
nebp:
  pg:
    v2:
      naverpay:
        base-url: https://pay.paygate.naver.com
        sandbox-base-url: https://dev-pay.paygate.naver.com
        environment: LIVE # 또는 SANDBOX
        partner-prefix: naverpay-partner
        connect-timeout: 5s
        read-timeout: 60s
```

---

## 3. 스토어별 동적 인증 (`NaverPayAuth`)

네이버페이는 요청마다 `X-Naver-Client-Id`, `X-Naver-Client-Secret`, 그리고 그룹형·플랫폼 가맹점인 경우 선택적 `X-NaverPay-Chain-Id` 헤더를 요구합니다. [`NaverPayAuth`](../../src/main/java/com/nebp/pginterface/v2/provider/naverpay/config/NaverPayAuth.java) 팩토리로 코어 [`HttpAuth`](../../src/main/java/com/nebp/pginterface/v2/core/http/HttpAuth.java) 인스턴스를 생성합니다.

```java
// 일반 단독 가맹점 (Client ID + Client Secret)
HttpAuth storeAuth = NaverPayAuth.of(storeClientId, storeClientSecret);

// 그룹형 / 플랫폼(단건·자동 체인 분리) 가맹점 (Chain ID 포함)
HttpAuth chainAuth = NaverPayAuth.of(storeClientId, storeClientSecret, storeChainId);
```

---

## 4. 지원 엔드포인트 1:1 매핑 요약 (총 13개 API)

### 4.1 단건결제 및 공통 사후관리 (`NaverPayPaymentClient` — 7개 API)

| 메서드 | HTTP / 경로 | 요청 형식 | 멱등 헤더 | 요청 DTO → 응답 DTO |
|---|---|---|---|---|
| `reservePayment` | `POST /{partner}/naverpay/payments/v2/reserve` | JSON | `X-NaverPay-Idempotency-Key` | `NaverPayReserveRequest` → `NaverPayReserveResponse` |
| `applyPayment` | `POST /{partner}/naverpay/payments/v2.2/apply/payment` | Form | `X-NaverPay-Idempotency-Key` | `NaverPayApplyRequest` → `NaverPayApplyResponse` |
| `cancelPayment` | `POST /{partner}/naverpay/payments/v1/cancel` | Form | `X-NaverPay-Idempotency-Key` | `NaverPayCancelRequest` → `NaverPayCancelResponse` |
| `getPaymentHistoryById` | `POST /{partner}/naverpay/payments/v2.3/list/history/{paymentId}` | JSON | - | `NaverPayHistoryQueryRequest` → `NaverPayHistoryResponse` |
| `listPaymentHistory` | `POST /{partner}/naverpay/payments/v2.3/list/history` | JSON | - | `NaverPayHistoryQueryRequest` → `NaverPayHistoryResponse` |
| `getCashReceiptAmount` | `POST /{partner}/naverpay/payments/v2/receipt/cash-amount` | JSON | - | `NaverPayCashReceiptRequest` → `NaverPayCashReceiptResponse` |
| `confirmPurchase` | `POST /{partner}/naverpay/payments/v1/purchase-confirm` | Form | `X-NaverPay-Idempotency-Key` | `NaverPayPurchaseConfirmRequest` → `NaverPayPurchaseConfirmResponse` |

### 4.2 자동·정기결제 (`NaverPayRecurrentClient` — 6개 API)

| 메서드 | HTTP / 경로 | 요청 형식 | 멱등 헤더 | 요청 DTO → 응답 DTO |
|---|---|---|---|---|
| `reserveRegistration` | `POST /{partner}/naverpay/payments/recurrent/regist/v1/reserve` | Form | `X-NaverPay-Idempotency-Key` | `NaverPayRecurrentRegistReserveRequest` → `NaverPayRecurrentRegistResponse` |
| `approveRegistration` | `POST /{partner}/naverpay/payments/recurrent/regist/v1/approval` | Form | `X-NaverPay-Idempotency-Key` | `NaverPayRecurrentRegistApprovalRequest` → `NaverPayRecurrentRegistResponse` |
| `expireRegistration` | `POST /{partner}/naverpay/payments/recurrent/expire/v1/request` | Form | `X-NaverPay-Idempotency-Key` | `NaverPayRecurrentExpireRequest` → `NaverPayRecurrentExpireResponse` |
| `listRegistrations` | `POST /{partner}/naverpay/payments/recurrent/v1/list` | JSON | - | `NaverPayRecurrentListRequest` → `NaverPayRecurrentListResponse` |
| `reserveRecurrentPayment` | `POST /{partner}/naverpay/payments/recurrent/pay/v3/reserve` | Form | `X-NaverPay-Idempotency-Key` | `NaverPayRecurrentPayReserveRequest` → `NaverPayRecurrentPayReserveResponse` |
| `approveRecurrentPayment` | `POST /{partner}/naverpay/payments/recurrent/pay/v3/approval` | Form | `X-NaverPay-Idempotency-Key` | `NaverPayRecurrentPayApprovalRequest` → `NaverPayApplyResponse` |

---

## 5. 호출 코드 예제

### 5.1 단건 결제 승인 및 대사 예외 분기

```java
HttpAuth auth = NaverPayAuth.of(store.clientId(), store.clientSecret(), store.onetimeChainId());
EndpointEnvironment env = EndpointEnvironment.ofSandbox(store.isSandbox());

try {
    NaverPayApplyResponse res = naverPayPaymentClient
            .forEnvironment(env)
            .applyPayment(auth, NaverPayApplyRequest.of(paymentId), orderId);

    // 상위 애플리케이션에서 원장 금액(expectedAmount) 대조
    Long paidAmount = res.body().detail().totalPayAmount();
} catch (NaverPayApiException ex) {
    if (ex.matches(NaverPayErrorCode.ALREADY_COMPLETE) || ex.isIdempotentConflict()) {
        NaverPayHistoryResponse history = naverPayPaymentClient
                .forEnvironment(env)
                .getPaymentHistoryById(auth, paymentId, NaverPayHistoryQueryRequest.defaultForPaymentId());
        // 기존 승인 이력으로 멱등 복구
    } else if (ex.is5xxServerError() || ex.matches(NaverPayErrorCode.MAINTENANCE_ONGOING)) {
        // 미확정(UNKNOWN) 적재 후 결제 내역 조회 API로 대사
    } else {
        // ex.resolveKnownErrorCode(), ex.getErrorType() 기반 거절 처리
    }
} catch (NaverPayTransportException ex) {
    // 60초 타임아웃·전송 장애 시 즉시 실패 확정 금지 → UNKNOWN 대사 전환
}
```

### 5.2 자동·정기결제 등록 완료 및 회차 과금 (v3 2단계 예약 → 승인)

```java
HttpAuth recurrentAuth = NaverPayAuth.of(store.clientId(), store.clientSecret(), store.recurrentChainId());
NaverPayRecurrentClient recurrentClient = naverPayRecurrentClient.forEnvironment(env);

// 1) 구매자 등록창 인증 후 recurrentId 발급 (응답 recurrentId는 상위 앱에서 암호화 저장)
NaverPayRecurrentRegistResponse reg = recurrentClient.approveRegistration(
        recurrentAuth,
        new NaverPayRecurrentRegistApprovalRequest(reserveId, tempReceiptId),
        "reg-" + reserveId
);
String recurrentId = reg.body().recurrentId();

// 2) 정기과금 회차 실행: v3 과금 예약 → 발급된 paymentId로 v3 과금 승인
NaverPayRecurrentPayReserveResponse reserved = recurrentClient.reserveRecurrentPayment(
        recurrentAuth,
        new NaverPayRecurrentPayReserveRequest(
                recurrentId, 9900L, 9900L, 0L,
                "프로 멤버십 월간 구독", 1,
                billingOrderId, null, memberHashId,
                null, null, null, null, null, null, null, null, null
        ),
        billingOrderId + "-reserve"
);

NaverPayApplyResponse charged = recurrentClient.approveRecurrentPayment(
        recurrentAuth,
        NaverPayRecurrentPayApprovalRequest.of(reserved.body().paymentId()),
        billingOrderId + "-approve"
);
```

---

## 6. 보안 및 Zero-Leak 마스킹 정책

[`NaverPayMasking.MASKER`](../../src/main/java/com/nebp/pginterface/v2/provider/naverpay/NaverPayMasking.java)와 각 DTO의 `toString()` 오버라이드를 통해 다음 민감 항목이 로그·예외·원인 예외 트리에서 `[MASKED]`로 치환됩니다.

| 구분 | 마스킹 대상 항목 |
|---|---|
| HTTP 헤더 | `X-Naver-Client-Secret` (`[MASKED]`) |
| JSON / Form / 자유 텍스트 | `recurrentId`, `tempReceiptId`, `userIdentifier`, `userEmail`, `cardNo`, `bankAccountNo`, `primaryPayMeansNo`, `subPayMeansNo`, `purchaserName`, `purchaserBirthday`, `subMerchantBusinessNo`, `subMerchantTelephoneNo` |
| `record.toString()` | `NaverPayAuth`(`HeaderAuth`), `NaverPayReserveRequest`, `NaverPayRecurrentRegistReserveRequest`, `NaverPayRecurrentRegistApprovalRequest`, `NaverPayRecurrentExpireRequest`, `NaverPayRecurrentListRequest`, `NaverPayRecurrentPayReserveRequest` 및 `recurrentId`/개인정보를 포함한 모든 응답·하위 모델 레코드 |
