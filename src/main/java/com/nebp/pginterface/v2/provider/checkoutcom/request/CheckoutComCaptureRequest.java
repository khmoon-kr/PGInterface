package com.nebp.pginterface.v2.provider.checkoutcom.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComBillingDescriptorInfo;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComCustomerInfo;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComItemInfo;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComShippingInfo;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 체크아웃닷컴(Checkout.com) 수동 매입(Capture) 요청 API({@code POST /payments/{id}/captures})의
 * 요청 본문을 표현하는 불변 레코드입니다.
 *
 * <p>{@code amount}를 생략({@code null})하면 잔여 승인 금액 전액을 매입하며, 다중 부분 매입 시에는
 * {@code captureType}을 {@code "NonFinal"}로 지정합니다(기본값 {@code "Final"}).
 *
 * @param amount 매입 요청 금액({@code null}이면 전액 매입)
 * @param captureType 매입 유형({@code Final} 또는 {@code NonFinal}, 선택)
 * @param reference 가맹점 매입 참조 번호(선택)
 * @param customer 고객 정보(선택)
 * @param description 매입 설명(선택)
 * @param billingDescriptor 카드 명세서 표기 정보(선택)
 * @param shipping 배송지 정보(선택)
 * @param items 매입 대상 품목 목록(선택)
 * @param metadata 가맹점 사용자 정의 메타데이터 맵(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CheckoutComCaptureRequest(
        Long amount,
        @JsonProperty("capture_type") String captureType,
        String reference,
        CheckoutComCustomerInfo customer,
        String description,
        @JsonProperty("billing_descriptor") CheckoutComBillingDescriptorInfo billingDescriptor,
        CheckoutComShippingInfo shipping,
        List<CheckoutComItemInfo> items,
        Map<String, Object> metadata
) {

    /**
     * 품목 리스트 및 메타데이터 맵이 {@code null}이 아닐 때 방어적 복사를 수행합니다.
     */
    public CheckoutComCaptureRequest {
        items = (items != null) ? List.copyOf(items) : null;
        metadata = (metadata != null) ? Collections.unmodifiableMap(new LinkedHashMap<>(metadata)) : null;
    }

    /**
     * 승인된 금액 전액을 최종 매입하는 {@link CheckoutComCaptureRequest}를 생성합니다.
     *
     * @param reference 가맹점 매입 참조 번호(선택)
     * @return 전액 매입 요청 인스턴스
     */
    public static CheckoutComCaptureRequest full(String reference) {
        return new CheckoutComCaptureRequest(null, null, reference, null, null, null, null, null, null);
    }

    /**
     * 지정된 부분 금액과 매입 유형({@code Final}/{@code NonFinal})으로 부분 매입 요청을 생성합니다.
     *
     * @param amount 부분 매입 금액
     * @param captureType 매입 유형({@code Final} 또는 {@code NonFinal})
     * @param reference 가맹점 매입 참조 번호(선택)
     * @return 부분 매입 요청 인스턴스
     */
    public static CheckoutComCaptureRequest partial(Long amount, String captureType, String reference) {
        return new CheckoutComCaptureRequest(amount, captureType, reference, null, null, null, null, null, null);
    }
}
