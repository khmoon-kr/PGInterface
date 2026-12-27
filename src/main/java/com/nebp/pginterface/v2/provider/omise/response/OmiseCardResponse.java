package com.nebp.pginterface.v2.provider.omise.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 오미세(Omise) 고객 저장 카드 단건 조회({@code GET /customers/{id}/cards/{card_id}}),
 * 카드 정보 수정({@code PATCH /customers/{id}/cards/{card_id}}) 및 카드 삭제
 * ({@code DELETE /customers/{id}/cards/{card_id}}) API의 최상위 응답 본문({@code "object": "card"})을
 * 표현하는 불변 레코드입니다.
 *
 * @param object 리소스 객체 타입({@code "card"})
 * @param id 카드 고유 식별자(예: {@code card_...})
 * @param livemode 운영 환경 리소스 여부
 * @param location 카드 리소스 조회 API 경로
 * @param deleted 카드 삭제 완료 여부({@code DELETE} 호출 시 {@code true})
 * @param street1 청구지 주소 첫째 줄
 * @param street2 청구지 주소 둘째 줄
 * @param city 청구지 도시명
 * @param state 청구지 주·도
 * @param phoneNumber 카드 소유자 전화번호
 * @param postalCode 청구지 우편번호
 * @param country 카드 발급·청구 국가 2자리 ISO 코드
 * @param financing 카드 자금 유형(예: {@code credit}, {@code debit})
 * @param bank 발급 은행명
 * @param brand 카드 브랜드명(예: {@code Visa}, {@code Mastercard})
 * @param fingerprint 카드 고유 지문 해시
 * @param firstDigits 카드 BIN 앞 6자리(선택 반환)
 * @param lastDigits 카드 번호 끝 4자리
 * @param name 카드 소유자명
 * @param expirationMonth 카드 만료 월(1~12)
 * @param expirationYear 카드 만료 연도(4자리)
 * @param securityCodeCheck 보안 코드 검증 통과 여부
 * @param tokenizationMethod 토큰화 방식
 * @param createdAt 카드 등록 일시(ISO-8601 UTC 문자열)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OmiseCardResponse(
        String object,
        String id,
        Boolean livemode,
        String location,
        Boolean deleted,
        String street1,
        String street2,
        String city,
        String state,
        @JsonProperty("phone_number") String phoneNumber,
        @JsonProperty("postal_code") String postalCode,
        String country,
        String financing,
        String bank,
        String brand,
        String fingerprint,
        @JsonProperty("first_digits") String firstDigits,
        @JsonProperty("last_digits") String lastDigits,
        String name,
        @JsonProperty("expiration_month") Integer expirationMonth,
        @JsonProperty("expiration_year") Integer expirationYear,
        @JsonProperty("security_code_check") Boolean securityCodeCheck,
        @JsonProperty("tokenization_method") String tokenizationMethod,
        @JsonProperty("created_at") String createdAt
) {
}
