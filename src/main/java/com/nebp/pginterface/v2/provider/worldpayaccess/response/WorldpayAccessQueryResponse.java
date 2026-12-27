package com.nebp.pginterface.v2.provider.worldpayaccess.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessActionLinkInfo;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessAmountsInfo;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessIssuerInfo;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessLinkInfo;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessPaymentInstrumentInfo;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 월드페이 엑세스(Worldpay Access) 결제 상태 단건 조회({@code GET /api/payments/{linkData}})
 * 응답을 표현하는 레코드입니다.
 *
 * @param lastEvent 최근 결제 이벤트 상태(예: {@code "Authorized"}, {@code "Sent for Settlement"}, {@code "Sent for Cancellation"}, {@code "Sent for Refund"}, {@code "Refused"})
 * @param outcome 결제 처리 상태 식별자(최신 응답 호환용)
 * @param paymentId 결제 고유 식별자
 * @param amounts 누적 승인 금액 정보
 * @param paymentInstrument 마스킹된 카드 결제수단 정보
 * @param issuer 카드 발급사 승인 번호 정보
 * @param schemeReference 카드 네트워크 스킴 참조 번호
 * @param links 결제 리소스 링크 맵({@code _links})
 * @param actions 현재 결제 상태에서 실행 가능한 HATEOAS 액션 링크 맵({@code _actions})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WorldpayAccessQueryResponse(
        String lastEvent,
        String outcome,
        String paymentId,
        WorldpayAccessAmountsInfo amounts,
        WorldpayAccessPaymentInstrumentInfo paymentInstrument,
        WorldpayAccessIssuerInfo issuer,
        String schemeReference,
        @JsonProperty("_links") Map<String, WorldpayAccessLinkInfo> links,
        @JsonProperty("_actions") Map<String, WorldpayAccessActionLinkInfo> actions
) {

    /**
     * HATEOAS 링크 맵이 {@code null}이 아닌 경우 방어적 불변 사본으로 복사합니다.
     */
    public WorldpayAccessQueryResponse {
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
