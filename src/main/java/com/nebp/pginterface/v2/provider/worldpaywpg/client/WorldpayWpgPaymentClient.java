package com.nebp.pginterface.v2.provider.worldpaywpg.client;

import com.nebp.pginterface.v2.core.http.BasicAuth;
import com.nebp.pginterface.v2.provider.worldpaywpg.exception.WorldpayWpgApiException;
import com.nebp.pginterface.v2.provider.worldpaywpg.exception.WorldpayWpgTransportException;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgPaymentRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgThreeDsCompleteRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.response.WorldpayWpgPaymentResponse;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 격리 구성된 {@code worldpayWpgRestClient}를 사용해 월드페이 WPG(Worldwide Payment Gateway)
 * XML Direct API({@code POST /jsp/merchant/xml/paymentService.jsp})의 카드 승인,
 * 토큰 동시 발급, 저장 토큰 CIT/MIT 과금 및 3DS Challenge 2차 완료를 호출하는 클라이언트 컴포넌트입니다.
 *
 * <p>외부 호출자에게는 불변 Java {@code record} 요청·응답 DTO만 노출하며, 내부에서 XXE가 차단된
 * XML 코덱과 HTTP {@code 200 OK} 내 {@code <reply><error>} 예외 변환, 3DS 세션 고정 {@code Cookie}
 * 헤더 전달을 일관되게 처리합니다.
 *
 * @see <a href="https://docs.worldpay.com/apis/wpg/directintegration/quickstart">Worldpay WPG - Quick Start (Direct XML Integration)</a>
 * @see <a href="https://docs.worldpay.com/apis/wpg/directintegration/3ds2">Worldpay WPG - 3DS Flex (Direct)</a>
 * @see <a href="https://docs.worldpay.com/apis/wpg/tokenisation/createshoppertokens">Worldpay WPG - Create Shopper Tokens</a>
 * @see <a href="https://docs.worldpay.com/apis/wpg/tokenisation/usetokens">Worldpay WPG - Use Tokens</a>
 */
@Component
public class WorldpayWpgPaymentClient {

    private final RestClient restClient;

    /**
     * 월드페이 WPG 전용 XML {@link RestClient}를 주입받아 결제 클라이언트를 초기화합니다.
     *
     * @param restClient {@code worldpayWpgRestClient} 한정자로 주입되는 전용 기반 {@link RestClient}
     */
    public WorldpayWpgPaymentClient(
            @Qualifier("worldpayWpgRestClient") RestClient restClient
    ) {
        this.restClient = Objects.requireNonNull(restClient, "restClient must not be null");
    }

    /**
     * 원문 카드({@code <CARD-SSL>}) 또는 저장된 토큰({@code <TOKEN-SSL>})으로 Direct 결제 승인을
     * 요청합니다(멱등 키 헤더 미전송 기본 오버로드).
     *
     * @param auth 스토어별 월드페이 WPG XML HTTP Basic 인증 정보
     * @param request 결제 승인 요청 레코드
     * @return 승인 결과, 발급 토큰 또는 3DS Challenge 상세 및 {@code machineCookie}를 담은 {@link WorldpayWpgPaymentResponse}
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws IllegalArgumentException 필수 요청 항목이 누락되었거나 형식이 잘못된 경우
     * @throws WorldpayWpgApiException HTTP 오류 또는 XML {@code <reply><error>} 응답을 수신한 경우
     * @throws WorldpayWpgTransportException 타임아웃·네트워크 장애 또는 손상된 XML 응답이 발생한 경우
     * @see <a href="https://docs.worldpay.com/apis/wpg/directintegration/quickstart">Worldpay WPG - Direct Payment Requests</a>
     * @see <a href="https://docs.worldpay.com/apis/wpg/industryschemeextras/storedcredentials">Worldpay WPG - Stored Credentials (CIT &amp; MIT)</a>
     */
    public WorldpayWpgPaymentResponse authorize(
            BasicAuth auth,
            WorldpayWpgPaymentRequest request
    ) {
        return authorize(auth, request, null);
    }

    /**
     * 선택적 {@code Idempotency-Key} 헤더와 함께 Direct 카드·토큰 결제 승인을 요청합니다.
     *
     * <p>3DS Challenge가 요구되는 경우 응답의 {@link WorldpayWpgPaymentResponse#isChallengeRequired()}가
     * {@code true}가 되며, 상위 애플리케이션은 {@link WorldpayWpgPaymentResponse#challenge()}로 고객
     * 챌린지를 수행한 뒤 {@link WorldpayWpgPaymentResponse#machineCookie()}를 보관해
     * {@link #completeThreeDs} 호출 시 전달합니다.
     *
     * @param auth 스토어별 월드페이 WPG XML HTTP Basic 인증 정보
     * @param request 결제 승인 요청 레코드
     * @param idempotencyKey WPG 멱등성 보장을 위한 {@code Idempotency-Key} 헤더 값(선택)
     * @return 승인 결과 또는 3DS Challenge 정보를 담은 {@link WorldpayWpgPaymentResponse}
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws IllegalArgumentException 필수 요청 항목이 누락되었거나 형식이 잘못된 경우
     * @throws WorldpayWpgApiException HTTP 오류 또는 XML {@code <reply><error>} 응답을 수신한 경우
     * @throws WorldpayWpgTransportException 타임아웃·네트워크 장애 또는 손상된 XML 응답이 발생한 경우
     * @see <a href="https://docs.worldpay.com/apis/wpg/directintegration/quickstart">Worldpay WPG - Direct Payment Requests</a>
     * @see <a href="https://docs.worldpay.com/apis/wpg/troubleshoot/idempotencyerrors">Worldpay WPG - Idempotency</a>
     */
    public WorldpayWpgPaymentResponse authorize(
            BasicAuth auth,
            WorldpayWpgPaymentRequest request,
            String idempotencyKey
    ) {
        Objects.requireNonNull(auth, "auth must not be null");
        String xmlPayload = WorldpayWpgPaymentXmlWriter.toSubmitPaymentXml(request);
        return WorldpayWpgClientSupport.postPaymentXml(
                restClient, auth, xmlPayload, null, idempotencyKey, "authorize");
    }

    /**
     * 고객이 3DS Challenge 인증을 완료한 뒤, 최초 승인 응답에서 수신한 {@code machine} 세션 쿠키와
     * 동일한 {@code orderCode}·{@code sessionId}를 전송해 최종 승인을 완료합니다.
     *
     * @param auth 스토어별 월드페이 WPG XML HTTP Basic 인증 정보
     * @param request 3DS2({@code <completedAuthentication/>}) 또는 3DS1({@code <paResponse>}) 완료 요청 레코드
     * @param machineCookie 최초 챌린지 응답의 {@code Set-Cookie}에서 추출한 {@code machine=...} 쿠키 헤더 값(선택)
     * @return 최종 승인 결과 {@link WorldpayWpgPaymentResponse}
     * @throws NullPointerException {@code auth} 또는 {@code request}가 {@code null}인 경우
     * @throws IllegalArgumentException 필수 요청 항목이 누락된 경우
     * @throws WorldpayWpgApiException HTTP 오류 또는 XML {@code <reply><error>} 응답을 수신한 경우
     * @throws WorldpayWpgTransportException 타임아웃·네트워크 장애 또는 손상된 XML 응답이 발생한 경우
     * @see <a href="https://docs.worldpay.com/apis/wpg/directintegration/3ds2">Worldpay WPG - 3DS Flex Second Payment Request</a>
     * @see <a href="https://docs.worldpay.com/apis/wpg/directintegration/cardinalsecuretest">Worldpay WPG - 3DS Flex with Cardinal</a>
     */
    public WorldpayWpgPaymentResponse completeThreeDs(
            BasicAuth auth,
            WorldpayWpgThreeDsCompleteRequest request,
            String machineCookie
    ) {
        Objects.requireNonNull(auth, "auth must not be null");
        String xmlPayload = WorldpayWpgPaymentXmlWriter.toThreeDsCompleteXml(request);
        return WorldpayWpgClientSupport.postPaymentXml(
                restClient, auth, xmlPayload, machineCookie, null, "completeThreeDs");
    }
}
