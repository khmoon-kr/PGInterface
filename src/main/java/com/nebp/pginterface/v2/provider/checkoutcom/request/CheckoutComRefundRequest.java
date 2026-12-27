package com.nebp.pginterface.v2.provider.checkoutcom.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComItemInfo;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 체크아웃닷컴(Checkout.com) 매입 완료 거래의 환불(Refund) 요청 API({@code POST /payments/{id}/refunds})의
 * 요청 본문을 표현하는 불변 레코드입니다.
 *
 * <p>{@code amount}를 생략({@code null})하면 매입 금액 전액을 환불하며, 매입 금액보다 작은 값을 지정하면
 * 부분 환불로 처리됩니다.
 *
 * @param amount 환불 요청 금액({@code null}이면 전액 환불)
 * @param reference 가맹점 환불 참조 번호(선택)
 * @param items 환불 대상 상품 품목 목록(선택)
 * @param metadata 가맹점 사용자 정의 메타데이터 맵(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CheckoutComRefundRequest(
        Long amount,
        String reference,
        List<CheckoutComItemInfo> items,
        Map<String, Object> metadata
) {

    /**
     * 품목 리스트 및 메타데이터 맵이 {@code null}이 아닐 때 방어적 복사를 수행합니다.
     */
    public CheckoutComRefundRequest {
        items = (items != null) ? List.copyOf(items) : null;
        metadata = (metadata != null) ? Collections.unmodifiableMap(new LinkedHashMap<>(metadata)) : null;
    }

    /**
     * 매입된 금액 전액을 환불하는 {@link CheckoutComRefundRequest}를 생성합니다.
     *
     * @param reference 가맹점 환불 참조 번호(선택)
     * @return 전액 환불 요청 인스턴스
     */
    public static CheckoutComRefundRequest full(String reference) {
        return new CheckoutComRefundRequest(null, reference, null, null);
    }

    /**
     * 지정된 부분 금액을 환불하는 {@link CheckoutComRefundRequest}를 생성합니다.
     *
     * @param amount 부분 환불 금액
     * @param reference 가맹점 환불 참조 번호(선택)
     * @return 부분 환불 요청 인스턴스
     */
    public static CheckoutComRefundRequest partial(Long amount, String reference) {
        return new CheckoutComRefundRequest(amount, reference, null, null);
    }
}
