package com.nebp.pginterface.v2.provider.worldpaywpg.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 월드페이 WPG 3DS Challenge 완료 후 최종 승인을 요청하는 2차 XML 제출
 * ({@code <submit><order orderCode="..."><info3DSecure>...</info3DSecure><session id="..."/></order></submit>})
 * 요청 레코드입니다.
 *
 * <p>3DS2(3DS Flex) 챌린지 완료 시에는 {@link #threeDs2(String, String, String)}로 생성해
 * {@code <completedAuthentication/>} 빈 요소를 전송하며, 3DS1 폴백 응답을 완료하는 경우에는
 * {@link #threeDs1(String, String, String, String)}로 {@code <paResponse>}를 전송합니다.
 *
 * @param merchantCode WPG 가맹점 코드(필수)
 * @param orderCode 최초 결제 요청과 동일한 주문 고유 코드(필수)
 * @param sessionId 최초 결제 요청과 동일한 {@code <session id="..."/>} 값(필수)
 * @param paResponse 3DS1 폴백 완료 시에만 전달하는 PaRes 문자열(3DS2 시 {@code null})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayWpgThreeDsCompleteRequest(
        String merchantCode,
        String orderCode,
        String sessionId,
        String paResponse
) {

    /**
     * 3DS2(3DS Flex) Challenge 완료 후 {@code <completedAuthentication/>}을 전송하는 요청을 생성합니다.
     *
     * @param merchantCode WPG 가맹점 코드
     * @param orderCode 최초 결제 요청의 {@code orderCode}
     * @param sessionId 최초 결제 요청의 {@code session.id}
     * @return 3DS2 완료 요청 레코드
     */
    public static WorldpayWpgThreeDsCompleteRequest threeDs2(
            String merchantCode,
            String orderCode,
            String sessionId
    ) {
        return new WorldpayWpgThreeDsCompleteRequest(merchantCode, orderCode, sessionId, null);
    }

    /**
     * 3DS1 폴백 인증 완료 후 {@code <paResponse>}를 전송하는 요청을 생성합니다.
     *
     * @param merchantCode WPG 가맹점 코드
     * @param orderCode 최초 결제 요청의 {@code orderCode}
     * @param sessionId 최초 결제 요청의 {@code session.id}
     * @param paResponse 카드사 ACS가 반환한 PaRes 문자열
     * @return 3DS1 완료 요청 레코드
     */
    public static WorldpayWpgThreeDsCompleteRequest threeDs1(
            String merchantCode,
            String orderCode,
            String sessionId,
            String paResponse
    ) {
        return new WorldpayWpgThreeDsCompleteRequest(merchantCode, orderCode, sessionId, paResponse);
    }

    /**
     * 3DS1 {@code paResponse}가 평문 노출되지 않도록 마스킹한 문자열을 반환합니다.
     *
     * @return {@code paResponse}가 {@code [MASKED]}로 치환된 문자열 표현
     */
    @Override
    public String toString() {
        String maskedPaRes = (paResponse != null) ? "[MASKED]" : "null";
        return "WorldpayWpgThreeDsCompleteRequest[merchantCode=" + merchantCode
                + ", orderCode=" + orderCode
                + ", sessionId=" + sessionId
                + ", paResponse=" + maskedPaRes + "]";
    }
}
