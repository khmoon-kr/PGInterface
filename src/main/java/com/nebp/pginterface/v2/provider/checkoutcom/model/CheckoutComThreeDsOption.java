package com.nebp.pginterface.v2.provider.checkoutcom.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 체크아웃닷컴(Checkout.com) 결제·세션 요청의 3D Secure 인증 설정({@code 3ds})을 표현하는
 * 불변 레코드입니다.
 *
 * <p>외부 3DS 인증값을 전달할 때 {@code cryptogram} 평문이 노출되지 않도록 {@link #toString()}에서
 * 마스킹합니다.
 *
 * @param enabled 3DS 인증 활성화 여부
 * @param attemptN3d 비등록 카드 비인증(Non-3DS) 폴백 허용 여부(선택)
 * @param eci 외부 3DS 인증 ECI 값(선택)
 * @param cryptogram 외부 3DS 인증 CAVV/AAV 암호화 값(선택, {@link #toString()}에서 마스킹)
 * @param xid 외부 3DS 거래 식별자(선택)
 * @param version 3DS 프로토콜 버전(예: {@code 2.2.0}, 선택)
 * @param challengeIndicator 챌린지 선호도 지시자(예: {@code no_preference}, {@code challenge_requested_mandate}, 선택)
 * @param exemption SCA 면제 사유(예: {@code low_value}, {@code trusted_listing}, 선택)
 * @param allowUpgrade 3DS 버전 자동 업그레이드 허용 여부(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CheckoutComThreeDsOption(
        Boolean enabled,
        @JsonProperty("attempt_n3d") Boolean attemptN3d,
        String eci,
        String cryptogram,
        String xid,
        String version,
        @JsonProperty("challenge_indicator") String challengeIndicator,
        String exemption,
        @JsonProperty("allow_upgrade") Boolean allowUpgrade
) {

    /**
     * 기본 3DS 활성화 여부만 지정한 {@link CheckoutComThreeDsOption}을 생성합니다.
     *
     * @param enabled 3DS 활성화 여부
     * @return {@link CheckoutComThreeDsOption} 인스턴스
     */
    public static CheckoutComThreeDsOption ofEnabled(boolean enabled) {
        return new CheckoutComThreeDsOption(enabled, null, null, null, null, null, null, null, null);
    }

    /**
     * 로그나 디버그 출력 시 {@code cryptogram} 평문이 노출되지 않도록 마스킹된 문자열을 반환합니다.
     *
     * @return 민감 필드가 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "CheckoutComThreeDsOption[enabled=" + enabled
                + ", attemptN3d=" + attemptN3d
                + ", eci=" + eci
                + ", cryptogram=" + (cryptogram != null ? "[MASKED]" : "null")
                + ", xid=" + xid
                + ", version=" + version
                + ", challengeIndicator=" + challengeIndicator
                + ", exemption=" + exemption
                + ", allowUpgrade=" + allowUpgrade + "]";
    }
}
