package com.nebp.pginterface.v2.provider.worldpayaccess.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 결제 승인과 동시에 재사용 가능한 월드페이 토큰 발급을 요청하는 {@code instruction.tokenCreation}
 * 모델 레코드입니다.
 *
 * @param type 생성할 토큰 유형(표준값: {@code "worldpay"})
 * @param namespace 토큰 격리용 선택적 네임스페이스
 * @param description 토큰 용도 설명(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayAccessTokenCreationInfo(
        String type,
        String namespace,
        String description
) {

    /**
     * 표준 월드페이 토큰 발급 요청({@code type = "worldpay"})을 생성합니다.
     *
     * @return 기본 {@link WorldpayAccessTokenCreationInfo}
     */
    public static WorldpayAccessTokenCreationInfo worldpay() {
        return new WorldpayAccessTokenCreationInfo("worldpay", null, null);
    }
}
