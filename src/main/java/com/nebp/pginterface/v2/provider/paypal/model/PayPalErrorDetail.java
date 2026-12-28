package com.nebp.pginterface.v2.provider.paypal.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 페이팔 오류 응답의 {@code details[]} 배열 내 개별 비즈니스·필드 오류 항목을 표현하는 불변 레코드입니다.
 *
 * @param field 오류가 발생한 JSON Pointer 경로(선택)
 * @param value 오류를 유발한 입력값(선택, 마스킹된 본문으로부터 역직렬화)
 * @param location 오류 위치({@code body}, {@code path}, {@code query} 등, 선택)
 * @param issue 세부 애플리케이션 오류 이슈 코드(예: {@code INSTRUMENT_DECLINED})
 * @param description 사람이 읽을 수 있는 이슈 상세 설명
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalErrorDetail(
        String field,
        String value,
        String location,
        String issue,
        String description
) {
}
