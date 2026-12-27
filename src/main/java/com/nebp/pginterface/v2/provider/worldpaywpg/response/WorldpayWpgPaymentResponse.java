package com.nebp.pginterface.v2.provider.worldpaywpg.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgChallengeDetailsInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgPaymentResultInfo;
import com.nebp.pginterface.v2.provider.worldpaywpg.model.WorldpayWpgTokenResultInfo;

/**
 * 월드페이 WPG 결제 승인({@code authorize}), 3DS 완료({@code completeThreeDs}) 및
 * 주문 상태 조회({@code inquireOrder})의 {@code <reply><orderStatus>} 응답을 담는 최상위 레코드입니다.
 *
 * <p>3DS Challenge 응답 시 WPG HTTP 응답 헤더({@code Set-Cookie})로 전달된 {@code machineCookie}는
 * 2차 완료 요청의 {@code Cookie} 헤더로 회신하기 위해 보존되며 {@link #toString()}에서는 마스킹됩니다.
 *
 * @param merchantCode 응답 루트 {@code <paymentService merchantCode="...">}의 가맹점 코드
 * @param orderCode 응답 {@code <orderStatus orderCode="...">}의 주문 코드
 * @param payment 승인·거절·조회 결제 결과({@code <payment>}, 3DS 챌린지 대기 중에는 {@code null})
 * @param token 토큰 생성 요청 시 발급된 토큰 정보({@code <token>}, 선택)
 * @param challenge 3DS Challenge가 요구될 때 반환되는 챌린지 상세 정보(승인 완료 시 {@code null})
 * @param machineCookie WPG {@code Set-Cookie} 응답 헤더에서 추출한 세션 고정 쿠키(예: {@code "machine=0aa20016;path=/"})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WorldpayWpgPaymentResponse(
        String merchantCode,
        String orderCode,
        WorldpayWpgPaymentResultInfo payment,
        WorldpayWpgTokenResultInfo token,
        WorldpayWpgChallengeDetailsInfo challenge,
        String machineCookie
) {

    /**
     * 추가 3DS Challenge 인증이 필요한 중간 응답인지 여부를 반환합니다.
     *
     * @return {@code challenge} 정보가 존재하면 {@code true}
     */
    public boolean isChallengeRequired() {
        return challenge != null;
    }

    /**
     * {@code payment} 요소가 존재하는 경우 최근 결제 이벤트 상태({@code lastEvent})를 반환합니다.
     *
     * @return {@code lastEvent}(예: {@code "AUTHORISED"}, {@code "REFUSED"}, 없으면 {@code null})
     */
    public String lastEvent() {
        return (payment != null) ? payment.lastEvent() : null;
    }

    /**
     * 세션 고정 쿠키({@code machineCookie})가 로그에 평문 노출되지 않도록 마스킹합니다.
     *
     * @return {@code machineCookie}가 {@code [MASKED]}로 치환된 문자열 표현
     */
    @Override
    public String toString() {
        String maskedCookie = (machineCookie != null) ? "[MASKED]" : "null";
        return "WorldpayWpgPaymentResponse[merchantCode=" + merchantCode
                + ", orderCode=" + orderCode
                + ", payment=" + payment
                + ", token=" + token
                + ", challenge=" + challenge
                + ", machineCookie=" + maskedCookie + "]";
    }
}
