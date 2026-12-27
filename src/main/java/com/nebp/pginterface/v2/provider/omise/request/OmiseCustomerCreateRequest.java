package com.nebp.pginterface.v2.provider.omise.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 오미세(Omise) 빌링 고객 생성(및 최초 저장 카드 등록) API({@code POST /customers})의
 * 요청 본문을 표현하는 불변 레코드입니다.
 *
 * <p>미사용 일회용 카드 토큰({@code tokn_...})이 전달되는 {@code card} 필드는
 * {@link #toString()}에서 {@code [MASKED]}로 출력합니다.
 *
 * @param email 고객 이메일 주소(권장, 선택)
 * @param description 고객 설명(권장, 선택)
 * @param card 고객에게 저장 카드로 등록할 미사용 일회용 카드 토큰({@code tokn_...}, {@link #toString()}에서 마스킹, 선택)
 * @param metadata 가맹점 사용자 정의 메타데이터 맵(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record OmiseCustomerCreateRequest(
        String email,
        String description,
        String card,
        Map<String, Object> metadata
) {

    /**
     * 메타데이터 맵이 {@code null}이 아닐 때 읽기 전용 사본으로 방어적 복사를 수행합니다.
     */
    public OmiseCustomerCreateRequest {
        metadata = (metadata != null) ? Collections.unmodifiableMap(new LinkedHashMap<>(metadata)) : null;
    }

    /**
     * 이메일·설명과 함께 최초 저장 카드 토큰({@code tokn_...})을 등록하는 고객 생성 요청을 만듭니다.
     *
     * @param email 고객 이메일
     * @param description 고객 설명(선택)
     * @param cardToken 등록할 미사용 일회용 카드 토큰({@code tokn_...}, 선택)
     * @return {@link OmiseCustomerCreateRequest} 인스턴스
     */
    public static OmiseCustomerCreateRequest of(String email, String description, String cardToken) {
        return new OmiseCustomerCreateRequest(email, description, cardToken, null);
    }

    /**
     * 로그나 디버그 출력 시 일회용 카드 토큰({@code card})이 노출되지 않도록 마스킹합니다.
     *
     * @return 카드 토큰이 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "OmiseCustomerCreateRequest[email=" + email
                + ", description=" + description
                + ", card=" + (card != null ? "[MASKED]" : "null") + "]";
    }
}
