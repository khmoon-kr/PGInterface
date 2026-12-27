package com.nebp.pginterface.v2.provider.worldpayaccess.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 월드페이 엑세스 Integrated 3DS 요청의 {@code threeDS.deviceData} 고객 브라우저·단말 환경 정보
 * 모델 레코드입니다.
 *
 * @param acceptHeader 고객 브라우저의 HTTP {@code Accept} 헤더 값
 * @param userAgentHeader 고객 브라우저의 HTTP {@code User-Agent} 헤더 값
 * @param browserLanguage 브라우저 언어 코드(BCP-47, 예: {@code "en-GB"}, {@code "ko-KR"})
 * @param browserJavaEnabled 브라우저 Java 활성화 여부(선택)
 * @param browserColorDepth 화면 색상 깊이 비트 문자열(예: {@code "24"}, {@code "32"})
 * @param browserScreenHeight 화면 세로 픽셀 해상도
 * @param browserScreenWidth 화면 가로 픽셀 해상도
 * @param timeZone UTC 대비 브라우저 시간대 오프셋(분 단위 문자열, 예: {@code "-540"}, {@code "0"})
 * @param browserJavascriptEnabled 브라우저 JavaScript 활성화 여부(선택)
 * @param channel 단말 채널 구분(예: {@code "browser"}, {@code "native"})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayAccessThreeDsDeviceDataOption(
        String acceptHeader,
        String userAgentHeader,
        String browserLanguage,
        Boolean browserJavaEnabled,
        String browserColorDepth,
        Integer browserScreenHeight,
        Integer browserScreenWidth,
        String timeZone,
        Boolean browserJavascriptEnabled,
        String channel
) {
}
