package com.nebp.pginterface.v2.provider.worldpayaccess.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessActionLinkInfo;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessLinkInfo;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 월드페이 엑세스(Worldpay Access) 사후관리 액션(매입, 부분매입, 취소, 부분취소, 환불, 부분환불, 역거래)
 * 요청 수락({@code HTTP 202 Accepted}) 응답을 표현하는 레코드입니다.
 *
 * @param outcome 접수 결과 상태(예: {@code "sentForSettlement"}, {@code "sentForCancellation"}, {@code "sentForRefund"}, {@code "sentForPartialRefund"}, {@code "sentForReversal"})
 * @param paymentId 결제 고유 식별자
 * @param commandId 커맨드 상호작용 식별자
 * @param links 결제 상태 조회용 HATEOAS 링크 맵({@code _links})
 * @param actions 후속 실행 가능한 HATEOAS 액션 링크 맵({@code _actions})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WorldpayAccessManagementResponse(
        String outcome,
        String paymentId,
        String commandId,
        @JsonProperty("_links") Map<String, WorldpayAccessLinkInfo> links,
        @JsonProperty("_actions") Map<String, WorldpayAccessActionLinkInfo> actions
) {

    /**
     * HATEOAS 링크 맵이 {@code null}이 아닌 경우 방어적 불변 사본으로 복사합니다.
     */
    public WorldpayAccessManagementResponse {
        links = copyMap(links);
        actions = copyMap(actions);
    }

    /**
     * {@code _links.self.href} 결제 단건 조회용 HATEOAS URL을 반환합니다.
     *
     * @return {@code self} 링크 {@code href}(없으면 {@code null})
     */
    public String selfHref() {
        if (links == null) {
            return null;
        }
        WorldpayAccessLinkInfo self = links.get("self");
        return (self != null) ? self.href() : null;
    }

    /**
     * {@code _actions} 맵에서 지정한 액션명의 HATEOAS 호출 URL({@code href})을 조회합니다.
     *
     * @param actionName 조회할 액션 이름
     * @return 해당 액션의 {@code href}(없으면 {@code null})
     */
    public String actionHref(String actionName) {
        if (actions == null || actionName == null) {
            return null;
        }
        WorldpayAccessActionLinkInfo action = actions.get(actionName);
        return (action != null) ? action.href() : null;
    }

    /**
     * 입력 맵의 순서를 보존하는 읽기 전용 사본을 생성합니다.
     *
     * @param source 복사할 원본 맵
     * @param <K> 맵 키 타입
     * @param <V> 맵 값 타입
     * @return 불변 맵 사본({@code source}가 {@code null}이면 {@code null})
     */
    private static <K, V> Map<K, V> copyMap(Map<K, V> source) {
        if (source == null) {
            return null;
        }
        return Collections.unmodifiableMap(new LinkedHashMap<>(source));
    }
}
