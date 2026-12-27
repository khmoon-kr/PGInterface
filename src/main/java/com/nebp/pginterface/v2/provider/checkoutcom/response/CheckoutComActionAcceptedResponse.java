package com.nebp.pginterface.v2.provider.checkoutcom.response;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComLinkInfo;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 체크아웃닷컴(Checkout.com) 비동기 사후관리 API인 수동 매입({@code POST /payments/{id}/captures}),
 * 승인 취소({@code POST /payments/{id}/voids}), 환불({@code POST /payments/{id}/refunds})의
 * {@code 202 Accepted} 응답 본문을 표현하는 불변 레코드입니다.
 *
 * @param actionId 접수된 사후관리 액션 식별자(예: {@code act_...})
 * @param reference 요청 시 전달한 가맹점 참조 번호(선택)
 * @param links 원거래 조회 등 관련 HAL 링크 맵(예: {@code payment})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CheckoutComActionAcceptedResponse(
        @JsonProperty("action_id") String actionId,
        String reference,
        @JsonProperty("_links") @JsonAlias("links") Map<String, CheckoutComLinkInfo> links
) {

    /**
     * 링크 맵이 {@code null}이 아닐 때 읽기 전용 사본으로 방어적 복사를 수행합니다.
     */
    public CheckoutComActionAcceptedResponse {
        links = (links != null) ? Collections.unmodifiableMap(new LinkedHashMap<>(links)) : null;
    }
}
