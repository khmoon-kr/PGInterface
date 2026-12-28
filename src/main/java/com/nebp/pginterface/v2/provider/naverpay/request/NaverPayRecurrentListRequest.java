package com.nebp.pginterface.v2.provider.naverpay.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 네이버페이 자동결제 등록 내역 조회({@code POST .../payments/recurrent/v1/list}, JSON) 요청 레코드입니다.
 *
 * @param recurrentId 단건 조회할 자동결제 등록번호(선택, 지정 시 기간·상태·페이징 파라미터 무시, {@code toString()} 마스킹)
 * @param searchDateType 기간 조회 기준 일자 구분({@code CREATED_DATE} 또는 {@code EXPIRED_DATE}, 선택)
 * @param startTime 조회 시작 일시({@code yyyyMMddHHmmss}, 최대 31일, 선택)
 * @param endTime 조회 종료 일시({@code yyyyMMddHHmmss}, 최대 31일, 선택)
 * @param state 등록 상태 필터({@code VALID}, {@code EXPIRED}, {@code ALL}, 선택)
 * @param pageNumber 조회 페이지 번호(선택, 기본 {@code 1})
 * @param rowsPerPage 페이지당 조회 건수(선택, {@code 1..100}, 기본 {@code 20})
 * @param collectChainGroup 그룹 마스터 가맹점 하위 전체 조회 옵션({@code 1}, 선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record NaverPayRecurrentListRequest(
        String recurrentId,
        String searchDateType,
        String startTime,
        String endTime,
        String state,
        Integer pageNumber,
        Integer rowsPerPage,
        Integer collectChainGroup
) {

    /**
     * 특정 자동결제 등록번호 단건 상태 조회 요청을 생성합니다.
     *
     * @param recurrentId 조회할 자동결제 등록번호
     * @return {@link NaverPayRecurrentListRequest} 인스턴스
     */
    public static NaverPayRecurrentListRequest ofRecurrentId(String recurrentId) {
        return new NaverPayRecurrentListRequest(recurrentId, null, null, null, null, null, null, null);
    }

    /**
     * 자동결제 등록번호({@code recurrentId})를 {@code [MASKED]}로 치환해 반환합니다.
     *
     * @return 민감 필드가 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "NaverPayRecurrentListRequest[recurrentId="
                + (recurrentId != null ? "[MASKED]" : "null")
                + ", searchDateType=" + searchDateType
                + ", startTime=" + startTime
                + ", endTime=" + endTime
                + ", state=" + state
                + ", pageNumber=" + pageNumber
                + ", rowsPerPage=" + rowsPerPage + "]";
    }
}
