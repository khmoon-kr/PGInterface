package com.nebp.pginterface.v2.provider.worldpayaccess.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 월드페이 엑세스 Integrated 3DS의 DDC(Device Data Collection) 완료 후
 * {@code _actions.supply3dsDeviceData.href} 액션 링크로 전송하는 요청 본문 레코드입니다.
 *
 * @param collectionReference 브라우저 {@code postMessage}({@code SessionId}) 또는 모바일 SDK가 반환한
 *         DDC 수집 참조 식별자(DDC 실패 시 {@code null} 허용)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayAccessThreeDsDeviceDataRequest(
        String collectionReference
) {

    /**
     * 수집된 DDC 세션 참조값으로 {@link WorldpayAccessThreeDsDeviceDataRequest}를 생성합니다.
     *
     * @param collectionReference DDC 수집 참조 식별자
     * @return 생성된 {@link WorldpayAccessThreeDsDeviceDataRequest}
     */
    public static WorldpayAccessThreeDsDeviceDataRequest of(String collectionReference) {
        return new WorldpayAccessThreeDsDeviceDataRequest(collectionReference);
    }

    /**
     * 브라우저 DDC 실행이 실패·타임아웃되었을 때 빈 JSON 객체({@code {}})로 결제를 재개하기 위한
     * 요청 레코드를 반환합니다.
     *
     * @return {@code collectionReference}가 {@code null}인 요청 레코드
     */
    public static WorldpayAccessThreeDsDeviceDataRequest empty() {
        return new WorldpayAccessThreeDsDeviceDataRequest(null);
    }
}
