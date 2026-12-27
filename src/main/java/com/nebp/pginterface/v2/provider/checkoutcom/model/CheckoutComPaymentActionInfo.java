package com.nebp.pginterface.v2.provider.checkoutcom.model;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 체크아웃닷컴(Checkout.com) 결제 생애주기 액션 이력 단건({@code Authorization}, {@code Capture},
 * {@code Void}, {@code Refund}, {@code Card Verification} 등)을 표현하는 불변 레코드입니다.
 *
 * @param id 액션 고유 식별자(예: {@code act_...})
 * @param type 액션 유형(예: {@code Authorization}, {@code Capture}, {@code Void}, {@code Refund})
 * @param processedOn 처리 일시(ISO-8601 UTC 문자열)
 * @param amount 액션 처리 금액(통화 최소 단위 정수)
 * @param approved 액션 승인 성공 여부
 * @param authCode 발급사 승인 번호(선택)
 * @param responseCode 5자리 응답 코드(예: {@code 10000} = Approved)
 * @param responseSummary 응답 요약 문자열(예: {@code Approved})
 * @param responseType 응답 분류(예: {@code Approved}, {@code Soft Decline}, {@code Hard Decline}, 선택)
 * @param reference 가맹점 액션 참조 번호(선택)
 * @param processing 매입사 RRN·ARN 등 처리 참조 정보(선택)
 * @param metadata 액션에 첨부된 사용자 정의 메타데이터 맵(선택)
 * @param links 관련 HAL 링크 맵(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CheckoutComPaymentActionInfo(
        String id,
        String type,
        @JsonProperty("processed_on") String processedOn,
        Long amount,
        Boolean approved,
        @JsonProperty("auth_code") String authCode,
        @JsonProperty("response_code") String responseCode,
        @JsonProperty("response_summary") String responseSummary,
        @JsonProperty("response_type") String responseType,
        String reference,
        CheckoutComProcessingInfo processing,
        Map<String, Object> metadata,
        @JsonProperty("_links") @JsonAlias("links") Map<String, CheckoutComLinkInfo> links
) {

    /**
     * 맵 필드가 {@code null}이 아닐 때 수정 불가능한 사본으로 방어적 복사를 수행합니다.
     */
    public CheckoutComPaymentActionInfo {
        metadata = copyMap(metadata);
        links = copyMap(links);
    }

    /**
     * {@code null} 값을 포함할 수 있는 맵을 읽기 전용 {@link LinkedHashMap} 사본으로 복사합니다.
     *
     * @param source 원본 맵
     * @param <K> 키 타입
     * @param <V> 값 타입
     * @return 수정 불가능한 사본 맵(원본이 {@code null}이면 {@code null})
     */
    private static <K, V> Map<K, V> copyMap(Map<K, V> source) {
        return (source != null) ? Collections.unmodifiableMap(new LinkedHashMap<>(source)) : null;
    }
}
