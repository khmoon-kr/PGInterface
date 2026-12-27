package com.nebp.pginterface.v2.provider.worldpayaccess.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 카드 명세서에 표기될 동적 가맹점 표기명(Statement Descriptor / Narrative) 정보를 담는
 * 월드페이 엑세스 모델 레코드입니다.
 *
 * @param line1 명세서 1행 표기 텍스트(상호명 등 필수 항목)
 * @param line2 명세서 2행 보조 표기 텍스트(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayAccessNarrativeInfo(
        String line1,
        String line2
) {

    /**
     * 명세서 1행 텍스트만으로 {@link WorldpayAccessNarrativeInfo}를 생성합니다.
     *
     * @param line1 명세서 1행 표기 텍스트
     * @return 생성된 {@link WorldpayAccessNarrativeInfo}
     */
    public static WorldpayAccessNarrativeInfo of(String line1) {
        return new WorldpayAccessNarrativeInfo(line1, null);
    }
}
