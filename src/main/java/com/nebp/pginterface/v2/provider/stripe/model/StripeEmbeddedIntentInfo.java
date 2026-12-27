package com.nebp.pginterface.v2.provider.stripe.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 스트라이프 오류 객체({@code error.payment_intent}, {@code error.setup_intent})에 중첩되어 반환되는
 * 인텐트 요약 식별 정보 레코드입니다.
 *
 * <p>오류 예외 객체나 로그를 통한 클라이언트 시크릿 유출을 원천 차단하기 위해 {@code client_secret}은
 * 역직렬화 대상에서 제외하고 비민감 식별자·상태만 보존합니다.
 *
 * @param id 실패 또는 추가 인증이 필요한 인텐트 식별자({@code pi_...} 또는 {@code seti_...})
 * @param object 리소스 타입({@code payment_intent} 또는 {@code setup_intent})
 * @param status 오류 시점의 인텐트 상태(예: {@code requires_payment_method}, {@code requires_action})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record StripeEmbeddedIntentInfo(
        String id,
        String object,
        String status
) {
}
