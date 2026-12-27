package com.nebp.pginterface.v2.provider.checkoutcom.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComBillingDescriptorInfo;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComBillingInfo;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComCustomerInfo;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComItemInfo;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComShippingInfo;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComThreeDsOption;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 체크아웃닷컴(Checkout.com) 기존 Flow 결제 세션 제출 API({@code POST /payment-sessions/{id}/submit})의
 * 요청 본문을 표현하는 불변 레코드입니다.
 *
 * <p>프론트엔드 Flow {@code handleSubmit} 콜백에서 수집한 {@code session_data} 평문이 로그나
 * 디버그 문자열로 노출되지 않도록 {@link #toString()}에서 {@code [MASKED]}로 출력합니다.
 *
 * @param sessionData Flow 컴포넌트에서 수집된 인코딩 결제 세션 데이터(필수, {@link #toString()}에서 마스킹)
 * @param amount 동적 변경할 결제 금액(통화 최소 단위 정수, 선택)
 * @param currency 변경할 ISO 4217 통화 코드(선택)
 * @param reference 가맹점 주문 참조 번호(선택)
 * @param paymentType 결제 유형(예: {@code Regular}, {@code Recurring}, 선택)
 * @param billing 청구지 정보 오버라이드(선택)
 * @param customer 고객 정보 오버라이드(선택)
 * @param shipping 배송지 정보 오버라이드(선택)
 * @param billingDescriptor 카드 명세서 표기 오버라이드(선택)
 * @param capture 자동 매입 여부 오버라이드(선택)
 * @param captureOn 예약 자동 매입 일시 오버라이드(선택)
 * @param threeDs 3DS 인증 옵션 오버라이드(선택)
 * @param items 주문 품목 목록 오버라이드(선택)
 * @param ipAddress 고객 클라이언트 IP 주소(선택)
 * @param successUrl 성공 복귀 URL 오버라이드(선택)
 * @param failureUrl 실패 복귀 URL 오버라이드(선택)
 * @param metadata 가맹점 사용자 정의 메타데이터 맵(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CheckoutComSessionSubmitRequest(
        @JsonProperty("session_data") String sessionData,
        Long amount,
        String currency,
        String reference,
        @JsonProperty("payment_type") String paymentType,
        CheckoutComBillingInfo billing,
        CheckoutComCustomerInfo customer,
        CheckoutComShippingInfo shipping,
        @JsonProperty("billing_descriptor") CheckoutComBillingDescriptorInfo billingDescriptor,
        Boolean capture,
        @JsonProperty("capture_on") String captureOn,
        @JsonProperty("3ds") CheckoutComThreeDsOption threeDs,
        List<CheckoutComItemInfo> items,
        @JsonProperty("ip_address") String ipAddress,
        @JsonProperty("success_url") String successUrl,
        @JsonProperty("failure_url") String failureUrl,
        Map<String, Object> metadata
) {

    /**
     * 품목 리스트 및 메타데이터 맵이 {@code null}이 아닐 때 방어적 복사를 수행합니다.
     */
    public CheckoutComSessionSubmitRequest {
        items = (items != null) ? List.copyOf(items) : null;
        metadata = (metadata != null) ? Collections.unmodifiableMap(new LinkedHashMap<>(metadata)) : null;
    }

    /**
     * {@code sessionData}만 지정한 기본 Flow 세션 제출 요청을 생성합니다.
     *
     * @param sessionData Flow {@code handleSubmit}에서 전달받은 세션 데이터
     * @return {@link CheckoutComSessionSubmitRequest} 인스턴스
     */
    public static CheckoutComSessionSubmitRequest ofSessionData(String sessionData) {
        return new CheckoutComSessionSubmitRequest(
                sessionData, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null
        );
    }

    /**
     * 로그나 디버그 출력 시 {@code sessionData} 평문이 노출되지 않도록 마스킹된 문자열을 반환합니다.
     *
     * @return 민감 세션 데이터가 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "CheckoutComSessionSubmitRequest[sessionData=" + (sessionData != null ? "[MASKED]" : "null")
                + ", amount=" + amount
                + ", currency=" + currency
                + ", reference=" + reference
                + ", paymentType=" + paymentType
                + ", capture=" + capture
                + ", threeDs=" + threeDs + "]";
    }
}
