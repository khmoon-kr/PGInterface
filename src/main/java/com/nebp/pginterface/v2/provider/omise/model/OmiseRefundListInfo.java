package com.nebp.pginterface.v2.provider.omise.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

/**
 * 오미세(Omise) 결제({@code Charge}) 객체 내부의 환불 페이지네이션 목록({@code "object": "list"})을
 * 표현하는 불변 레코드입니다.
 *
 * @param object 리소스 객체 타입({@code "list"})
 * @param data 환불 항목 불변 목록
 * @param limit 페이지당 최대 조회 건수
 * @param offset 조회 시작 오프셋
 * @param total 전체 환불 건수
 * @param location 환불 목록 API 경로
 * @param order 정렬 순서
 * @param from 조회 시작 시각(ISO-8601 UTC)
 * @param to 조회 종료 시각(ISO-8601 UTC)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OmiseRefundListInfo(
        String object,
        List<OmiseRefundInfo> data,
        Integer limit,
        Integer offset,
        Integer total,
        String location,
        String order,
        String from,
        String to
) {

    /**
     * 환불 목록 필드가 {@code null}이 아닐 때 불변 리스트로 방어적 복사를 수행합니다.
     */
    public OmiseRefundListInfo {
        data = (data != null) ? List.copyOf(data) : List.of();
    }
}
