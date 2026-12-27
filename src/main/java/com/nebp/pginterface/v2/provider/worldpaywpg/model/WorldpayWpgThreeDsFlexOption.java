package com.nebp.pginterface.v2.provider.worldpaywpg.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 월드페이 WPG 3DS Flex(Cardinal 3DS2) 최초 결제 요청에 첨부하는
 * {@code <additional3DSData>} 요소 모델 레코드입니다.
 *
 * @param dfReferenceId 브라우저 DDC 완료 {@code postMessage}로 수신한 {@code SessionId}(DDC 실패 시 빈 문자열 가능)
 * @param challengeWindowSize 챌린지 iframe 크기 규격(선택, 예: {@code "390x400"}, {@code "fullPage"})
 * @param challengePreference 챌린지 선호도(선택, 예: {@code "noPreference"}, {@code "challengeMandated"})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayWpgThreeDsFlexOption(
        String dfReferenceId,
        String challengeWindowSize,
        String challengePreference
) {

    /**
     * DDC {@code dfReferenceId}만으로 기본 3DS Flex 옵션을 생성합니다.
     *
     * @param dfReferenceId DDC 수집 세션 참조 식별자
     * @return 생성된 {@link WorldpayWpgThreeDsFlexOption}
     */
    public static WorldpayWpgThreeDsFlexOption of(String dfReferenceId) {
        return new WorldpayWpgThreeDsFlexOption(dfReferenceId, null, null);
    }
}
