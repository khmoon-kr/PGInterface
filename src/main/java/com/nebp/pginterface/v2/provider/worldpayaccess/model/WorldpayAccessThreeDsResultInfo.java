package com.nebp.pginterface.v2.provider.worldpayaccess.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 월드페이 엑세스 최종 승인 응답에 포함되는 3DS 인증 수행 요약 결과({@code threeDS}) 모델 레코드입니다.
 *
 * @param type 수행된 3DS 유형(예: {@code "integrated"})
 * @param outcome 3DS 인증 최종 상태(예: {@code "authenticated"}, {@code "authenticationOutage"})
 * @param issuerResponse 카드 발급사 인증 응답 방식(예: {@code "frictionless"}, {@code "challenged"})
 * @param version EMV 3DS 버전(예: {@code "2.2.0"})
 * @param eci 전자상거래 지시자(ECI, 예: {@code "05"}, {@code "02"})
 * @param acsTransactionId 카드사 ACS 트랜잭션 고유 식별자
 * @param dsTransactionId 카드 네트워크 디렉터리 서버(DS) 트랜잭션 고유 식별자
 * @param challengePreference 적용된 챌린지 선호도 값
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WorldpayAccessThreeDsResultInfo(
        String type,
        String outcome,
        String issuerResponse,
        String version,
        String eci,
        String acsTransactionId,
        String dsTransactionId,
        String challengePreference
) {
}
