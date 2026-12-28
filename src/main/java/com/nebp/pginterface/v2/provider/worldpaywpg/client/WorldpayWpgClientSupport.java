package com.nebp.pginterface.v2.provider.worldpaywpg.client;

import com.nebp.pginterface.v2.core.http.BasicAuth;
import com.nebp.pginterface.v2.core.http.RestClientFactory;
import com.nebp.pginterface.v2.core.http.RestClientOptions;
import com.nebp.pginterface.v2.core.http.RestClientSupport;
import com.nebp.pginterface.v2.core.support.ActionUriValidator;
import com.nebp.pginterface.v2.provider.worldpaywpg.WorldpayWpgMasking;
import com.nebp.pginterface.v2.provider.worldpaywpg.config.WorldpayWpgProperties;
import com.nebp.pginterface.v2.provider.worldpaywpg.exception.WorldpayWpgApiException;
import com.nebp.pginterface.v2.provider.worldpaywpg.exception.WorldpayWpgTransportException;
import com.nebp.pginterface.v2.provider.worldpaywpg.response.WorldpayWpgModificationResponse;
import com.nebp.pginterface.v2.provider.worldpaywpg.response.WorldpayWpgPaymentResponse;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

/**
 * 월드페이 WPG 결제·사후관리 클라이언트가 공통으로 사용하는 운영/샌드박스 동적 Base URL 검증,
 * XML HTTP 전송, 3DS 세션 {@code Cookie} / {@code Set-Cookie} 처리, {@code Idempotency-Key} 적용 및
 * HTTP·XML 오류 변환 헬퍼 클래스입니다.
 */
final class WorldpayWpgClientSupport {

    private static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";
    static final Set<String> ALLOWED_HTTPS_DOMAINS = Set.of("worldpay.com");

    /**
     * 내부 헬퍼 클래스의 인스턴스화를 방지하는 private 생성자입니다.
     */
    private WorldpayWpgClientSupport() {
    }

    /**
     * 스토어별 동적 Base URL 오버라이드가 프로퍼티의 운영/샌드박스 URL과 동일 Origin이거나
     * 공식 {@code *.worldpay.com} HTTPS 도메인에 속하고 루트 경로만 포함하는지 검증합니다.
     *
     * @param baseUrlOverride 검증할 Base URL 오버라이드
     * @param properties 월드페이 WPG 프로퍼티
     * @return 후행 슬래시가 제거된 검증 완료 Base URL
     */
    static String validateBaseUrlOverride(String baseUrlOverride, WorldpayWpgProperties properties) {
        String normalized = RestClientOptions.validateBaseUrl(baseUrlOverride);
        URI allowed;
        try {
            allowed = ActionUriValidator.requireAllowedUri(
                    normalized, properties.activeBaseUrl(), ALLOWED_HTTPS_DOMAINS, "baseUrlOverride");
        } catch (IllegalArgumentException primaryEx) {
            allowed = null;
            for (String altBase : List.of(properties.baseUrl(), properties.sandboxBaseUrl())) {
                try {
                    allowed = ActionUriValidator.requireAllowedUri(
                            normalized, altBase, ALLOWED_HTTPS_DOMAINS, "baseUrlOverride");
                    break;
                } catch (IllegalArgumentException ignored) {
                    // try next configured origin
                }
            }
            if (allowed == null) {
                throw primaryEx;
            }
        }
        String rawPath = allowed.getRawPath();
        if (StringUtils.hasText(rawPath) && !"/".equals(rawPath)) {
            throw new IllegalArgumentException("baseUrlOverride must not contain a path prefix");
        }
        return normalized.endsWith("/") ? normalized.substring(0, normalized.length() - 1) : normalized;
    }

    /**
     * XML 요청 본문을 WPG {@code POST /jsp/merchant/xml/paymentService.jsp}로 전송하고
     * 응답 XML 및 {@code Set-Cookie} 헤더를 {@link WorldpayWpgPaymentResponse}로 변환합니다.
     *
     * @param baseClient 기반 {@link RestClient}
     * @param auth 스토어별 Basic 인증 정보
     * @param baseUrlOverride 요청 단위 Base URL 오버라이드({@code null}이면 기본 URL 사용)
     * @param xmlPayload 전송할 UTF-8 XML 문자열
     * @param cookieHeader 3DS 2차 요청 시 회신할 {@code Cookie} 헤더 값(선택)
     * @param idempotencyKey WPG 멱등성 보장을 위한 {@code Idempotency-Key} 헤더 값(선택)
     * @param operation 실행 작업명
     * @return 역직렬화된 {@link WorldpayWpgPaymentResponse}
     */
    static WorldpayWpgPaymentResponse postPaymentXml(
            RestClient baseClient,
            BasicAuth auth,
            String baseUrlOverride,
            String xmlPayload,
            String cookieHeader,
            String idempotencyKey,
            String operation
    ) {
        ResponseEntity<byte[]> entity = executeXmlPost(
                baseClient, auth, baseUrlOverride, xmlPayload, cookieHeader, idempotencyKey, operation);
        HttpStatusCode status = (entity != null) ? entity.getStatusCode() : HttpStatus.OK;
        byte[] bodyBytes = (entity != null) ? entity.getBody() : null;
        String machineCookie = (entity != null) ? extractMachineCookie(entity.getHeaders()) : null;
        return WorldpayWpgXmlParser.parsePaymentResponse(status, bodyBytes, machineCookie, operation);
    }

    /**
     * 주문 변경 XML 요청 본문을 전송하고 {@link WorldpayWpgModificationResponse}로 변환합니다.
     *
     * @param baseClient 기반 {@link RestClient}
     * @param auth 스토어별 Basic 인증 정보
     * @param baseUrlOverride 요청 단위 Base URL 오버라이드({@code null}이면 기본 URL 사용)
     * @param xmlPayload 전송할 UTF-8 XML 문자열
     * @param operation 실행 작업명
     * @return 역직렬화된 {@link WorldpayWpgModificationResponse}
     */
    static WorldpayWpgModificationResponse postModificationXml(
            RestClient baseClient,
            BasicAuth auth,
            String baseUrlOverride,
            String xmlPayload,
            String operation
    ) {
        ResponseEntity<byte[]> entity = executeXmlPost(
                baseClient, auth, baseUrlOverride, xmlPayload, null, null, operation);
        HttpStatusCode status = (entity != null) ? entity.getStatusCode() : HttpStatus.OK;
        byte[] bodyBytes = (entity != null) ? entity.getBody() : null;
        return WorldpayWpgXmlParser.parseModificationResponse(status, bodyBytes, operation);
    }

    /**
     * 동적 {@link BasicAuth}, 선택적 Base URL 오버라이드 및 {@code Cookie}·{@code Idempotency-Key} 헤더를 적용해
     * XML {@code POST} 호출을 실행하고 전송 장애를 {@link WorldpayWpgTransportException}으로 감쌉니다.
     *
     * @param baseClient 기반 {@link RestClient}
     * @param auth 스토어별 Basic 인증 정보
     * @param baseUrlOverride 요청 단위 Base URL 오버라이드({@code null} 가능)
     * @param xmlPayload 전송할 XML 문자열
     * @param cookieHeader 선택적 {@code Cookie} 헤더 값
     * @param idempotencyKey 선택적 {@code Idempotency-Key} 헤더 값
     * @param operation 실행 작업명
     * @return 응답 헤더·바이트 본문을 담은 {@link ResponseEntity}
     */
    private static ResponseEntity<byte[]> executeXmlPost(
            RestClient baseClient,
            BasicAuth auth,
            String baseUrlOverride,
            String xmlPayload,
            String cookieHeader,
            String idempotencyKey,
            String operation
    ) {
        RestClient authenticatedClient = RestClientFactory.withAuth(baseClient, auth, baseUrlOverride);
        return RestClientSupport.execute(() -> authenticatedClient.post()
                .uri(WorldpayWpgProperties.PAYMENT_SERVICE_PATH)
                .headers(headers -> {
                    RestClientSupport.applyHeaderIfHasText(headers, HttpHeaders.COOKIE, cookieHeader);
                    RestClientSupport.applyHeaderIfHasText(headers, IDEMPOTENCY_KEY_HEADER, idempotencyKey);
                })
                .body(xmlPayload)
                .retrieve()
                .onStatus(HttpStatusCode::isError, WorldpayWpgClientSupport::handleHttpError)
                .toEntity(byte[].class),
                ex -> WorldpayWpgTransportException.from(operation, ex));
    }

    /**
     * HTTP 응답의 {@code Set-Cookie} 헤더 목록에서 WPG {@code machine=...} 쿠키를 우선 추출합니다.
     *
     * @param headers HTTP 응답 헤더
     * @return 추출된 쿠키 문자열(미존재 시 {@code null})
     */
    static String extractMachineCookie(HttpHeaders headers) {
        if (headers == null) {
            return null;
        }
        List<String> cookies = headers.get(HttpHeaders.SET_COOKIE);
        if (cookies == null || cookies.isEmpty()) {
            return null;
        }
        for (String cookie : cookies) {
            if (StringUtils.hasText(cookie) && cookie.trim().startsWith("machine=")) {
                return cookie.trim();
            }
        }
        String first = cookies.get(0);
        return StringUtils.hasText(first) ? first.trim() : null;
    }

    /**
     * HTTP {@code 4xx}/{@code 5xx} 오류 응답 수신 시 XML {@code <error>} 파싱을 시도하거나
     * 마스킹된 텍스트로 폴백해 {@link WorldpayWpgApiException}을 발생시킵니다.
     *
     * @param request 실패한 HTTP 요청
     * @param response WPG 오류 응답
     * @throws IOException 응답 스트림 읽기 중 I/O 오류가 발생한 경우
     */
    static void handleHttpError(HttpRequest request, ClientHttpResponse response) throws IOException {
        HttpStatusCode status = response.getStatusCode();
        byte[] bodyBytes = RestClientSupport.readBodyBytes(response);
        WorldpayWpgApiException xmlError = WorldpayWpgXmlParser.tryParseXmlError(status, bodyBytes);
        if (xmlError != null) {
            throw xmlError;
        }
        String masked = RestClientSupport.extractMaskedErrorText(
                response, bodyBytes, WorldpayWpgMasking.MASKER);
        String message = StringUtils.hasText(masked) ? masked : response.getStatusText();
        throw new WorldpayWpgApiException(status, "HTTP_" + status.value(), message);
    }
}
