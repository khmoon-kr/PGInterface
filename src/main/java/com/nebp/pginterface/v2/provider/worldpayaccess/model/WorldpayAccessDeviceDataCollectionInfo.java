package com.nebp.pginterface.v2.provider.worldpayaccess.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 월드페이 엑세스 {@code outcome == "3dsDeviceDataRequired"} 응답 시 고객 브라우저의
 * Cardinal DDC(Device Data Collection) 실행을 위해 반환되는 {@code deviceDataCollection} 모델 레코드입니다.
 *
 * <p>서명된 {@code jwt} 토큰을 포함하므로 {@link #toString()}에서 평문 출력을 차단합니다.
 *
 * @param jwt DDC iframe 폼 전송에 사용할 서명된 JWT 토큰
 * @param url DDC 수집 엔드포인트 URL
 * @param bin DDC 대상 카드 BIN 번호
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WorldpayAccessDeviceDataCollectionInfo(
        String jwt,
        String url,
        String bin
) {

    /**
     * DDC {@code jwt} 토큰이 로그에 평문으로 노출되지 않도록 마스킹한 문자열을 반환합니다.
     *
     * @return {@code jwt}가 {@code [MASKED]}로 치환된 문자열 표현
     */
    @Override
    public String toString() {
        String maskedJwt = (jwt != null) ? "[MASKED]" : "null";
        return "WorldpayAccessDeviceDataCollectionInfo[jwt=" + maskedJwt
                + ", url=" + url
                + ", bin=" + bin + "]";
    }
}
