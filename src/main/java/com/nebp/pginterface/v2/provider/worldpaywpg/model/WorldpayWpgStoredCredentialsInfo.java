package com.nebp.pginterface.v2.provider.worldpaywpg.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 월드페이 WPG 카드 저장 동의 및 후속 CIT/MIT 거래 조건을 표현하는
 * {@code <storedCredentials>} 모델 레코드입니다.
 *
 * @param usage 저장 자격 증명 사용 단계({@code "FIRST"} 최초 저장 또는 {@code "USED"} 후속 사용)
 * @param customerInitiatedReason CIT 사유(선택, 예: {@code "RECURRING"}, {@code "INSTALMENT"}, {@code "UNSCHEDULED"})
 * @param merchantInitiatedReason MIT 사유(선택, 예: {@code "RECURRING"}, {@code "INSTALMENT"}, {@code "UNSCHEDULED"})
 * @param schemeTransactionIdentifier 최초 CIT 승인 시 발급된 카드 네트워크 스킴 트랜잭션 식별자(후속 MIT 연결 시 사용)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayWpgStoredCredentialsInfo(
        String usage,
        String customerInitiatedReason,
        String merchantInitiatedReason,
        String schemeTransactionIdentifier
) {

    /**
     * 최초 카드 저장({@code usage="FIRST"}) 조건을 생성합니다.
     *
     * @return 최초 저장용 {@link WorldpayWpgStoredCredentialsInfo}
     */
    public static WorldpayWpgStoredCredentialsInfo first() {
        return new WorldpayWpgStoredCredentialsInfo("FIRST", null, null, null);
    }

    /**
     * 최초 정기 구독 등록({@code usage="FIRST"}, {@code customerInitiatedReason="RECURRING"}) 조건을 생성합니다.
     *
     * @return 최초 정기 구독용 {@link WorldpayWpgStoredCredentialsInfo}
     */
    public static WorldpayWpgStoredCredentialsInfo firstRecurring() {
        return new WorldpayWpgStoredCredentialsInfo("FIRST", "RECURRING", null, null);
    }

    /**
     * 후속 정기 구독 MIT 과금({@code usage="USED"}, {@code merchantInitiatedReason="RECURRING"}) 조건을 생성합니다.
     *
     * @param schemeTransactionIdentifier 최초 승인 응답의 스킴 트랜잭션 식별자
     * @return 후속 MIT 정기 과금용 {@link WorldpayWpgStoredCredentialsInfo}
     */
    public static WorldpayWpgStoredCredentialsInfo subsequentRecurringMit(String schemeTransactionIdentifier) {
        return new WorldpayWpgStoredCredentialsInfo("USED", null, "RECURRING", schemeTransactionIdentifier);
    }
}
