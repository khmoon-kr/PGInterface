package com.nebp.pginterface.v2.provider.worldpayaccess.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 월드페이 엑세스 {@code 3dsChallenged} 중간 응답에 포함되는 3DS 프로토콜 버전 정보
 * ({@code authentication}) 모델 레코드입니다.
 *
 * @param version 적용된 EMV 3DS 프로토콜 버전(예: {@code "2.1.0"}, {@code "2.2.0"})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WorldpayAccessAuthenticationInfo(
        String version
) {
}
