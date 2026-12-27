package com.nebp.pginterface.v2.provider.checkoutcom.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComBillingDescriptorInfo;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComCustomerInfo;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComItemInfo;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComPaymentSource;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComProcessingInfo;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComRiskInfo;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComShippingInfo;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComThreeDsOption;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 체크아웃닷컴(Checkout.com) Unified Payments 승인·결제 요청 API({@code POST /payments})의
 * 요청 본문을 표현하는 불변 레코드입니다.
 *
 * <p>일회용 토큰({@code tok_...}), 저장된 Instrument ID({@code src_...}) 기반 CIT/MIT 정기결제,
 * 네트워크 토큰 및 폴백 카드({@code fallback_source}) 시나리오를 모두 지원하며, 민감 카드·토큰 필드는
 * {@link CheckoutComPaymentSource#toString()}에서 마스킹됩니다.
 *
 * @param source 주 결제 수단 정보(필수)
 * @param fallbackSource 네트워크 토큰 거절 시 재시도할 폴백 카드 수단(선택)
 * @param amount 결제 요청 금액(통화 최소 단위 정수, 카드 검증 시 {@code 0} 가능)
 * @param currency ISO 4217 3자리 통화 코드(필수)
 * @param paymentType 결제 유형(예: {@code Regular}, {@code Recurring}, {@code Unscheduled}, {@code Installment}, {@code MOTO}, 선택)
 * @param merchantInitiated 가맹점 주도 거래(MIT) 여부(정기·비정기 자동과금 시 {@code true}, 선택)
 * @param reference 가맹점 주문 참조 번호(선택)
 * @param description 결제 설명(선택)
 * @param authorizationType 승인 유형(예: {@code Final}, {@code Estimated}, 선택)
 * @param capture 즉시 자동 매입 여부({@code false}이면 승인만 수행, 선택)
 * @param captureOn 예약 자동 매입 일시(ISO-8601 UTC 문자열, 선택)
 * @param customer 고객 정보(선택)
 * @param billingDescriptor 카드 명세서 표기 정보(선택)
 * @param shipping 배송지 정보(선택)
 * @param previousPaymentId MIT 재결제 시 최초 CIT 원거래 결제 ID(예: {@code pay_...} 또는 스킴 트랜잭션 ID, 선택)
 * @param processingChannelId 처리 채널 식별자(예: {@code pc_...}, 선택)
 * @param threeDs 3D Secure 인증 설정(선택)
 * @param risk 사기 탐지 설정(선택)
 * @param successUrl 3DS 등 비동기 인증 성공 복귀 URL(선택)
 * @param failureUrl 3DS 등 비동기 인증 실패 복귀 URL(선택)
 * @param paymentIp 고객 결제 요청 IP 주소(선택)
 * @param processing 네트워크 토큰 우선순위 등 매입 처리 옵션(선택)
 * @param items 주문 상품 품목 목록(선택)
 * @param metadata 가맹점 사용자 정의 메타데이터 맵(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CheckoutComPaymentRequest(
        CheckoutComPaymentSource source,
        @JsonProperty("fallback_source") CheckoutComPaymentSource fallbackSource,
        Long amount,
        String currency,
        @JsonProperty("payment_type") String paymentType,
        @JsonProperty("merchant_initiated") Boolean merchantInitiated,
        String reference,
        String description,
        @JsonProperty("authorization_type") String authorizationType,
        Boolean capture,
        @JsonProperty("capture_on") String captureOn,
        CheckoutComCustomerInfo customer,
        @JsonProperty("billing_descriptor") CheckoutComBillingDescriptorInfo billingDescriptor,
        CheckoutComShippingInfo shipping,
        @JsonProperty("previous_payment_id") String previousPaymentId,
        @JsonProperty("processing_channel_id") String processingChannelId,
        @JsonProperty("3ds") CheckoutComThreeDsOption threeDs,
        CheckoutComRiskInfo risk,
        @JsonProperty("success_url") String successUrl,
        @JsonProperty("failure_url") String failureUrl,
        @JsonProperty("payment_ip") String paymentIp,
        CheckoutComProcessingInfo processing,
        List<CheckoutComItemInfo> items,
        Map<String, Object> metadata
) {

    /**
     * 품목 리스트 및 메타데이터 맵이 {@code null}이 아닐 때 방어적 복사를 수행합니다.
     */
    public CheckoutComPaymentRequest {
        items = (items != null) ? List.copyOf(items) : null;
        metadata = (metadata != null) ? Collections.unmodifiableMap(new LinkedHashMap<>(metadata)) : null;
    }
}
