package com.nebp.pginterface.v2.provider.omise.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nebp.pginterface.v2.provider.omise.model.OmiseCardListInfo;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 오미세(Omise) 빌링 고객 생성({@code POST /customers}), 조회({@code GET /customers/{id}}),
 * 수정({@code PATCH /customers/{id}}), 삭제({@code DELETE /customers/{id}}) API의
 * 응답 본문({@code "object": "customer"})을 표현하는 불변 레코드입니다.
 *
 * @param object 리소스 객체 타입({@code "customer"})
 * @param id 고객 고유 식별자(예: {@code cust_...})
 * @param livemode 운영 환경 리소스 여부
 * @param location 고객 리소스 조회 API 경로
 * @param deleted 고객 삭제 완료 여부({@code DELETE} 호출 시 {@code true})
 * @param email 고객 이메일 주소
 * @param description 고객 설명
 * @param defaultCard 기본 과금 카드로 지정된 저장 카드 식별자(예: {@code card_...}, 카드 없으면 {@code null})
 * @param cards 고객에게 연결된 저장 카드 페이지네이션 목록
 * @param metadata 사용자 정의 메타데이터 맵
 * @param createdAt 고객 생성 일시(ISO-8601 UTC 문자열)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OmiseCustomerResponse(
        String object,
        String id,
        Boolean livemode,
        String location,
        Boolean deleted,
        String email,
        String description,
        @JsonProperty("default_card") String defaultCard,
        OmiseCardListInfo cards,
        Map<String, Object> metadata,
        @JsonProperty("created_at") String createdAt
) {

    /**
     * 메타데이터 맵이 {@code null}이 아닐 때 읽기 전용 사본으로 방어적 복사를 수행합니다.
     */
    public OmiseCustomerResponse {
        metadata = (metadata != null) ? Collections.unmodifiableMap(new LinkedHashMap<>(metadata)) : null;
    }
}
