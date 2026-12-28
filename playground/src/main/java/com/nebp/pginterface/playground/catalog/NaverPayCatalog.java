package com.nebp.pginterface.playground.catalog;

import com.nebp.pginterface.playground.catalog.CatalogModels.ApiEndpointSpec;
import com.nebp.pginterface.playground.catalog.CatalogModels.DocLinkSpec;
import com.nebp.pginterface.playground.catalog.CatalogModels.PathParamSpec;
import com.nebp.pginterface.playground.catalog.CatalogModels.PayloadPresetSpec;
import com.nebp.pginterface.playground.catalog.CatalogModels.PgProviderSpec;
import java.util.List;

/**
 * 네이버페이(Naver Pay — 단건결제 v2.2 · 결제내역 v2.3 · 자동결제 v3)
 * 프로바이더의 13개 전체 API 카탈로그와 JSON 에디터 샘플 페이로드를 정의합니다.
 */
final class NaverPayCatalog {

    private NaverPayCatalog() {
    }

    static PgProviderSpec naverPay() {
        List<ApiEndpointSpec> apis = List.of(
                new ApiEndpointSpec(
                        "naverpay.reservePayment",
                        "NaverPayPaymentClient",
                        "reservePayment",
                        "NaverPayPaymentClient#reservePayment(HttpAuth, NaverPayReserveRequest, String)",
                        "단건결제 예약 — Non-SDK (Reserve One-Time Payment)",
                        "POST",
                        "/{partner}/naverpay/payments/v2/reserve",
                        "Non-SDK 방식으로 주문·상품 정보를 JSON으로 예약하고 네이버페이 결제창 호출용 reserveId를 발급받습니다.",
                        "NaverPayReserveRequest",
                        "NaverPayReserveResponse",
                        true,
                        false,
                        true,
                        "X-NaverPay-Idempotency-Key",
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(
                                new DocLinkSpec("단건결제 예약 API (v2)", "https://docs.pay.naver.com/docs/more-information/non-sdk-integration/onetime-payment-reserve"),
                                new DocLinkSpec("네이버페이 URL 형식", "https://docs.pay.naver.com/docs/common/url-format")
                        ),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "일반 상품 단건결제 예약",
                                "KRW 15,000 과세 상품 예약 (purchaserName·Birthday 자동 마스킹)",
                                """
                                {
                                  "modelVersion": "2",
                                  "merchantPayKey": "ORD-NPAY-20261228-01",
                                  "merchantUserKey": "USER-HASH-NPAY-01",
                                  "productName": "EBP 프리미엄 무선청소기",
                                  "productCount": 1,
                                  "totalPayAmount": 15000,
                                  "taxScopeAmount": 15000,
                                  "taxExScopeAmount": 0,
                                  "returnUrl": "https://pay.example.com/naverpay/return",
                                  "purchaserName": "홍길동",
                                  "purchaserBirthday": "19900101",
                                  "extraDeduction": false,
                                  "productItems": [
                                    {
                                      "categoryType": "PRODUCT",
                                      "categoryId": "GENERAL",
                                      "uid": "SKU-CLEANER-01",
                                      "name": "EBP 프리미엄 무선청소기",
                                      "count": 1
                                    }
                                  ]
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "naverpay.applyPayment",
                        "NaverPayPaymentClient",
                        "applyPayment",
                        "NaverPayPaymentClient#applyPayment(HttpAuth, NaverPayApplyRequest, String)",
                        "단건 결제 승인 확정 (Apply Payment v2.2)",
                        "POST",
                        "/{partner}/naverpay/payments/v2.2/apply/payment",
                        "구매자 인증 후 전달된 paymentId를 Form-UrlEncoded로 전송해 단건 결제를 최종 승인 확정합니다(공식 권장 타임아웃 60초).",
                        "NaverPayApplyRequest",
                        "NaverPayApplyResponse",
                        true,
                        false,
                        true,
                        "X-NaverPay-Idempotency-Key",
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(
                                new DocLinkSpec("단건 결제 승인 API (v2.2)", "https://docs.pay.naver.com/docs/onetime-payment/payment/apply"),
                                new DocLinkSpec("멱등성 키 가이드", "https://docs.pay.naver.com/docs/common/idempotency")
                        ),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "단건 결제 승인 (Form-UrlEncoded 전송)",
                                "paymentId로 최종 승인 요청",
                                """
                                {
                                  "paymentId": "20261228NP100001"
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "naverpay.cancelPayment",
                        "NaverPayPaymentClient",
                        "cancelPayment",
                        "NaverPayPaymentClient#cancelPayment(HttpAuth, NaverPayCancelRequest, String)",
                        "단건·자동 공통 결제 취소 (Cancel Payment v1)",
                        "POST",
                        "/{partner}/naverpay/payments/v1/cancel",
                        "단건 또는 자동결제로 승인된 거래를 전액·부분 취소합니다(Success 및 원천사 지연 자동 재처리 대상인 CancelNotComplete 모두 수용).",
                        "NaverPayCancelRequest",
                        "NaverPayCancelResponse",
                        true,
                        false,
                        true,
                        "X-NaverPay-Idempotency-Key",
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(new DocLinkSpec("결제 취소 API (v1)", "https://docs.pay.naver.com/docs/onetime-payment/payment/cancel")),
                        List.of(
                                new PayloadPresetSpec(
                                        "full_cancel",
                                        "가맹점 전액 취소",
                                        "KRW 15,000 전액 취소 (cancelRequester=2: 가맹점 관리자)",
                                        """
                                        {
                                          "paymentId": "20261228NP100001",
                                          "cancelAmount": 15000,
                                          "cancelReason": "고객 요청에 의한 주문 취소",
                                          "cancelRequester": "2",
                                          "taxScopeAmount": 15000,
                                          "taxExScopeAmount": 0
                                        }"""
                                ),
                                new PayloadPresetSpec(
                                        "partial_compare_rest",
                                        "잔여 금액 대조 부분 취소",
                                        "KRW 5,000 부분 취소 + 예상 잔액(expectedRestAmount=10,000) 검증",
                                        """
                                        {
                                          "paymentId": "20261228NP100001",
                                          "cancelAmount": 5000,
                                          "cancelReason": "부분 상품 반품 취소",
                                          "cancelRequester": "2",
                                          "taxScopeAmount": 5000,
                                          "taxExScopeAmount": 0,
                                          "doCompareRest": 1,
                                          "expectedRestAmount": 10000
                                        }"""
                                )
                        )
                ),
                new ApiEndpointSpec(
                        "naverpay.getPaymentHistoryById",
                        "NaverPayPaymentClient",
                        "getPaymentHistoryById",
                        "NaverPayPaymentClient#getPaymentHistoryById(HttpAuth, String, NaverPayHistoryQueryRequest)",
                        "결제번호 단건 승인·취소 내역 조회 (History by PaymentId v2.3)",
                        "POST",
                        "/{partner}/naverpay/payments/v2.3/list/history/{paymentId}",
                        "특정 네이버페이 결제번호(paymentId)의 승인·취소 이력 및 정산 수수료 정보를 JSON으로 조회합니다(미확정 대사 용도).",
                        "NaverPayHistoryQueryRequest",
                        "NaverPayHistoryResponse",
                        true,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(new PathParamSpec("paymentId", "네이버페이 결제번호 (paymentId)", "20261228NP100001", false)),
                        List.of(new DocLinkSpec("결제 내역 조회 API (v2.3)", "https://docs.pay.naver.com/docs/onetime-payment/additional/payments_history")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "단건 전체 이력 조회",
                                "1페이지 · 50건 단건 이력 조회",
                                """
                                {
                                  "approvalType": "ALL",
                                  "pageNumber": 1,
                                  "rowsPerPage": 50
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "naverpay.listPaymentHistory",
                        "NaverPayPaymentClient",
                        "listPaymentHistory",
                        "NaverPayPaymentClient#listPaymentHistory(HttpAuth, NaverPayHistoryQueryRequest)",
                        "기간별 결제 내역 페이징 조회 (List Payment History v2.3)",
                        "POST",
                        "/{partner}/naverpay/payments/v2.3/list/history",
                        "시작·종료 일시(yyyyMMddHHmmss, 최대 31일) 기준으로 승인·취소 내역을 페이징 조회합니다.",
                        "NaverPayHistoryQueryRequest",
                        "NaverPayHistoryResponse",
                        true,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(new DocLinkSpec("결제 내역 조회 API (v2.3)", "https://docs.pay.naver.com/docs/onetime-payment/additional/payments_history")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "기간별 결제 내역 조회",
                                "2026-12-01 ~ 2026-12-28 전체 내역 페이징 조회",
                                """
                                {
                                  "startTime": "20261201000000",
                                  "endTime": "20261228235959",
                                  "approvalType": "ALL",
                                  "pageNumber": 1,
                                  "rowsPerPage": 20
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "naverpay.getCashReceiptAmount",
                        "NaverPayPaymentClient",
                        "getCashReceiptAmount",
                        "NaverPayPaymentClient#getCashReceiptAmount(HttpAuth, NaverPayCashReceiptRequest)",
                        "현금영수증 발행 대상 금액 조회 (Cash Receipt Amount v2)",
                        "POST",
                        "/{partner}/naverpay/payments/v2/receipt/cash-amount",
                        "최대 100개 결제번호에 대한 현금성 결제수단(계좌이체·네이버페이 머니/포인트 등) 현금영수증 발행 대상 금액을 조회합니다.",
                        "NaverPayCashReceiptRequest",
                        "NaverPayCashReceiptResponse",
                        true,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(new DocLinkSpec("현금영수증 금액 조회 API (v2)", "https://docs.pay.naver.com/docs/onetime-payment/additional/cash-receipt")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "결제번호별 현금영수증 금액 조회",
                                "단일·복수 paymentIds 일괄 조회",
                                """
                                {
                                  "paymentIds": [
                                    "20261228NP100001"
                                  ]
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "naverpay.confirmPurchase",
                        "NaverPayPaymentClient",
                        "confirmPurchase",
                        "NaverPayPaymentClient#confirmPurchase(HttpAuth, NaverPayPurchaseConfirmRequest, String)",
                        "거래 완료 / 구매확정 등록 (Purchase Confirm v1)",
                        "POST",
                        "/{partner}/naverpay/payments/v1/purchase-confirm",
                        "거래 완료일(구매확정일) 기준 정산 가맹점에서 해당 결제의 구매확정을 등록합니다.",
                        "NaverPayPurchaseConfirmRequest",
                        "NaverPayPurchaseConfirmResponse",
                        true,
                        false,
                        true,
                        "X-NaverPay-Idempotency-Key",
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(new DocLinkSpec("거래 완료 API (v1)", "https://docs.pay.naver.com/docs/onetime-payment/additional/purchase-confirm")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "가맹점 거래 완료 확정",
                                "requester=2 (가맹점 관리자) 구매확정 요청",
                                """
                                {
                                  "paymentId": "20261228NP100001",
                                  "requester": "2"
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "naverpay.reserveRegistration",
                        "NaverPayRecurrentClient",
                        "reserveRegistration",
                        "NaverPayRecurrentClient#reserveRegistration(HttpAuth, NaverPayRecurrentRegistReserveRequest, String)",
                        "자동결제 수단 등록 예약 — Non-SDK (Reserve Recurrent Registration v1)",
                        "POST",
                        "/{partner}/naverpay/payments/recurrent/regist/v1/reserve",
                        "자동·정기결제 수단 등록창 호출에 필요한 등록 예약번호(reserveId)를 Form-UrlEncoded로 요청해 발급받습니다.",
                        "NaverPayRecurrentRegistReserveRequest",
                        "NaverPayRecurrentRegistResponse",
                        true,
                        false,
                        true,
                        "X-NaverPay-Idempotency-Key",
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(new DocLinkSpec("자동결제 등록 예약 API (v1)", "https://docs.pay.naver.com/docs/more-information/non-sdk-integration/recurrent-regist-reserve")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "구독 멤버십 자동결제 등록 예약",
                                "월간 멤버십 KRW 9,900 자동결제 등록 예약",
                                """
                                {
                                  "productCode": "EBP-SUB-PLAN-PRO",
                                  "productName": "EBP 프로 멤버십 월간 정기구독",
                                  "productCount": 1,
                                  "totalPayAmount": 9900,
                                  "returnUrl": "https://pay.example.com/naverpay/recurrent-return",
                                  "merchantUserId": "USER-HASH-NPAY-01"
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "naverpay.approveRegistration",
                        "NaverPayRecurrentClient",
                        "approveRegistration",
                        "NaverPayRecurrentClient#approveRegistration(HttpAuth, NaverPayRecurrentRegistApprovalRequest, String)",
                        "자동결제 등록 완료 · recurrentId 발급 (Approve Registration v1)",
                        "POST",
                        "/{partner}/naverpay/payments/recurrent/regist/v1/approval",
                        "등록 인증 후 전달받은 reserveId·tempReceiptId로 정식 자동결제 등록번호(recurrentId)를 발급받습니다(민감 필드 자동 마스킹).",
                        "NaverPayRecurrentRegistApprovalRequest",
                        "NaverPayRecurrentRegistResponse",
                        true,
                        false,
                        true,
                        "X-NaverPay-Idempotency-Key",
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(new DocLinkSpec("자동결제 등록 완료 API (v1)", "https://docs.pay.naver.com/docs/recurrent-payment/binding/recurrent-register-approval")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "자동결제 등록 완료 (recurrentId 발급)",
                                "tempReceiptId와 응답 recurrentId는 로그·toString()에서 [MASKED]",
                                """
                                {
                                  "reserveId": "NPAY_REG_RES_20261228_01",
                                  "tempReceiptId": "TEMP_RCPT_20261228_SECRET_01"
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "naverpay.expireRegistration",
                        "NaverPayRecurrentClient",
                        "expireRegistration",
                        "NaverPayRecurrentClient#expireRegistration(HttpAuth, NaverPayRecurrentExpireRequest, String)",
                        "자동결제 등록 해지 (Expire Registration v1)",
                        "POST",
                        "/{partner}/naverpay/payments/recurrent/expire/v1/request",
                        "발급된 자동결제 등록번호(recurrentId)를 해지 처리합니다.",
                        "NaverPayRecurrentExpireRequest",
                        "NaverPayRecurrentExpireResponse",
                        true,
                        false,
                        true,
                        "X-NaverPay-Idempotency-Key",
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(new DocLinkSpec("자동결제 등록 해지 API (v1)", "https://docs.pay.naver.com/docs/recurrent-payment/binding/recurrent-expire-request")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "고객 요청 자동결제 해지",
                                "expireRequester=1(구매자) 해지 요청",
                                """
                                {
                                  "recurrentId": "20261228RE_MOCK_KEY_01",
                                  "expireRequester": "1",
                                  "expireReason": "고객 구독 해지 요청"
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "naverpay.listRegistrations",
                        "NaverPayRecurrentClient",
                        "listRegistrations",
                        "NaverPayRecurrentClient#listRegistrations(HttpAuth, NaverPayRecurrentListRequest)",
                        "자동결제 등록 상태·내역 조회 (List Registrations v1)",
                        "POST",
                        "/{partner}/naverpay/payments/recurrent/v1/list",
                        "단건 recurrentId 또는 기간·상태(VALID/EXPIRED/ALL) 조건으로 자동결제 등록 내역을 JSON으로 조회합니다.",
                        "NaverPayRecurrentListRequest",
                        "NaverPayRecurrentListResponse",
                        true,
                        false,
                        false,
                        null,
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(new DocLinkSpec("자동결제 등록 내역 조회 API (v1)", "https://docs.pay.naver.com/docs/recurrent-payment/binding/recurrent-regist-list")),
                        List.of(
                                new PayloadPresetSpec(
                                        "by_recurrent_id",
                                        "단건 recurrentId 상태 조회",
                                        "특정 자동결제 등록번호의 유효 여부 조회",
                                        """
                                        {
                                          "recurrentId": "20261228RE_MOCK_KEY_01"
                                        }"""
                                ),
                                new PayloadPresetSpec(
                                        "by_period",
                                        "기간별 유효 등록 목록 조회",
                                        "CREATED_DATE 기준 VALID 상태 페이징 조회",
                                        """
                                        {
                                          "searchDateType": "CREATED_DATE",
                                          "startTime": "20261201000000",
                                          "endTime": "20261228235959",
                                          "state": "VALID",
                                          "pageNumber": 1,
                                          "rowsPerPage": 20
                                        }"""
                                )
                        )
                ),
                new ApiEndpointSpec(
                        "naverpay.reserveRecurrentPayment",
                        "NaverPayRecurrentClient",
                        "reserveRecurrentPayment",
                        "NaverPayRecurrentClient#reserveRecurrentPayment(HttpAuth, NaverPayRecurrentPayReserveRequest, String)",
                        "자동·정기결제 과금 예약 (Reserve Recurrent Payment v3)",
                        "POST",
                        "/{partner}/naverpay/payments/recurrent/pay/v3/reserve",
                        "등록된 recurrentId에 대해 주기별 정기과금을 예약하고 승인용 paymentId를 발급받습니다.",
                        "NaverPayRecurrentPayReserveRequest",
                        "NaverPayRecurrentPayReserveResponse",
                        true,
                        false,
                        true,
                        "X-NaverPay-Idempotency-Key",
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(new DocLinkSpec("자동결제 예약 API (v3)", "https://docs.pay.naver.com/docs/recurrent-payment/payment/recurrent-pay-reserve")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "정기구독 회차 과금 예약",
                                "recurrentId 기반 KRW 9,900 정기과금 예약",
                                """
                                {
                                  "recurrentId": "20261228RE_MOCK_KEY_01",
                                  "totalPayAmount": 9900,
                                  "taxScopeAmount": 9900,
                                  "taxExScopeAmount": 0,
                                  "productName": "EBP 프로 멤버십 정기구독 1회차",
                                  "productCount": 1,
                                  "merchantPayId": "ORD-NPAY-REC-20261228-01",
                                  "merchantUserId": "USER-HASH-NPAY-01"
                                }"""
                        ))
                ),
                new ApiEndpointSpec(
                        "naverpay.approveRecurrentPayment",
                        "NaverPayRecurrentClient",
                        "approveRecurrentPayment",
                        "NaverPayRecurrentClient#approveRecurrentPayment(HttpAuth, NaverPayRecurrentPayApprovalRequest, String)",
                        "자동·정기결제 과금 승인 확정 (Approve Recurrent Payment v3)",
                        "POST",
                        "/{partner}/naverpay/payments/recurrent/pay/v3/approval",
                        "자동결제 과금 예약으로 발급받은 paymentId를 최종 승인 확정합니다(공식 권장 타임아웃 60초).",
                        "NaverPayRecurrentPayApprovalRequest",
                        "NaverPayApplyResponse",
                        true,
                        false,
                        true,
                        "X-NaverPay-Idempotency-Key",
                        null,
                        null,
                        null,
                        List.of(),
                        List.of(new DocLinkSpec("자동결제 승인 API (v3)", "https://docs.pay.naver.com/docs/recurrent-payment/payment/recurrent-pay-approval")),
                        List.of(new PayloadPresetSpec(
                                "default",
                                "자동결제 과금 승인 확정",
                                "예약 응답으로 받은 paymentId 승인",
                                """
                                {
                                  "paymentId": "20261228NP_REC_100001"
                                }"""
                        ))
                )
        );

        return new PgProviderSpec(
                "naverpay",
                "Naver Pay",
                "네이버페이 (단건 v2.2 · 자동결제 v3)",
                "Form + JSON · Multi-Header",
                "X-NaverPay-Idempotency-Key 지원",
                "NAVER_HEADERS",
                "NaverPayAuth.of(clientId, clientSecret, chainId)",
                "npay_mock_client_id_01",
                "npay_mock_client_secret_01",
                "",
                "X-NaverPay-Chain-Id",
                "선택: 그룹형/플랫폼 체인 ID (예: chain_group_kr_01)",
                "https://dev-pay.paygate.naver.com",
                "https://pay.paygate.naver.com",
                true,
                "https://docs.pay.naver.com/docs/common/online-payment-overview",
                "단건결제 예약·승인(v2.2)·취소·내역(v2.3)·현금영수증·거래완료 및 자동결제 등록·해지·과금(v3) 1:1 SDK (기본 파트너 경로 naverpay-partner, 60초 타임아웃)",
                apis
        );
    }
}
