package com.nebp.pginterface.v2.provider.checkoutcom.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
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
 * 체크아웃닷컴(Checkout.com) 사전 세션 없이 수집한 결제 정보로 세션 생성과 결제 제출을 한 번에 수행하는
 * API({@code POST /payment-sessions/complete})의 요청 본문을 표현하는 불변 레코드입니다.
 *
 * <p>{@link #toString()}은 {@code sessionData} 평문이 노출되지 않도록 {@code [MASKED]}로 출력합니다.
 *
 * @param sessionData Flow 컴포넌트에서 수집된 인코딩 결제 세션 데이터(필수, {@link #toString()}에서 마스킹)
 * @param amount 결제 요청 금액(통화 최소 단위 정수, 필수)
 * @param currency ISO 4217 3자리 통화 코드(필수)
 * @param billing 청구지 주소·연락처 정보(선택/조건부 필수)
 * @param successUrl 비동기 리다이렉트 성공 복귀 URL(선택/조건부 필수)
 * @param failureUrl 비동기 리다이렉트 실패 복귀 URL(선택/조건부 필수)
 * @param reference 가맹점 주문 참조 번호(선택)
 * @param description 결제 설명(선택)
 * @param displayName 화면 표기 상점명(선택)
 * @param processingChannelId 처리 채널 식별자(예: {@code pc_...}, 선택)
 * @param customer 고객 정보(선택)
 * @param shipping 배송지 정보(선택)
 * @param paymentType 결제 유형(예: {@code Regular}, 선택)
 * @param capture 자동 매입 여부(선택)
 * @param captureOn 예약 자동 매입 일시(선택)
 * @param threeDs 3D Secure 인증 옵션(선택)
 * @param items 주문 상품 품목 목록(선택)
 * @param ipAddress 고객 클라이언트 IP 주소(선택)
 * @param metadata 가맹점 사용자 정의 메타데이터 맵(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CheckoutComSessionCompleteRequest(
        @JsonProperty("session_data") String sessionData,
        Long amount,
        String currency,
        CheckoutComBillingInfo billing,
        @JsonProperty("success_url") String successUrl,
        @JsonProperty("failure_url") String failureUrl,
        String reference,
        String description,
        @JsonProperty("display_name") String displayName,
        @JsonProperty("processing_channel_id") String processingChannelId,
        CheckoutComCustomerInfo customer,
        CheckoutComShippingInfo shipping,
        @JsonProperty("payment_type") String paymentType,
        Boolean capture,
        @JsonProperty("capture_on") String captureOn,
        @JsonProperty("3ds") CheckoutComThreeDsOption threeDs,
        List<CheckoutComItemInfo> items,
        @JsonProperty("ip_address") String ipAddress,
        Map<String, Object> metadata
) {

    /**
     * 품목 리스트 및 메타데이터 맵이 {@code null}이 아닐 때 방어적 복사를 수행합니다.
     */
    public CheckoutComSessionCompleteRequest {
        items = (items != null) ? List.copyOf(items) : null;
        metadata = (metadata != null) ? Collections.unmodifiableMap(new LinkedHashMap<>(metadata)) : null;
    }

    /**
     * 로그나 디버그 출력 시 {@code sessionData} 평문이 노출되지 않도록 마스킹된 문자열을 반환합니다.
     *
     * @return 민감 세션 데이터가 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "CheckoutComSessionCompleteRequest[sessionData=" + (sessionData != null ? "[MASKED]" : "null")
                + ", amount=" + amount
                + ", currency=" + currency
                + ", reference=" + reference
                + ", processingChannelId=" + processingChannelId
                + ", capture=" + capture + "]";
    }
}
