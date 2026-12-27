package com.nebp.pginterface.v2.provider.worldpaywpg.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 월드페이 WPG 결제 승인 응답에서 추가 본인 인증이 요구될 때 반환되는 3DS2 Challenge
 * ({@code <challengeRequired><threeDSChallengeDetails>}) 또는 3DS1 폴백
 * ({@code <requestInfo><request3DSecure>}) 정보를 담는 모델 레코드입니다.
 *
 * <p>민감 챌린지 페이로드({@code payload}, {@code paRequest})는 {@link #toString()}에서
 * {@code [MASKED]}로 출력됩니다.
 *
 * @param threeDsVersion 적용된 3DS 버전(예: {@code "2.1.0"}, {@code "2.2.0"}, 3DS1 폴백 시 {@code "1.0.2"} 또는 {@code null})
 * @param transactionId3Ds 3DS2 MPI 트랜잭션 식별자(Challenge JWT {@code Payload.TransactionId})
 * @param acsUrl 3DS2 발급사 ACS 챌린지 URL(Challenge JWT {@code Payload.ACSUrl})
 * @param payload 3DS2 인코딩 챌린지 페이로드(Challenge JWT {@code Payload.Payload})
 * @param paRequest 3DS1 폴백 시 전달되는 PaReq 문자열(선택)
 * @param issuerUrl 3DS1 폴백 시 리다이렉트할 발급사 ACS URL(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WorldpayWpgChallengeDetailsInfo(
        String threeDsVersion,
        String transactionId3Ds,
        String acsUrl,
        String payload,
        String paRequest,
        String issuerUrl
) {

    /**
     * 3DS 챌린지 {@code payload} 및 {@code paRequest}가 평문 노출되지 않도록 마스킹합니다.
     *
     * @return 민감 필드가 {@code [MASKED]}로 치환된 문자열 표현
     */
    @Override
    public String toString() {
        String maskedPayload = (payload != null) ? "[MASKED]" : "null";
        String maskedPaReq = (paRequest != null) ? "[MASKED]" : "null";
        return "WorldpayWpgChallengeDetailsInfo[threeDsVersion=" + threeDsVersion
                + ", transactionId3Ds=" + transactionId3Ds
                + ", acsUrl=" + acsUrl
                + ", payload=" + maskedPayload
                + ", paRequest=" + maskedPaReq
                + ", issuerUrl=" + issuerUrl + "]";
    }
}
