package com.nebp.pginterface.v2.provider.paypal.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 페이팔 Web SDK v6 체크아웃 및 Vault 결제수단 저장 흐름의 구매자 경험 설정({@code experience_context})을
 * 표현하는 불변 레코드입니다.
 *
 * @param brandName 결제창에 노출할 가맹점 브랜드명({@code brand_name}, 선택)
 * @param locale BCP-47 로케일 태그(예: {@code "en-US"}, {@code "ko-KR"}, 선택)
 * @param shippingPreference 배송지 수집 정책({@code GET_FROM_FILE}, {@code NO_SHIPPING}, {@code SET_PROVIDED_ADDRESS}, 선택)
 * @param userAction 결제창 버튼 동작({@code PAY_NOW} 또는 {@code CONTINUE}, 선택)
 * @param paymentMethodPreference 즉시 결제 선호 정책({@code IMMEDIATE_PAYMENT_REQUIRED} 등, 선택)
 * @param returnUrl 구매자 인증 승인 후 복귀할 URL({@code return_url}, 선택)
 * @param cancelUrl 구매자 취소 시 복귀할 URL({@code cancel_url}, 선택)
 * @param vaultInstruction Vault 저장 시점 지시자({@code ON_PAYER_APPROVAL}, {@code ON_CREATE_PAYMENT_TOKENS}, 선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalExperienceContext(
        @JsonProperty("brand_name") String brandName,
        String locale,
        @JsonProperty("shipping_preference") String shippingPreference,
        @JsonProperty("user_action") String userAction,
        @JsonProperty("payment_method_preference") String paymentMethodPreference,
        @JsonProperty("return_url") String returnUrl,
        @JsonProperty("cancel_url") String cancelUrl,
        @JsonProperty("vault_instruction") String vaultInstruction
) {
}
