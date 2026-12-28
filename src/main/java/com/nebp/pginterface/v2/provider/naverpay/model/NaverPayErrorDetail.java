package com.nebp.pginterface.v2.provider.naverpay.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 네이버페이 실패 응답 본문 내부의 {@code error} 하위 객체를 표현하는 불변 레코드입니다.
 *
 * @param type 세부 오류 분류(예: {@code insufficient_funds})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NaverPayErrorDetail(
        String type
) {
}
