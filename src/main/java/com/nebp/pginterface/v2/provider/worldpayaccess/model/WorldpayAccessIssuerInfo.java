package com.nebp.pginterface.v2.provider.worldpayaccess.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 월드페이 엑세스 승인 응답의 카드 발급사(Issuer) 승인 번호 정보를 담는 모델 레코드입니다.
 *
 * @param authorizationCode 카드 발급사가 부여한 승인 코드(예: {@code "675725"})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WorldpayAccessIssuerInfo(
        String authorizationCode
) {
}
