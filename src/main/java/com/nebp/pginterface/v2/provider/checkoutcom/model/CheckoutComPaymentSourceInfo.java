package com.nebp.pginterface.v2.provider.checkoutcom.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 체크아웃닷컴(Checkout.com) 결제 응답의 결제 수단 메타데이터({@code source})를 표현하는
 * 불변 레코드입니다.
 *
 * @param type 결제 수단 유형(예: {@code card})
 * @param id 향후 정기·재결제에 사용할 수 있는 저장 Instrument ID(예: {@code src_...})
 * @param billingAddress 청구지 주소
 * @param phone 청구지 연락처
 * @param expiryMonth 카드 만료 월
 * @param expiryYear 카드 만료 연도(4자리)
 * @param name 카드 소유자명
 * @param scheme 카드 브랜드 스킴(예: {@code Visa}, {@code Mastercard})
 * @param last4 카드 번호 끝 4자리
 * @param fingerprint 카드 고유 지문 해시
 * @param bin 카드 BIN(앞 6~8자리)
 * @param cardType 카드 종류(예: {@code Credit}, {@code Debit})
 * @param cardCategory 카드 등급 분류(예: {@code Consumer}, {@code Commercial})
 * @param issuer 발급사명
 * @param issuerCountry 발급 국가 ISO 2자리 코드
 * @param productId 카드 브랜드 상품 코드
 * @param productType 카드 브랜드 상품명
 * @param avsCheck 주소 검증(AVS) 결과 코드
 * @param cvvCheck CVV 검증 결과 코드
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CheckoutComPaymentSourceInfo(
        String type,
        String id,
        @JsonProperty("billing_address") CheckoutComAddressInfo billingAddress,
        CheckoutComPhoneInfo phone,
        @JsonProperty("expiry_month") Integer expiryMonth,
        @JsonProperty("expiry_year") Integer expiryYear,
        String name,
        String scheme,
        String last4,
        String fingerprint,
        String bin,
        @JsonProperty("card_type") String cardType,
        @JsonProperty("card_category") String cardCategory,
        String issuer,
        @JsonProperty("issuer_country") String issuerCountry,
        @JsonProperty("product_id") String productId,
        @JsonProperty("product_type") String productType,
        @JsonProperty("avs_check") String avsCheck,
        @JsonProperty("cvv_check") String cvvCheck
) {
}
