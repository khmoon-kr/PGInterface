package com.nebp.pginterface.v2.provider.omise.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 오미세(Omise) 기존 빌링 고객 정보 수정·신규 카드 추가·기본 카드 변경 API({@code PATCH /customers/{id}})의
 * 요청 본문을 표현하는 불변 레코드입니다.
 *
 * <p>일회용 카드 토큰이 전달되는 {@code card} 필드는 {@link #toString()}에서 {@code [MASKED]}로 출력합니다.
 *
 * @param email 변경할 고객 이메일 주소(선택)
 * @param description 변경할 고객 설명(선택)
 * @param card 고객에게 새로 추가할 미사용 일회용 카드 토큰({@code tokn_...}, {@link #toString()}에서 마스킹, 선택)
 * @param defaultCard 기본 결제 수단으로 지정할 기존 저장 카드 식별자({@code card_...}, 선택)
 * @param metadata 변경할 사용자 정의 메타데이터 맵(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record OmiseCustomerUpdateRequest(
        String email,
        String description,
        String card,
        @JsonProperty("default_card") String defaultCard,
        Map<String, Object> metadata
) {

    /**
     * 메타데이터 맵이 {@code null}이 아닐 때 읽기 전용 사본으로 방어적 복사를 수행합니다.
     */
    public OmiseCustomerUpdateRequest {
        metadata = (metadata != null) ? Collections.unmodifiableMap(new LinkedHashMap<>(metadata)) : null;
    }

    /**
     * 기존 고객에게 새 일회용 카드 토큰({@code tokn_...})을 추가 저장하는 수정 요청을 생성합니다.
     *
     * @param cardToken 추가할 미사용 일회용 카드 토큰
     * @return {@link OmiseCustomerUpdateRequest} 인스턴스
     */
    public static OmiseCustomerUpdateRequest attachCard(String cardToken) {
        return new OmiseCustomerUpdateRequest(null, null, cardToken, null, null);
    }

    /**
     * 기존 고객의 기본 과금 카드({@code default_card})를 변경하는 수정 요청을 생성합니다.
     *
     * @param defaultCardId 기본 카드로 설정할 {@code card_...} 식별자
     * @return {@link OmiseCustomerUpdateRequest} 인스턴스
     */
    public static OmiseCustomerUpdateRequest changeDefaultCard(String defaultCardId) {
        return new OmiseCustomerUpdateRequest(null, null, null, defaultCardId, null);
    }

    /**
     * 로그나 디버그 출력 시 일회용 카드 토큰({@code card})이 노출되지 않도록 마스킹합니다.
     *
     * @return 카드 토큰이 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "OmiseCustomerUpdateRequest[email=" + email
                + ", description=" + description
                + ", card=" + (card != null ? "[MASKED]" : "null")
                + ", defaultCard=" + defaultCard + "]";
    }
}
