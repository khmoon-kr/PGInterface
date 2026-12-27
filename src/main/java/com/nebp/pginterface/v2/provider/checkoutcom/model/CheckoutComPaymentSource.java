package com.nebp.pginterface.v2.provider.checkoutcom.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 체크아웃닷컴(Checkout.com) Unified Payments 요청({@code POST /payments})의 결제 수단
 * ({@code source} 및 {@code fallback_source})을 표현하는 불변 레코드입니다.
 *
 * <p>일회용 토큰({@code type = "token"}), 저장된 결제수단 Instrument ID({@code type = "id"},
 * {@code src_...}), 네트워크 토큰({@code type = "network_token"}) 및 SAQ-D 직접 카드
 * ({@code type = "card"})를 단일 스키마로 지원하며, {@link #toString()}에서
 * {@code token}, {@code number}, {@code cvv}, {@code cryptogram} 평문 노출을 완전히 차단합니다.
 *
 * @param type 결제 수단 유형({@code token}, {@code id}, {@code network_token}, {@code card})
 * @param token 일회용 토큰({@code tok_...}) 또는 네트워크 토큰 번호({@link #toString()}에서 마스킹)
 * @param id 저장된 결제 수단 식별자(예: {@code src_...})
 * @param number 카드 PAN 번호({@code type = "card"} 전용, {@link #toString()}에서 마스킹)
 * @param expiryMonth 유효기간 월(1~12, 선택)
 * @param expiryYear 유효기간 4자리 연도(예: {@code 2029}, 선택)
 * @param name 카드 소유자명(선택)
 * @param cvv 카드 보안 코드 CVV({@link #toString()}에서 마스킹, 선택)
 * @param tokenType 네트워크 토큰 유형(예: {@code vts}, {@code mdes}, {@code applepay}, {@code googlepay}, 선택)
 * @param cryptogram 네트워크 토큰 암호화 그램({@link #toString()}에서 마스킹, 선택)
 * @param eci 네트워크 토큰 ECI 값(선택)
 * @param billingAddress 청구지 주소(선택)
 * @param phone 청구지 전화번호(선택)
 * @param stored 저장된 결제 수단 사용 여부 플래그(선택)
 * @param storeForFutureUse 향후 재사용을 위한 카드 저장 요청 여부(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CheckoutComPaymentSource(
        String type,
        String token,
        String id,
        String number,
        @JsonProperty("expiry_month") Integer expiryMonth,
        @JsonProperty("expiry_year") Integer expiryYear,
        String name,
        String cvv,
        @JsonProperty("token_type") String tokenType,
        String cryptogram,
        String eci,
        @JsonProperty("billing_address") CheckoutComAddressInfo billingAddress,
        CheckoutComPhoneInfo phone,
        Boolean stored,
        @JsonProperty("store_for_future_use") Boolean storeForFutureUse
) {

    /**
     * Flow 또는 Frames에서 발급된 일회용 토큰({@code tok_...}) 기반 결제 수단을 생성합니다.
     *
     * @param token 일회용 결제 토큰
     * @return {@code type = "token"}인 {@link CheckoutComPaymentSource}
     */
    public static CheckoutComPaymentSource ofToken(String token) {
        return new CheckoutComPaymentSource(
                "token", token, null, null, null, null, null, null,
                null, null, null, null, null, null, null
        );
    }

    /**
     * Vault에 저장된 Instrument ID({@code src_...}) 기반 정기·재결제(MIT/CIT) 수단을 생성합니다.
     *
     * @param instrumentId 저장된 결제 수단 식별자({@code src_...})
     * @return {@code type = "id"}인 {@link CheckoutComPaymentSource}
     */
    public static CheckoutComPaymentSource ofInstrumentId(String instrumentId) {
        return ofInstrumentId(instrumentId, null);
    }

    /**
     * 저장된 Instrument ID({@code src_...})와 선택적 CVV 코드로 CIT 결제 수단을 생성합니다.
     *
     * @param instrumentId 저장된 결제 수단 식별자({@code src_...})
     * @param cvv 카드 보안 코드(선택)
     * @return {@code type = "id"}인 {@link CheckoutComPaymentSource}
     */
    public static CheckoutComPaymentSource ofInstrumentId(String instrumentId, String cvv) {
        return new CheckoutComPaymentSource(
                "id", null, instrumentId, null, null, null, null, cvv,
                null, null, null, null, null, null, null
        );
    }

    /**
     * 네트워크 토큰({@code type = "network_token"}) 결제 수단을 생성합니다.
     *
     * @param dpan 네트워크 토큰 번호(DPAN)
     * @param tokenType 네트워크 토큰 유형(예: {@code vts}, {@code mdes})
     * @param expiryMonth 만료 월
     * @param expiryYear 만료 연도(4자리)
     * @param cryptogram 토큰 크립토그램
     * @param eci 전자상거래 지시자(ECI)
     * @return {@code type = "network_token"}인 {@link CheckoutComPaymentSource}
     */
    public static CheckoutComPaymentSource ofNetworkToken(
            String dpan,
            String tokenType,
            Integer expiryMonth,
            Integer expiryYear,
            String cryptogram,
            String eci
    ) {
        return new CheckoutComPaymentSource(
                "network_token", dpan, null, null, expiryMonth, expiryYear, null, null,
                tokenType, cryptogram, eci, null, null, null, null
        );
    }

    /**
     * SAQ-D 환경의 직접 카드 정보({@code type = "card"}) 결제 수단을 생성합니다.
     *
     * @param number 카드 PAN 번호
     * @param expiryMonth 만료 월
     * @param expiryYear 만료 연도(4자리)
     * @param cvv 카드 보안 코드(선택)
     * @param name 카드 소유자명(선택)
     * @return {@code type = "card"}인 {@link CheckoutComPaymentSource}
     */
    public static CheckoutComPaymentSource ofCard(
            String number,
            Integer expiryMonth,
            Integer expiryYear,
            String cvv,
            String name
    ) {
        return new CheckoutComPaymentSource(
                "card", null, null, number, expiryMonth, expiryYear, name, cvv,
                null, null, null, null, null, null, null
        );
    }

    /**
     * 로그나 예외 문자열에서 카드 번호, 토큰, CVV 및 크립토그램이 평문 노출되지 않도록 마스킹합니다.
     *
     * @return 민감 자격 증명이 {@code [MASKED]}로 치환된 문자열 표현
     */
    @Override
    public String toString() {
        return "CheckoutComPaymentSource[type=" + type
                + ", token=" + maskIfPresent(token)
                + ", id=" + id
                + ", number=" + maskIfPresent(number)
                + ", expiryMonth=" + expiryMonth
                + ", expiryYear=" + expiryYear
                + ", name=" + name
                + ", cvv=" + maskIfPresent(cvv)
                + ", tokenType=" + tokenType
                + ", cryptogram=" + maskIfPresent(cryptogram)
                + ", eci=" + eci
                + ", stored=" + stored
                + ", storeForFutureUse=" + storeForFutureUse + "]";
    }

    /**
     * 값이 존재하면 {@code [MASKED]}를, {@code null}이면 {@code "null"}을 반환합니다.
     *
     * @param secret 검사할 민감 문자열
     * @return 마스킹 문자열
     */
    private static String maskIfPresent(String secret) {
        return (secret != null) ? "[MASKED]" : "null";
    }
}
