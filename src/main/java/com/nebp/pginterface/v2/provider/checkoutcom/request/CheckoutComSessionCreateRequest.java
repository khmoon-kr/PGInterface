package com.nebp.pginterface.v2.provider.checkoutcom.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComBillingDescriptorInfo;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComBillingInfo;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComCustomerInfo;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComItemInfo;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComRiskInfo;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComShippingInfo;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComThreeDsOption;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 체크아웃닷컴(Checkout.com) Flow 결제 세션 생성 API({@code POST /payment-sessions})의
 * 요청 본문을 표현하는 불변 레코드입니다.
 *
 * @param amount 결제 요청 금액(통화 최소 단위 정수, 필수)
 * @param currency ISO 4217 3자리 통화 코드(예: {@code GBP}, {@code USD}, {@code EUR}, 필수)
 * @param billing 청구지 주소·연락처 정보(필수 또는 결제수단별 조건부 필수)
 * @param successUrl 비동기 인증·리다이렉트 성공 후 복귀할 가맹점 URL(필수)
 * @param failureUrl 비동기 인증·리다이렉트 실패 후 복귀할 가맹점 URL(필수)
 * @param reference 가맹점 주문 참조 번호(선택)
 * @param description 결제 설명(선택)
 * @param displayName Flow 결제 화면에 표시할 상점명(선택)
 * @param processingChannelId 처리 채널 식별자(예: {@code pc_...}, 멀티 채널 계정 시 선택/필수)
 * @param customer 구매 고객 정보(선택)
 * @param shipping 배송지 정보(선택)
 * @param paymentType 결제 유형(예: {@code Regular}, {@code Recurring}, 선택)
 * @param billingDescriptor 카드 명세서 표기 정보(선택)
 * @param capture 즉시 자동 매입 여부({@code false}이면 수동 매입 대기, 선택)
 * @param captureOn 예약 자동 매입 일시(ISO-8601 UTC 문자열, 선택)
 * @param threeDs 3D Secure 인증 옵션(선택)
 * @param risk 사기 탐지(Fraud Detection) 옵션(선택)
 * @param enabledPaymentMethods 노출을 허용할 결제수단 코드 목록(선택)
 * @param disabledPaymentMethods 노출을 제외할 결제수단 코드 목록(선택)
 * @param items 주문 상품 품목 목록(선택)
 * @param locale Flow UI 로케일 코드(예: {@code en-GB}, {@code ko-KR}, 선택)
 * @param ipAddress 고객 클라이언트 IP 주소(선택)
 * @param metadata 가맹점 사용자 정의 메타데이터 맵(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CheckoutComSessionCreateRequest(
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
        @JsonProperty("billing_descriptor") CheckoutComBillingDescriptorInfo billingDescriptor,
        Boolean capture,
        @JsonProperty("capture_on") String captureOn,
        @JsonProperty("3ds") CheckoutComThreeDsOption threeDs,
        CheckoutComRiskInfo risk,
        @JsonProperty("enabled_payment_methods") List<String> enabledPaymentMethods,
        @JsonProperty("disabled_payment_methods") List<String> disabledPaymentMethods,
        List<CheckoutComItemInfo> items,
        String locale,
        @JsonProperty("ip_address") String ipAddress,
        Map<String, Object> metadata
) {

    /**
     * 컬렉션 및 맵 필드가 {@code null}이 아닐 때 불변 사본으로 방어적 복사를 수행합니다.
     */
    public CheckoutComSessionCreateRequest {
        enabledPaymentMethods = copyList(enabledPaymentMethods);
        disabledPaymentMethods = copyList(disabledPaymentMethods);
        items = copyList(items);
        metadata = copyMap(metadata);
    }

    /**
     * 리스트가 {@code null}이 아니면 불변 사본을 반환합니다.
     *
     * @param source 원본 리스트
     * @param <T> 원소 타입
     * @return 불변 리스트 사본(원본이 {@code null}이면 {@code null})
     */
    private static <T> List<T> copyList(List<T> source) {
        return (source != null) ? List.copyOf(source) : null;
    }

    /**
     * 맵이 {@code null}이 아니면 읽기 전용 {@link LinkedHashMap} 사본을 반환합니다.
     *
     * @param source 원본 맵
     * @return 읽기 전용 맵 사본(원본이 {@code null}이면 {@code null})
     */
    private static Map<String, Object> copyMap(Map<String, Object> source) {
        return (source != null) ? Collections.unmodifiableMap(new LinkedHashMap<>(source)) : null;
    }
}
