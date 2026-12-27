package com.nebp.pginterface.v2.provider.worldpaywpg.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 외부 MPI에서 이미 수행된 3DS 인증 결과를 WPG에 전달하는 {@code <info3DSecure>} 모델 레코드입니다.
 *
 * <p>민감 암호 검증값({@code cavv})은 {@link #toString()}에서 {@code [MASKED]}로 출력됩니다.
 *
 * @param threeDsVersion 수행된 EMV 3DS 버전(예: {@code "2.1.0"}, {@code "2.2.0"})
 * @param dsTransactionId 카드 네트워크 디렉터리 서버(DS) 트랜잭션 식별자
 * @param cavv 카드 소유자 인증 검증값(CAVV / AAV)
 * @param eci 전자상거래 지시자(ECI, 예: {@code "05"}, {@code "02"})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayWpgExternalThreeDsInfo(
        String threeDsVersion,
        String dsTransactionId,
        String cavv,
        String eci
) {

    /**
     * 외부 3DS {@code cavv}가 로그에 평문 노출되지 않도록 마스킹한 문자열을 반환합니다.
     *
     * @return {@code cavv}가 {@code [MASKED]}로 치환된 문자열 표현
     */
    @Override
    public String toString() {
        String maskedCavv = (cavv != null) ? "[MASKED]" : "null";
        return "WorldpayWpgExternalThreeDsInfo[threeDsVersion=" + threeDsVersion
                + ", dsTransactionId=" + dsTransactionId
                + ", cavv=" + maskedCavv
                + ", eci=" + eci + "]";
    }
}
