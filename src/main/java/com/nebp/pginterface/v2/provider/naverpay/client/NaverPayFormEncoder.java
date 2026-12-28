package com.nebp.pginterface.v2.provider.naverpay.client;

import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayApplyRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayCancelRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayPurchaseConfirmRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayRecurrentExpireRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayRecurrentPayApprovalRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayRecurrentPayReserveRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayRecurrentRegistApprovalRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayRecurrentRegistReserveRequest;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * 네이버페이(Naver Pay)의 {@code application/x-www-form-urlencoded} 엔드포인트 요청 레코드를
 * UTF-8 퍼센트 인코딩된 폼 문자열로 직렬화하는 내부 헬퍼 클래스입니다.
 */
final class NaverPayFormEncoder {

    /**
     * 정적 인코더 클래스의 인스턴스화를 방지하는 private 생성자입니다.
     */
    private NaverPayFormEncoder() {
    }

    /**
     * 단건 결제 승인 요청({@link NaverPayApplyRequest})을 폼 문자열로 인코딩합니다.
     *
     * @param req 단건 결제 승인 요청 DTO
     * @return URL 인코딩된 폼 본문 문자열
     */
    static String encodeApply(NaverPayApplyRequest req) {
        StringBuilder sb = new StringBuilder();
        add(sb, "paymentId", req.paymentId());
        return sb.toString();
    }

    /**
     * 단건·자동결제 공통 결제 취소 요청({@link NaverPayCancelRequest})을 폼 문자열로 인코딩합니다.
     *
     * @param req 결제 취소 요청 DTO
     * @return URL 인코딩된 폼 본문 문자열
     */
    static String encodeCancel(NaverPayCancelRequest req) {
        StringBuilder sb = new StringBuilder();
        add(sb, "paymentId", req.paymentId());
        add(sb, "merchantPayTransactionKey", req.merchantPayTransactionKey());
        add(sb, "cancelAmount", req.cancelAmount());
        add(sb, "cancelReason", req.cancelReason());
        add(sb, "cancelRequester", req.cancelRequester());
        add(sb, "taxScopeAmount", req.taxScopeAmount());
        add(sb, "taxExScopeAmount", req.taxExScopeAmount());
        add(sb, "environmentDepositAmount", req.environmentDepositAmount());
        add(sb, "doCompareRest", req.doCompareRest());
        add(sb, "expectedRestAmount", req.expectedRestAmount());
        return sb.toString();
    }

    /**
     * 거래 완료(구매확정) 요청({@link NaverPayPurchaseConfirmRequest})을 폼 문자열로 인코딩합니다.
     *
     * @param req 거래 완료 요청 DTO
     * @return URL 인코딩된 폼 본문 문자열
     */
    static String encodePurchaseConfirm(NaverPayPurchaseConfirmRequest req) {
        StringBuilder sb = new StringBuilder();
        add(sb, "paymentId", req.paymentId());
        add(sb, "requester", req.requester());
        return sb.toString();
    }

    /**
     * 자동결제 등록 예약 요청({@link NaverPayRecurrentRegistReserveRequest})을 폼 문자열로 인코딩합니다.
     *
     * @param req 자동결제 등록 예약 요청 DTO
     * @return URL 인코딩된 폼 본문 문자열
     */
    static String encodeRegistReserve(NaverPayRecurrentRegistReserveRequest req) {
        StringBuilder sb = new StringBuilder();
        add(sb, "productCode", req.productCode());
        add(sb, "productName", req.productName());
        add(sb, "productCount", req.productCount());
        add(sb, "totalPayAmount", req.totalPayAmount());
        add(sb, "returnUrl", req.returnUrl());
        add(sb, "merchantUserId", req.merchantUserId());
        add(sb, "purchaserName", req.purchaserName());
        add(sb, "purchaserBirthday", req.purchaserBirthday());
        add(sb, "subMerchantName", req.subMerchantName());
        add(sb, "subMerchantId", req.subMerchantId());
        return sb.toString();
    }

    /**
     * 자동결제 등록 완료 요청({@link NaverPayRecurrentRegistApprovalRequest})을 폼 문자열로 인코딩합니다.
     *
     * @param req 자동결제 등록 완료 요청 DTO
     * @return URL 인코딩된 폼 본문 문자열
     */
    static String encodeRegistApproval(NaverPayRecurrentRegistApprovalRequest req) {
        StringBuilder sb = new StringBuilder();
        add(sb, "reserveId", req.reserveId());
        add(sb, "tempReceiptId", req.tempReceiptId());
        return sb.toString();
    }

    /**
     * 자동결제 등록 해지 요청({@link NaverPayRecurrentExpireRequest})을 폼 문자열로 인코딩합니다.
     *
     * @param req 자동결제 등록 해지 요청 DTO
     * @return URL 인코딩된 폼 본문 문자열
     */
    static String encodeExpire(NaverPayRecurrentExpireRequest req) {
        StringBuilder sb = new StringBuilder();
        add(sb, "recurrentId", req.recurrentId());
        add(sb, "expireRequester", req.expireRequester());
        add(sb, "expireReason", req.expireReason());
        return sb.toString();
    }

    /**
     * 자동결제 과금 예약 요청({@link NaverPayRecurrentPayReserveRequest})을 폼 문자열로 인코딩합니다.
     *
     * @param req 자동결제 과금 예약 요청 DTO
     * @return URL 인코딩된 폼 본문 문자열
     */
    static String encodeRecurrentPayReserve(NaverPayRecurrentPayReserveRequest req) {
        StringBuilder sb = new StringBuilder();
        add(sb, "recurrentId", req.recurrentId());
        add(sb, "totalPayAmount", req.totalPayAmount());
        add(sb, "taxScopeAmount", req.taxScopeAmount());
        add(sb, "taxExScopeAmount", req.taxExScopeAmount());
        add(sb, "productName", req.productName());
        add(sb, "productCount", req.productCount());
        add(sb, "merchantPayId", req.merchantPayId());
        add(sb, "merchantPayTransactionKey", req.merchantPayTransactionKey());
        add(sb, "merchantUserId", req.merchantUserId());
        add(sb, "merchantExtraParameter", req.merchantExtraParameter());
        add(sb, "useCfmYmdt", req.useCfmYmdt());
        add(sb, "subMerchantName", req.subMerchantName());
        add(sb, "subMerchantId", req.subMerchantId());
        add(sb, "subMerchantBusinessNo", req.subMerchantBusinessNo());
        add(sb, "subMerchantPayId", req.subMerchantPayId());
        add(sb, "subMerchantTelephoneNo", req.subMerchantTelephoneNo());
        add(sb, "subMerchantCustomerServiceUrl", req.subMerchantCustomerServiceUrl());
        add(sb, "subMerchantUrl", req.subMerchantUrl());
        return sb.toString();
    }

    /**
     * 자동결제 과금 승인 요청({@link NaverPayRecurrentPayApprovalRequest})을 폼 문자열로 인코딩합니다.
     *
     * @param req 자동결제 과금 승인 요청 DTO
     * @return URL 인코딩된 폼 본문 문자열
     */
    static String encodeRecurrentPayApproval(NaverPayRecurrentPayApprovalRequest req) {
        StringBuilder sb = new StringBuilder();
        add(sb, "paymentId", req.paymentId());
        return sb.toString();
    }

    /**
     * 값이 {@code null}이 아닌 경우에만 UTF-8 퍼센트 인코딩된 {@code key=value} 쌍을 빌더에 추가합니다.
     *
     * @param sb 대상 {@link StringBuilder}
     * @param key 폼 파라미터 키
     * @param value 폼 파라미터 값({@code null}이면 생략)
     */
    private static void add(StringBuilder sb, String key, Object value) {
        if (value == null) {
            return;
        }
        if (!sb.isEmpty()) {
            sb.append('&');
        }
        sb.append(URLEncoder.encode(key, StandardCharsets.UTF_8))
                .append('=')
                .append(URLEncoder.encode(String.valueOf(value), StandardCharsets.UTF_8));
    }
}
