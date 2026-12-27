package com.nebp.pginterface.v2.provider.worldpayaccess.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessActionLinkInfo;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessAmountsInfo;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessAuthenticationInfo;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessChallengeInfo;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessDeviceDataCollectionInfo;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessExemptionOption;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessFraudResultInfo;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessIssuerInfo;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessLinkInfo;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessMerchantInfo;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessPaymentInstrumentInfo;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessRiskFactorInfo;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessThreeDsResultInfo;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessTokenInfo;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 월드페이 엑세스(Worldpay Access) 결제 생성({@code POST /api/payments}), Integrated 3DS 액션
 * ({@code supply3dsDeviceData}, {@code complete3dsChallenge}) 및 증액 승인 응답을 표현하는
 * 최상위 결제 응답 레코드입니다.
 *
 * <p>{@code outcome} 값({@code "authorized"}, {@code "sentForSettlement"},
 * {@code "3dsDeviceDataRequired"}, {@code "3dsChallenged"}, {@code "refused"} 등)에 따라
 * 3DS 수집·챌린지 정보, 승인 코드, 발급 토큰 및 후속 HATEOAS {@code _links}·{@code _actions}가 포함됩니다.
 *
 * @param outcome 결제 처리 결과 상태(예: {@code "authorized"}, {@code "3dsDeviceDataRequired"}, {@code "3dsChallenged"}, {@code "refused"})
 * @param paymentId 월드페이가 발급한 결제 고유 식별자
 * @param commandId 단일 API 상호작용(커맨드) 고유 식별자
 * @param transactionReference 가맹점이 전송한 거래 고유 참조 번호
 * @param refusalCode 승인 거절 시 카드사·매입사 거절 코드
 * @param refusalDescription 승인 거절 사유 설명
 * @param gatewayRefusalCode 월드페이 게이트웨이 표준 거절 코드
 * @param schemeReference 카드 네트워크 스킴 참조 번호(후속 MIT 연결 시 사용)
 * @param schemeSupplementaryReference Mastercard TLID 보조 스킴 참조 번호
 * @param merchant 가맹점 엔티티 정보
 * @param issuer 카드 발급사 승인 번호 정보
 * @param paymentInstrument 마스킹된 결제수단 메타데이터
 * @param updatedPaymentInstrument Account Updater에 의해 갱신된 결제수단 정보
 * @param riskFactors CVC·AVS 검증 위험 요인 목록
 * @param fraud FraudSight 위험도 평가 결과
 * @param authentication 3DS 챌린지 단계의 프로토콜 버전 정보
 * @param threeDS 최종 3DS 인증 수행 결과 요약
 * @param exemption 적용된 SCA 면제 결과 정보
 * @param deviceDataCollection {@code 3dsDeviceDataRequired} 시 브라우저 DDC 실행 정보
 * @param challenge {@code 3dsChallenged} 시 카드사 챌린지 표시 정보
 * @param token {@code tokenCreation} 요청 시 발급된 월드페이 토큰 정보
 * @param amounts 부분 승인 또는 증액 승인 누적 금액 정보
 * @param links 결제 조회용 HATEOAS 리소스 링크 맵({@code _links})
 * @param actions 후속 실행 가능한 HATEOAS 액션 링크 맵({@code _actions})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WorldpayAccessPaymentResponse(
        String outcome,
        String paymentId,
        String commandId,
        String transactionReference,
        String refusalCode,
        String refusalDescription,
        String gatewayRefusalCode,
        String schemeReference,
        String schemeSupplementaryReference,
        WorldpayAccessMerchantInfo merchant,
        WorldpayAccessIssuerInfo issuer,
        WorldpayAccessPaymentInstrumentInfo paymentInstrument,
        WorldpayAccessPaymentInstrumentInfo updatedPaymentInstrument,
        List<WorldpayAccessRiskFactorInfo> riskFactors,
        WorldpayAccessFraudResultInfo fraud,
        WorldpayAccessAuthenticationInfo authentication,
        WorldpayAccessThreeDsResultInfo threeDS,
        WorldpayAccessExemptionOption exemption,
        WorldpayAccessDeviceDataCollectionInfo deviceDataCollection,
        WorldpayAccessChallengeInfo challenge,
        WorldpayAccessTokenInfo token,
        WorldpayAccessAmountsInfo amounts,
        @JsonProperty("_links") Map<String, WorldpayAccessLinkInfo> links,
        @JsonProperty("_actions") Map<String, WorldpayAccessActionLinkInfo> actions
) {

    /**
     * 컬렉션 및 HATEOAS 링크 맵이 {@code null}이 아닌 경우 방어적 불변 사본으로 복사합니다.
     */
    public WorldpayAccessPaymentResponse {
        riskFactors = (riskFactors != null) ? List.copyOf(riskFactors) : null;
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
     * {@code _actions} 맵에서 지정한 액션명(예: {@code "settlePayment"}, {@code "cancelPayment"})의
     * HATEOAS 호출 URL({@code href})을 조회합니다.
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
     * Integrated 3DS DDC 제출용 {@code _actions.supply3dsDeviceData.href} URL을 반환합니다.
     *
     * @return {@code supply3dsDeviceData} 액션 {@code href}(없으면 {@code null})
     */
    public String supply3dsDeviceDataHref() {
        return actionHref("supply3dsDeviceData");
    }

    /**
     * Integrated 3DS 챌린지 완료 검증용 {@code _actions.complete3dsChallenge.href} URL을 반환합니다.
     *
     * @return {@code complete3dsChallenge} 액션 {@code href}(없으면 {@code null})
     */
    public String complete3dsChallengeHref() {
        return actionHref("complete3dsChallenge");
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
