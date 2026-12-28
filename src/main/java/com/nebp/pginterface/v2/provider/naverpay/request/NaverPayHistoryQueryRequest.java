package com.nebp.pginterface.v2.provider.naverpay.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 네이버페이 결제 내역 조회({@code POST .../payments/v2.3/list/history} 및
 * {@code POST .../payments/v2.3/list/history/{paymentId}}, JSON) 요청 본문 레코드입니다.
 *
 * @param startTime 조회 시작 일시({@code yyyyMMddHHmmss}, 기간 조회 시 필수 · 최대 31일)
 * @param endTime 조회 종료 일시({@code yyyyMMddHHmmss}, 기간 조회 시 필수 · 최대 31일)
 * @param approvalType 승인 구분 필터({@code ALL}, {@code APPROVAL}, {@code CANCEL}, 선택)
 * @param pageNumber 조회 페이지 번호(선택, 기본 {@code 1})
 * @param rowsPerPage 페이지당 조회 건수(선택, {@code 1..100})
 * @param collectChainGroup 그룹 마스터 가맹점 하위 전체 조회 옵션({@code 1}, 선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record NaverPayHistoryQueryRequest(
        String startTime,
        String endTime,
        String approvalType,
        Integer pageNumber,
        Integer rowsPerPage,
        Integer collectChainGroup
) {

    /**
     * 특정 결제번호 단건 조회 시 사용하는 기본 페이징 조건({@code 1}페이지, {@code 50}건) 요청을 반환합니다.
     *
     * @return 기본 단건 이력 조회 {@link NaverPayHistoryQueryRequest}
     */
    public static NaverPayHistoryQueryRequest defaultForPaymentId() {
        return new NaverPayHistoryQueryRequest(null, null, null, 1, 50, null);
    }

    /**
     * 기간 기반 결제 내역 조회 요청을 생성합니다.
     *
     * @param startTime 검색 시작 일시({@code yyyyMMddHHmmss})
     * @param endTime 검색 종료 일시({@code yyyyMMddHHmmss})
     * @return 기간 조회 {@link NaverPayHistoryQueryRequest}
     */
    public static NaverPayHistoryQueryRequest ofPeriod(String startTime, String endTime) {
        return new NaverPayHistoryQueryRequest(startTime, endTime, null, 1, 20, null);
    }
}
