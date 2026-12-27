package com.nebp.pginterface.v2.provider.worldpayaccess.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 월드페이 엑세스 부분 매입({@code partialSettle}) 요청 시 전체 분할 매입 중 현재 순번을 나타내는
 * 시퀀스 모델 레코드입니다.
 *
 * @param number 현재 부분 매입 순번(1부터 시작)
 * @param total 예상되는 총 부분 매입 횟수
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayAccessSequenceInfo(
        Integer number,
        Integer total
) {

    /**
     * 현재 순번과 전체 예정 횟수로 {@link WorldpayAccessSequenceInfo}를 생성합니다.
     *
     * @param number 현재 순번
     * @param total 전체 예정 횟수
     * @return 생성된 {@link WorldpayAccessSequenceInfo}
     */
    public static WorldpayAccessSequenceInfo of(int number, int total) {
        return new WorldpayAccessSequenceInfo(number, total);
    }
}
