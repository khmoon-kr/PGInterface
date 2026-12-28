package com.nebp.pginterface.v2.provider.naverpay.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

/**
 * 네이버페이 자동결제 등록 내역 조회({@code recurrent/v1/list}) 응답의 페이징된 {@code body} 객체를
 * 표현하는 불변 레코드입니다.
 *
 * @param list 자동결제 등록 내역 목록(불변 방어 복사본)
 * @param totalCount 조회 조건 전체 건수
 * @param responseCount 현재 페이지 응답 건수
 * @param totalPageCount 전체 페이지 수
 * @param currentPageNumber 현재 페이지 번호
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NaverPayRecurrentListBody(
        List<NaverPayRecurrentRegistrationItem> list,
        Integer totalCount,
        Integer responseCount,
        Integer totalPageCount,
        Integer currentPageNumber
) {

    /**
     * 자동결제 등록 내역 목록을 불변 리스트로 방어적 복사합니다.
     */
    public NaverPayRecurrentListBody {
        list = (list != null) ? List.copyOf(list) : List.of();
    }
}
