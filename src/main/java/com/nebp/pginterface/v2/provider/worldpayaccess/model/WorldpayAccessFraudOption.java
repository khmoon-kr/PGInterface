package com.nebp.pginterface.v2.provider.worldpayaccess.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 월드페이 FraudSight 위험도 평가 활성화 옵션을 담는 {@code instruction.fraud} 모델 레코드입니다.
 *
 * @param type 사기 탐지 서비스 유형(예: {@code "fraudSight"})
 * @param silentMode 고위험 판정 시에도 차단하지 않고 점수만 기록할지 여부(선택)
 * @param tmxSessionId ThreatMetrix 디바이스 프로파일링 세션 식별자(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayAccessFraudOption(
        String type,
        Boolean silentMode,
        String tmxSessionId
) {

    /**
     * 기본 FraudSight 평가 옵션({@code type = "fraudSight"})을 생성합니다.
     *
     * @return 기본 {@link WorldpayAccessFraudOption}
     */
    public static WorldpayAccessFraudOption fraudSight() {
        return new WorldpayAccessFraudOption("fraudSight", null, null);
    }
}
