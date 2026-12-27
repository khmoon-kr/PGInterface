package com.nebp.pginterface.v2.provider.worldpayaccess.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 월드페이 엑세스 {@code outcome == "3dsChallenged"} 응답 시 고객에게 카드사 3DS Challenge
 * 화면을 표시하기 위해 반환되는 {@code challenge} 모델 레코드입니다.
 *
 * <p>서명된 {@code jwt}와 인코딩된 {@code payload}를 포함하므로 {@link #toString()}에서
 * 평문 출력을 차단합니다.
 *
 * @param reference 챌린지 세션 참조 번호
 * @param url 카드사 Step-Up 챌린지 표시 URL
 * @param jwt Step-Up 챌린지 인증용 서명 JWT 토큰
 * @param payload 인코딩된 3DS CReq 페이로드 문자열
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WorldpayAccessChallengeInfo(
        String reference,
        String url,
        String jwt,
        String payload
) {

    /**
     * 챌린지 {@code jwt} 및 {@code payload}가 평문으로 노출되지 않도록 마스킹한 문자열을 반환합니다.
     *
     * @return 민감 필드가 {@code [MASKED]}로 치환된 문자열 표현
     */
    @Override
    public String toString() {
        String maskedJwt = (jwt != null) ? "[MASKED]" : "null";
        String maskedPayload = (payload != null) ? "[MASKED]" : "null";
        return "WorldpayAccessChallengeInfo[reference=" + reference
                + ", url=" + url
                + ", jwt=" + maskedJwt
                + ", payload=" + maskedPayload + "]";
    }
}
