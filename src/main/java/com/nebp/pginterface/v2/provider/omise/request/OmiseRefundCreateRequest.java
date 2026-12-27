package com.nebp.pginterface.v2.provider.omise.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 오미세(Omise) 매입 완료 거래에 대한 전액·부분 환불 생성 API({@code POST /charges/{id}/refunds})의
 * 요청 본문을 표현하는 불변 레코드입니다.
 *
 * @param amount 환불 요청 금액(통화 최소 단위 정수, 필수)
 * @param voidOnly 정산 전 승인 취소(Void)가 가능한 경우에만 처리할지 여부({@code "void"} 필드, 선택)
 * @param reason 환불 사유 문자열(최대 255자, 선택)
 * @param refId 중복 환불 방지용 멱등 참조 ID(선택)
 * @param metadata 가맹점 사용자 정의 메타데이터 맵(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record OmiseRefundCreateRequest(
        Long amount,
        @JsonProperty("void") Boolean voidOnly,
        String reason,
        @JsonProperty("ref_id") String refId,
        Map<String, Object> metadata
) {

    /**
     * 메타데이터 맵이 {@code null}이 아닐 때 읽기 전용 사본으로 방어적 복사를 수행합니다.
     */
    public OmiseRefundCreateRequest {
        metadata = (metadata != null) ? Collections.unmodifiableMap(new LinkedHashMap<>(metadata)) : null;
    }

    /**
     * 환불 금액만 지정한 기본 환불 요청을 생성합니다.
     *
     * @param amount 환불 금액(통화 최소 단위 정수)
     * @return {@link OmiseRefundCreateRequest} 인스턴스
     */
    public static OmiseRefundCreateRequest ofAmount(Long amount) {
        return new OmiseRefundCreateRequest(amount, null, null, null, null);
    }

    /**
     * 환불 금액, 사유 및 멱등 참조 ID를 지정한 환불 요청을 생성합니다.
     *
     * @param amount 환불 금액(통화 최소 단위 정수)
     * @param reason 환불 사유(선택)
     * @param refId 환불 멱등 참조 ID(선택)
     * @return {@link OmiseRefundCreateRequest} 인스턴스
     */
    public static OmiseRefundCreateRequest of(Long amount, String reason, String refId) {
        return new OmiseRefundCreateRequest(amount, null, reason, refId, null);
    }
}
