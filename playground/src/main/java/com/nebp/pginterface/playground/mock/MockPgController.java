package com.nebp.pginterface.playground.mock;

import com.nebp.pginterface.playground.capture.MockWireRegistry;
import com.nebp.pginterface.playground.capture.MockWireRegistry.CapturedWire;
import com.nebp.pginterface.v2.core.support.SensitiveDataMasker;
import com.nebp.pginterface.v2.provider.checkoutcom.CheckoutComMasking;
import com.nebp.pginterface.v2.provider.naverpay.NaverPayMasking;
import com.nebp.pginterface.v2.provider.omise.OmiseMasking;
import com.nebp.pginterface.v2.provider.paypal.PayPalMasking;
import com.nebp.pginterface.v2.provider.stripe.StripeMasking;
import com.nebp.pginterface.v2.provider.tosspayments.TossPaymentsMasking;
import com.nebp.pginterface.v2.provider.worldpayaccess.WorldpayAccessMasking;
import com.nebp.pginterface.v2.provider.worldpaywpg.WorldpayWpgMasking;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StreamUtils;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 플레이그라운드의 내장 Mock PG 시뮬레이터 엔드포인트입니다.
 *
 * <p>실제 {@code PGInterface} 클라이언트가 전송한 HTTP 요청(JSON, XML, Form-UrlEncoded)을 루프백 소켓으로 수신해
 * 와이어 페이로드를 캡처하고, 각 PG의 공식 응답 스키마(또는 4xx/5xx 시뮬레이션 오류)를 반환합니다.
 */
@RestController
@RequestMapping("/mock-pg/{traceSlot}/{pgId}")
public class MockPgController {

    private final MockWireRegistry wireRegistry;

    public MockPgController(MockWireRegistry wireRegistry) {
        this.wireRegistry = wireRegistry;
    }

    @RequestMapping("/**")
    public ResponseEntity<String> handleMockPg(
            @PathVariable String traceSlot,
            @PathVariable String pgId,
            @RequestHeader HttpHeaders headers,
            HttpServletRequest servletRequest
    ) throws IOException {
        String traceId = traceSlot;
        String outcome = "SUCCESS";
        int marker = traceSlot.indexOf("__");
        if (marker > 0) {
            traceId = traceSlot.substring(0, marker);
            outcome = traceSlot.substring(marker + 2);
        }

        String prefix = "/mock-pg/" + traceSlot + "/" + pgId;
        String requestUri = servletRequest.getRequestURI();
        String subPath = requestUri.startsWith(prefix) ? requestUri.substring(prefix.length()) : requestUri;
        if (subPath.isEmpty()) {
            subPath = "/";
        }

        byte[] bodyBytes = StreamUtils.copyToByteArray(servletRequest.getInputStream());
        String rawBody = new String(bodyBytes, StandardCharsets.UTF_8);
        SensitiveDataMasker masker = resolveMasker(pgId);

        String mockOrigin = servletRequest.getScheme() + "://" + servletRequest.getServerName()
                + ":" + servletRequest.getServerPort() + prefix;
        ResponseEntity<String> mockResponse =
                MockPgResponses.respond(pgId, servletRequest.getMethod(), subPath, rawBody, outcome, mockOrigin);

        wireRegistry.record(traceId, new CapturedWire(
                servletRequest.getMethod(),
                masker.maskFreeText(subPath),
                servletRequest.getQueryString(),
                servletRequest.getContentType(),
                masker.maskHeaders(headers),
                masker.maskBody(rawBody),
                mockResponse.getBody() != null ? masker.maskBody(mockResponse.getBody()) : null
        ));

        return mockResponse;
    }

    private static SensitiveDataMasker resolveMasker(String pgId) {
        return switch (pgId) {
            case "tosspayments" -> TossPaymentsMasking.MASKER;
            case "naverpay" -> NaverPayMasking.MASKER;
            case "paypal" -> PayPalMasking.MASKER;
            case "worldpayaccess" -> WorldpayAccessMasking.MASKER;
            case "worldpaywpg" -> WorldpayWpgMasking.MASKER;
            case "checkoutcom" -> CheckoutComMasking.MASKER;
            case "omise" -> OmiseMasking.MASKER;
            case "stripe" -> StripeMasking.MASKER;
            default -> SensitiveDataMasker.standard();
        };
    }
}
