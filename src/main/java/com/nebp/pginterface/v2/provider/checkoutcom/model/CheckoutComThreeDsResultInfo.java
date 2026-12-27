package com.nebp.pginterface.v2.provider.checkoutcom.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 체크아웃닷컴(Checkout.com) 결제 응답의 3D Secure 인증 결과({@code 3ds})를 표현하는 불변 레코드입니다.
 *
 * <p>{@link #toString()}은 {@code cryptogram} 평문이 로그에 남지 않도록 {@code [MASKED]}로 출력합니다.
 *
 * @param downgraded 비3DS로 다운그레이드되어 처리되었는지 여부
 * @param enrolled 카드 3DS 등록 상태(예: {@code Y}, {@code N}, {@code U})
 * @param signatureValid 3DS 서명 검증 결과(예: {@code Y}, {@code N})
 * @param authenticationResponse 3DS 인증 응답 코드(예: {@code Y}, {@code A}, {@code N}, {@code U})
 * @param cryptogram 발급사 3DS 인증 암호화 값({@link #toString()}에서 마스킹)
 * @param xid 3DS 트랜잭션 식별자
 * @param version 적용된 3DS 버전
 * @param exemption 요청된 SCA 면제 유형
 * @param exemptionApplied 실제 적용된 SCA 면제 결과
 * @param challenged 카드 소지자 챌린지 수행 여부
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CheckoutComThreeDsResultInfo(
        Boolean downgraded,
        String enrolled,
        @JsonProperty("signature_valid") String signatureValid,
        @JsonProperty("authentication_response") String authenticationResponse,
        String cryptogram,
        String xid,
        String version,
        String exemption,
        @JsonProperty("exemption_applied") String exemptionApplied,
        Boolean challenged
) {

    /**
     * 로그나 디버그 출력 시 {@code cryptogram} 평문이 노출되지 않도록 마스킹된 문자열을 반환합니다.
     *
     * @return 민감 필드가 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "CheckoutComThreeDsResultInfo[downgraded=" + downgraded
                + ", enrolled=" + enrolled
                + ", signatureValid=" + signatureValid
                + ", authenticationResponse=" + authenticationResponse
                + ", cryptogram=" + (cryptogram != null ? "[MASKED]" : "null")
                + ", xid=" + xid
                + ", version=" + version
                + ", exemption=" + exemption
                + ", exemptionApplied=" + exemptionApplied
                + ", challenged=" + challenged + "]";
    }
}
