package com.nebp.pginterface.v2.provider.worldpaywpg.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgAmountInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgCardDetails;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgCreateTokenOption;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgExternalThreeDsInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgSessionInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgShopperInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgStoredCredentialsInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgThreeDsFlexOption;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgTokenInstrument;

/**
 * 월드페이 WPG Direct 결제 승인({@code <submit><order>}) 최상위 요청 레코드입니다.
 *
 * <p>원문 카드({@code card}) 또는 저장된 토큰({@code tokenInstrument}) 중 하나를 지정해
 * 단건 카드 결제, 토큰 동시 발급({@code createToken}), Stored Credentials CIT/MIT 과금 및
 * 3DS Flex({@code threeDsFlex}) / 외부 3DS({@code externalThreeDs}) 승인을 수행합니다.
 *
 * @param merchantCode WPG 가맹점 코드({@code <paymentService merchantCode="...">}, 필수)
 * @param orderCode 주문 고유 코드({@code <order orderCode="...">}, 필수)
 * @param captureDelay 자동 매입 지연 일수(선택, 예: {@code 0} 즉시 매입, {@code "OFF"}는 수동 매입 계정 설정 따름)
 * @param description 주문 요약 설명({@code <description>}, 필수)
 * @param amount 결제 통화·지수·금액({@code <amount>}, 필수)
 * @param paymentDetailsAction {@code <paymentDetails action="...">} 속성(선택, 예: {@code "AUTHORISE"}, {@code "SALE"})
 * @param card 원문 카드({@code <CARD-SSL>} 등) 결제수단 정보({@code tokenInstrument}와 상호 배타)
 * @param tokenInstrument 저장된 토큰({@code <TOKEN-SSL>}) 결제수단 정보({@code card}와 상호 배타)
 * @param session 구매자 IP 및 세션 ID({@code <session>}, 선택·3DS 시 필수)
 * @param storedCredentials CIT/MIT 카드 저장·후속 사용 플래그({@code <storedCredentials>}, 선택)
 * @param externalThreeDs 외부 MPI 3DS 인증 데이터({@code <info3DSecure>}, 선택)
 * @param shopper 구매자 이메일·구매자 ID·브라우저 정보({@code <shopper>}, 선택)
 * @param createToken 결제 승인과 함께 수행할 토큰 발급 옵션({@code <createToken>}, 선택)
 * @param threeDsFlex 3DS Flex DDC 참조 및 챌린지 옵션({@code <additional3DSData>}, 선택)
 * @param dynamicMcc 동적 업종 코드({@code <dynamicMCC>}, 선택)
 * @param dynamicInteractionType 상호작용 유형({@code <dynamicInteractionType type="..."/>}, 선택, 예: {@code "ECOMMERCE"}, {@code "MOTO"}, {@code "CONT_AUTH"})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayWpgPaymentRequest(
        String merchantCode,
        String orderCode,
        Integer captureDelay,
        String description,
        WorldpayWpgAmountInfo amount,
        String paymentDetailsAction,
        WorldpayWpgCardDetails card,
        WorldpayWpgTokenInstrument tokenInstrument,
        WorldpayWpgSessionInfo session,
        WorldpayWpgStoredCredentialsInfo storedCredentials,
        WorldpayWpgExternalThreeDsInfo externalThreeDs,
        WorldpayWpgShopperInfo shopper,
        WorldpayWpgCreateTokenOption createToken,
        WorldpayWpgThreeDsFlexOption threeDsFlex,
        String dynamicMcc,
        String dynamicInteractionType
) {

    /**
     * 기본 Direct 카드 승인 요청을 생성합니다.
     *
     * @param merchantCode WPG 가맹점 코드
     * @param orderCode 주문 고유 코드
     * @param description 주문 요약 설명
     * @param amount 결제 금액
     * @param card 원문 카드 결제수단
     * @param session 구매자 세션 정보(선택)
     * @param shopper 구매자 정보(선택)
     * @param threeDsFlex 3DS Flex 옵션(선택)
     * @return 생성된 {@link WorldpayWpgPaymentRequest}
     */
    public static WorldpayWpgPaymentRequest ofCard(
            String merchantCode,
            String orderCode,
            String description,
            WorldpayWpgAmountInfo amount,
            WorldpayWpgCardDetails card,
            WorldpayWpgSessionInfo session,
            WorldpayWpgShopperInfo shopper,
            WorldpayWpgThreeDsFlexOption threeDsFlex
    ) {
        return new WorldpayWpgPaymentRequest(
                merchantCode, orderCode, null, description, amount, null,
                card, null, session, null, null, shopper, null, threeDsFlex, null, null
        );
    }

    /**
     * 저장된 WPG 토큰({@code <TOKEN-SSL>}) 기반 CIT/MIT 재결제 요청을 생성합니다.
     *
     * @param merchantCode WPG 가맹점 코드
     * @param orderCode 주문 고유 코드
     * @param description 주문 요약 설명
     * @param amount 결제 금액
     * @param tokenInstrument 저장 토큰 결제수단
     * @param storedCredentials Stored Credentials 구분 정보(선택)
     * @param shopper 구매자 정보(구매자 토큰 시 {@code authenticatedShopperId} 포함)
     * @return 생성된 {@link WorldpayWpgPaymentRequest}
     */
    public static WorldpayWpgPaymentRequest ofToken(
            String merchantCode,
            String orderCode,
            String description,
            WorldpayWpgAmountInfo amount,
            WorldpayWpgTokenInstrument tokenInstrument,
            WorldpayWpgStoredCredentialsInfo storedCredentials,
            WorldpayWpgShopperInfo shopper
    ) {
        return new WorldpayWpgPaymentRequest(
                merchantCode, orderCode, null, description, amount, null,
                null, tokenInstrument, null, storedCredentials, null, shopper, null, null, null, null
        );
    }
}
