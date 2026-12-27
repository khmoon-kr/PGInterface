package com.nebp.pginterface.v2.provider.worldpayaccess.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 월드페이 엑세스 Integrated 3DS 요청의 {@code threeDS.challenge} 하위 설정 모델 레코드입니다.
 *
 * @param returnUrl 카드사 3DS Challenge 완료 후 리다이렉트·복귀할 가맹점 URL
 * @param windowSize 챌린지 iframe 창 크기 규격(선택, 예: {@code "fullPage"}, {@code "390x400"})
 * @param preference 가맹점 챌린지 선호도(선택, 예: {@code "noPreference"}, {@code "challengeMandated"})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayAccessThreeDsChallengeOption(
        String returnUrl,
        String windowSize,
        String preference
) {

    /**
     * 복귀 URL만으로 기본 {@link WorldpayAccessThreeDsChallengeOption}을 생성합니다.
     *
     * @param returnUrl 챌린지 완료 후 복귀할 URL
     * @return 생성된 {@link WorldpayAccessThreeDsChallengeOption}
     */
    public static WorldpayAccessThreeDsChallengeOption ofReturnUrl(String returnUrl) {
        return new WorldpayAccessThreeDsChallengeOption(returnUrl, null, null);
    }
}
