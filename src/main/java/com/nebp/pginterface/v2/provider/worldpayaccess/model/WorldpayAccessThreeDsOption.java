package com.nebp.pginterface.v2.provider.worldpayaccess.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

/**
 * 월드페이 엑세스 결제 지시({@code instruction.threeDS})의 3DS 인증 오케스트레이션 설정 모델 레코드입니다.
 *
 * @param type 3DS 처리 방식({@code "integrated"} 또는 {@code "external"})
 * @param mode 3DS 적용 모드(예: {@code "always"})
 * @param challenge 카드사 챌린지 화면 복귀 및 창 크기 설정
 * @param deviceData 고객 브라우저·단말 환경 정보
 * @param exemptionOnOutage 3DS 네트워크 장애 시 면제 요청 여부(선택)
 * @param bypassOn FraudSight 결과에 따른 조건부 3DS 생략 기준 목록(선택, 예: {@code ["fraudLowRisk"]})
 * @param continueOn 3DS 실패·불가 시 승인 진행 허용 상태 목록(선택, 예: {@code ["3dsUnavailable"]})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayAccessThreeDsOption(
        String type,
        String mode,
        WorldpayAccessThreeDsChallengeOption challenge,
        WorldpayAccessThreeDsDeviceDataOption deviceData,
        Boolean exemptionOnOutage,
        List<String> bypassOn,
        List<String> continueOn
) {

    /**
     * 리스트 필드가 {@code null}이 아닌 경우 불변 리스트 사본으로 방어적 복사합니다.
     */
    public WorldpayAccessThreeDsOption {
        bypassOn = (bypassOn != null) ? List.copyOf(bypassOn) : null;
        continueOn = (continueOn != null) ? List.copyOf(continueOn) : null;
    }

    /**
     * 월드페이가 DDC 및 Challenge 흐름을 오케스트레이션하는 기본 Integrated 3DS 설정
     * ({@code type = "integrated"}, {@code mode = "always"})을 생성합니다.
     *
     * @param challenge 챌린지 복귀 설정
     * @param deviceData 브라우저·단말 환경 정보
     * @return 생성된 {@link WorldpayAccessThreeDsOption}
     */
    public static WorldpayAccessThreeDsOption integrated(
            WorldpayAccessThreeDsChallengeOption challenge,
            WorldpayAccessThreeDsDeviceDataOption deviceData
    ) {
        return new WorldpayAccessThreeDsOption("integrated", "always", challenge, deviceData, null, null, null);
    }
}
