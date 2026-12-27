package com.nebp.pginterface.v2.provider.worldpaywpg.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 월드페이 WPG {@code <shopper><browser>...</browser></shopper>} 요소의 고객 브라우저 환경 정보를
 * 표현하는 모델 레코드입니다.
 *
 * @param acceptHeader 브라우저 HTTP {@code Accept} 헤더 값
 * @param userAgentHeader 브라우저 HTTP {@code User-Agent} 헤더 값
 * @param timeZone UTC 대비 브라우저 시간대 오프셋(분 단위 문자열, 선택)
 * @param browserLanguage 브라우저 언어 코드(예: {@code "en-GB"}, {@code "ko-KR"}, 선택)
 * @param browserJavaEnabled 브라우저 Java 활성화 여부(선택)
 * @param browserJavaScriptEnabled 브라우저 JavaScript 활성화 여부(선택)
 * @param browserColourDepth 화면 색상 깊이 비트 문자열(예: {@code "24"}, 선택)
 * @param browserScreenHeight 화면 세로 해상도 픽셀(선택)
 * @param browserScreenWidth 화면 가로 해상도 픽셀(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayWpgBrowserInfo(
        String acceptHeader,
        String userAgentHeader,
        String timeZone,
        String browserLanguage,
        Boolean browserJavaEnabled,
        Boolean browserJavaScriptEnabled,
        String browserColourDepth,
        Integer browserScreenHeight,
        Integer browserScreenWidth
) {
}
