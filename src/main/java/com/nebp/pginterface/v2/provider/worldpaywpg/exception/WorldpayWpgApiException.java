package com.nebp.pginterface.v2.provider.worldpaywpg.exception;

import com.nebp.pginterface.v2.core.exception.ExternalApiException;
import org.springframework.http.HttpStatusCode;

/**
 * 월드페이 WPG(Worldwide Payment Gateway) XML API 호출 중 HTTP {@code 4xx}/{@code 5xx} 오류를
 * 수신했거나, HTTP {@code 200 OK} 응답 본문 내에 {@code <reply><error code="...">} 또는
 * {@code <reply><orderStatus><error code="...">} 요소가 포함되었을 때 발생하는 예외입니다.
 *
 * <p>공통 {@link ExternalApiException}을 상속해 HTTP 상태 코드, WPG 에러 코드 및 마스킹된 에러 메시지를
 * 보존하며, 주문 단위 오류인 경우 {@code orderCode}를 추가로 제공합니다.
 */
public class WorldpayWpgApiException extends ExternalApiException {

    private final String orderCode;

    /**
     * HTTP 상태 코드와 WPG 에러 코드·메시지로 예외를 생성합니다.
     *
     * @param httpStatus PG 응답 HTTP 상태 코드(XML {@code <reply><error>} 오류인 경우 {@code 200 OK} 포함)
     * @param errorCode WPG {@code <error code="...">} 값(또는 {@code HTTP_xxx})
     * @param errorMessage 마스킹된 오류 상세 메시지
     */
    public WorldpayWpgApiException(HttpStatusCode httpStatus, String errorCode, String errorMessage) {
        this(httpStatus, errorCode, errorMessage, null);
    }

    /**
     * HTTP 상태 코드, WPG 에러 코드·메시지 및 선택적 주문 코드({@code orderCode})로 예외를 생성합니다.
     *
     * @param httpStatus PG 응답 HTTP 상태 코드
     * @param errorCode WPG 에러 코드
     * @param errorMessage 마스킹된 오류 상세 메시지
     * @param orderCode {@code <orderStatus orderCode="...">}에 포함된 주문 코드(없으면 {@code null})
     */
    public WorldpayWpgApiException(
            HttpStatusCode httpStatus,
            String errorCode,
            String errorMessage,
            String orderCode
    ) {
        super(
                "WorldpayWpg API error [" + httpStatus.value() + "] " + errorCode + ": " + errorMessage,
                httpStatus,
                errorCode,
                errorMessage
        );
        this.orderCode = orderCode;
    }

    /**
     * 주문 단위 XML 오류 응답에 포함된 {@code orderCode}를 반환합니다.
     *
     * @return 주문 코드(최상위 {@code <reply><error>}이거나 HTTP 오류이면 {@code null})
     */
    public String getOrderCode() {
        return orderCode;
    }

    /**
     * HTTP {@code 2xx} 응답 내부의 {@code <reply><error>}로 전달된 비즈니스·스키마 오류인지 여부를 반환합니다.
     *
     * @return HTTP 2xx 상태이면서 XML {@code <error>}로 발생한 예외이면 {@code true}
     */
    public boolean isXmlReplyError() {
        return getHttpStatus().is2xxSuccessful();
    }

    /**
     * 예외의 에러 코드가 지정한 {@link WorldpayWpgErrorCode}와 일치하는지 비교합니다.
     *
     * @param code 비교할 {@link WorldpayWpgErrorCode}
     * @return 일치하면 {@code true}
     */
    public boolean matches(WorldpayWpgErrorCode code) {
        return code != null && code.code().equals(getErrorCode());
    }
}
