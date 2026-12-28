package com.nebp.pginterface.playground.execution;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.exc.ValueInstantiationException;
import com.nebp.pginterface.playground.capture.MockWireRegistry;
import com.nebp.pginterface.playground.capture.MockWireRegistry.CapturedWire;
import com.nebp.pginterface.playground.capture.WireLogCapture;
import com.nebp.pginterface.playground.execution.PlaygroundModels.AuthInput;
import com.nebp.pginterface.playground.execution.PlaygroundModels.PlaygroundExecuteCommand;
import com.nebp.pginterface.playground.execution.PlaygroundModels.PlaygroundExecuteResult;
import com.nebp.pginterface.v2.core.exception.ExternalApiException;
import com.nebp.pginterface.v2.core.exception.ExternalTransportException;
import com.nebp.pginterface.v2.core.http.BasicAuth;
import com.nebp.pginterface.v2.core.http.BearerAuth;
import com.nebp.pginterface.v2.core.http.EndpointEnvironment;
import com.nebp.pginterface.v2.core.http.HeaderAuth;
import com.nebp.pginterface.v2.core.http.HttpAuth;
import com.nebp.pginterface.v2.core.http.RestClientOptions;
import com.nebp.pginterface.v2.provider.checkoutcom.client.CheckoutComPaymentClient;
import com.nebp.pginterface.v2.provider.checkoutcom.client.CheckoutComSessionClient;
import com.nebp.pginterface.v2.provider.checkoutcom.config.CheckoutComProperties;
import com.nebp.pginterface.v2.provider.checkoutcom.exception.CheckoutComApiException;
import com.nebp.pginterface.v2.provider.checkoutcom.request.CheckoutComCaptureRequest;
import com.nebp.pginterface.v2.provider.checkoutcom.request.CheckoutComPaymentRequest;
import com.nebp.pginterface.v2.provider.checkoutcom.request.CheckoutComRefundRequest;
import com.nebp.pginterface.v2.provider.checkoutcom.request.CheckoutComSessionCompleteRequest;
import com.nebp.pginterface.v2.provider.checkoutcom.request.CheckoutComSessionCreateRequest;
import com.nebp.pginterface.v2.provider.checkoutcom.request.CheckoutComSessionSubmitRequest;
import com.nebp.pginterface.v2.provider.checkoutcom.request.CheckoutComVoidRequest;
import com.nebp.pginterface.v2.provider.naverpay.client.NaverPayPaymentClient;
import com.nebp.pginterface.v2.provider.naverpay.client.NaverPayRecurrentClient;
import com.nebp.pginterface.v2.provider.naverpay.config.NaverPayAuth;
import com.nebp.pginterface.v2.provider.naverpay.config.NaverPayProperties;
import com.nebp.pginterface.v2.provider.naverpay.exception.NaverPayApiException;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayApplyRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayCancelRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayCashReceiptRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayHistoryQueryRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayPurchaseConfirmRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayRecurrentExpireRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayRecurrentListRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayRecurrentPayApprovalRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayRecurrentPayReserveRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayRecurrentRegistApprovalRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayRecurrentRegistReserveRequest;
import com.nebp.pginterface.v2.provider.naverpay.request.NaverPayReserveRequest;
import com.nebp.pginterface.v2.provider.omise.client.OmiseChargeClient;
import com.nebp.pginterface.v2.provider.omise.client.OmiseCustomerClient;
import com.nebp.pginterface.v2.provider.omise.config.OmiseProperties;
import com.nebp.pginterface.v2.provider.omise.exception.OmiseApiException;
import com.nebp.pginterface.v2.provider.omise.request.OmiseCardUpdateRequest;
import com.nebp.pginterface.v2.provider.omise.request.OmiseChargeCaptureRequest;
import com.nebp.pginterface.v2.provider.omise.request.OmiseChargeCreateRequest;
import com.nebp.pginterface.v2.provider.omise.request.OmiseCustomerCreateRequest;
import com.nebp.pginterface.v2.provider.omise.request.OmiseCustomerUpdateRequest;
import com.nebp.pginterface.v2.provider.omise.request.OmiseRefundCreateRequest;
import com.nebp.pginterface.v2.provider.paypal.client.PayPalAuthClient;
import com.nebp.pginterface.v2.provider.paypal.client.PayPalOrderClient;
import com.nebp.pginterface.v2.provider.paypal.client.PayPalPaymentClient;
import com.nebp.pginterface.v2.provider.paypal.client.PayPalVaultClient;
import com.nebp.pginterface.v2.provider.paypal.config.PayPalAuth;
import com.nebp.pginterface.v2.provider.paypal.config.PayPalProperties;
import com.nebp.pginterface.v2.provider.paypal.exception.PayPalApiException;
import com.nebp.pginterface.v2.provider.paypal.request.PayPalAuthorizationCaptureRequest;
import com.nebp.pginterface.v2.provider.paypal.request.PayPalOAuthTokenRequest;
import com.nebp.pginterface.v2.provider.paypal.request.PayPalOrderActionRequest;
import com.nebp.pginterface.v2.provider.paypal.request.PayPalOrderCreateRequest;
import com.nebp.pginterface.v2.provider.paypal.request.PayPalOrderUpdateRequest;
import com.nebp.pginterface.v2.provider.paypal.request.PayPalPaymentTokenCreateRequest;
import com.nebp.pginterface.v2.provider.paypal.request.PayPalReauthorizeRequest;
import com.nebp.pginterface.v2.provider.paypal.request.PayPalRefundRequest;
import com.nebp.pginterface.v2.provider.paypal.request.PayPalSetupTokenCreateRequest;
import com.nebp.pginterface.v2.provider.stripe.client.StripePaymentIntentClient;
import com.nebp.pginterface.v2.provider.stripe.client.StripePaymentMethodClient;
import com.nebp.pginterface.v2.provider.stripe.config.StripeProperties;
import com.nebp.pginterface.v2.provider.stripe.exception.StripeApiException;
import com.nebp.pginterface.v2.provider.stripe.request.StripeCustomerCreateRequest;
import com.nebp.pginterface.v2.provider.stripe.request.StripePaymentIntentCancelRequest;
import com.nebp.pginterface.v2.provider.stripe.request.StripePaymentIntentCaptureRequest;
import com.nebp.pginterface.v2.provider.stripe.request.StripePaymentIntentConfirmRequest;
import com.nebp.pginterface.v2.provider.stripe.request.StripePaymentIntentCreateRequest;
import com.nebp.pginterface.v2.provider.stripe.request.StripePaymentMethodAttachRequest;
import com.nebp.pginterface.v2.provider.stripe.request.StripeRefundCreateRequest;
import com.nebp.pginterface.v2.provider.stripe.request.StripeSetupIntentCreateRequest;
import com.nebp.pginterface.v2.provider.tosspayments.client.TossPaymentsBillingClient;
import com.nebp.pginterface.v2.provider.tosspayments.client.TossPaymentsPaymentClient;
import com.nebp.pginterface.v2.provider.tosspayments.config.TossPaymentsProperties;
import com.nebp.pginterface.v2.provider.tosspayments.exception.TossPaymentsApiException;
import com.nebp.pginterface.v2.provider.tosspayments.request.TossPaymentsBillingChargeRequest;
import com.nebp.pginterface.v2.provider.tosspayments.request.TossPaymentsBillingIssueRequest;
import com.nebp.pginterface.v2.provider.tosspayments.request.TossPaymentsCancelRequest;
import com.nebp.pginterface.v2.provider.tosspayments.request.TossPaymentsConfirmRequest;
import com.nebp.pginterface.v2.provider.worldpayaccess.client.WorldpayAccessManagementClient;
import com.nebp.pginterface.v2.provider.worldpayaccess.client.WorldpayAccessPaymentClient;
import com.nebp.pginterface.v2.provider.worldpayaccess.config.WorldpayAccessProperties;
import com.nebp.pginterface.v2.provider.worldpayaccess.exception.WorldpayAccessApiException;
import com.nebp.pginterface.v2.provider.worldpayaccess.request.WorldpayAccessCancelRequest;
import com.nebp.pginterface.v2.provider.worldpayaccess.request.WorldpayAccessIncrementalAuthRequest;
import com.nebp.pginterface.v2.provider.worldpayaccess.request.WorldpayAccessPartialCancelRequest;
import com.nebp.pginterface.v2.provider.worldpayaccess.request.WorldpayAccessPartialRefundRequest;
import com.nebp.pginterface.v2.provider.worldpayaccess.request.WorldpayAccessPartialSettleRequest;
import com.nebp.pginterface.v2.provider.worldpayaccess.request.WorldpayAccessPaymentRequest;
import com.nebp.pginterface.v2.provider.worldpayaccess.request.WorldpayAccessThreeDsDeviceDataRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.client.WorldpayWpgModificationClient;
import com.nebp.pginterface.v2.provider.worldpaywpg.client.WorldpayWpgPaymentClient;
import com.nebp.pginterface.v2.provider.worldpaywpg.config.WorldpayWpgProperties;
import com.nebp.pginterface.v2.provider.worldpaywpg.exception.WorldpayWpgApiException;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgCancelOrRefundRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgCancelRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgCaptureRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgOrderInquiryRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgPaymentRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgRefundRequest;
import com.nebp.pginterface.v2.provider.worldpaywpg.request.WorldpayWpgThreeDsCompleteRequest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

/**
 * 플레이그라운드 화면에서 입력한 JSON 페이로드, 대상 환경(Sandbox / Live / Custom URL / Subdomain) 및 인증 정보를
 * 실제 {@code com.nebp.pginterface.v2} 클라이언트 Bean 규격으로 역직렬화·호출하고,
 * 응답 DTO와 마스킹된 와이어 로그를 수집하는 실행 서비스입니다.
 */
@Service
public class PlaygroundExecutionService {

    public record ResolvedTarget(
            boolean mockMode,
            String resolvedEnvironment,
            EndpointEnvironment sdkEnvironment,
            boolean customUrlOverride,
            String subdomainPrefix,
            String effectiveBaseUrl
    ) {
    }

    private final ObjectMapper objectMapper;
    private final WireLogCapture wireLogCapture;
    private final MockWireRegistry mockWireRegistry;

    private final RestClient tossPaymentsRestClient;
    private final RestClient naverPayRestClient;
    private final RestClient payPalRestClient;
    private final RestClient worldpayAccessRestClient;
    private final RestClient worldpayWpgRestClient;
    private final RestClient checkoutComRestClient;
    private final RestClient omiseRestClient;
    private final RestClient stripeRestClient;

    private final NaverPayProperties naverPayProperties;
    private final NaverPayPaymentClient naverPayPaymentClientBean;
    private final NaverPayRecurrentClient naverPayRecurrentClientBean;
    private final PayPalProperties payPalProperties;
    private final PayPalAuthClient payPalAuthClientBean;
    private final PayPalOrderClient payPalOrderClientBean;
    private final PayPalPaymentClient payPalPaymentClientBean;
    private final PayPalVaultClient payPalVaultClientBean;
    private final WorldpayAccessProperties worldpayAccessProperties;
    private final WorldpayAccessPaymentClient worldpayAccessPaymentClientBean;
    private final WorldpayAccessManagementClient worldpayAccessManagementClientBean;
    private final WorldpayWpgProperties worldpayWpgProperties;
    private final WorldpayWpgPaymentClient worldpayWpgPaymentClientBean;
    private final WorldpayWpgModificationClient worldpayWpgModificationClientBean;
    private final CheckoutComProperties checkoutComProperties;
    private final CheckoutComSessionClient checkoutComSessionClientBean;
    private final CheckoutComPaymentClient checkoutComPaymentClientBean;

    public PlaygroundExecutionService(
            ObjectMapper objectMapper,
            WireLogCapture wireLogCapture,
            MockWireRegistry mockWireRegistry,
            @Qualifier("tossPaymentsRestClient") RestClient tossPaymentsRestClient,
            @Qualifier("naverPayRestClient") RestClient naverPayRestClient,
            @Qualifier("payPalRestClient") RestClient payPalRestClient,
            @Qualifier("worldpayAccessRestClient") RestClient worldpayAccessRestClient,
            @Qualifier("worldpayWpgRestClient") RestClient worldpayWpgRestClient,
            @Qualifier("checkoutComRestClient") RestClient checkoutComRestClient,
            @Qualifier("omiseRestClient") RestClient omiseRestClient,
            @Qualifier("stripeRestClient") RestClient stripeRestClient,
            NaverPayProperties naverPayProperties,
            NaverPayPaymentClient naverPayPaymentClientBean,
            NaverPayRecurrentClient naverPayRecurrentClientBean,
            PayPalProperties payPalProperties,
            PayPalAuthClient payPalAuthClientBean,
            PayPalOrderClient payPalOrderClientBean,
            PayPalPaymentClient payPalPaymentClientBean,
            PayPalVaultClient payPalVaultClientBean,
            WorldpayAccessProperties worldpayAccessProperties,
            WorldpayAccessPaymentClient worldpayAccessPaymentClientBean,
            WorldpayAccessManagementClient worldpayAccessManagementClientBean,
            WorldpayWpgProperties worldpayWpgProperties,
            WorldpayWpgPaymentClient worldpayWpgPaymentClientBean,
            WorldpayWpgModificationClient worldpayWpgModificationClientBean,
            CheckoutComProperties checkoutComProperties,
            CheckoutComSessionClient checkoutComSessionClientBean,
            CheckoutComPaymentClient checkoutComPaymentClientBean
    ) {
        this.objectMapper = objectMapper;
        this.wireLogCapture = wireLogCapture;
        this.mockWireRegistry = mockWireRegistry;
        this.tossPaymentsRestClient = tossPaymentsRestClient;
        this.naverPayRestClient = naverPayRestClient;
        this.payPalRestClient = payPalRestClient;
        this.worldpayAccessRestClient = worldpayAccessRestClient;
        this.worldpayWpgRestClient = worldpayWpgRestClient;
        this.checkoutComRestClient = checkoutComRestClient;
        this.omiseRestClient = omiseRestClient;
        this.stripeRestClient = stripeRestClient;
        this.naverPayProperties = naverPayProperties;
        this.naverPayPaymentClientBean = naverPayPaymentClientBean;
        this.naverPayRecurrentClientBean = naverPayRecurrentClientBean;
        this.payPalProperties = payPalProperties;
        this.payPalAuthClientBean = payPalAuthClientBean;
        this.payPalOrderClientBean = payPalOrderClientBean;
        this.payPalPaymentClientBean = payPalPaymentClientBean;
        this.payPalVaultClientBean = payPalVaultClientBean;
        this.worldpayAccessProperties = worldpayAccessProperties;
        this.worldpayAccessPaymentClientBean = worldpayAccessPaymentClientBean;
        this.worldpayAccessManagementClientBean = worldpayAccessManagementClientBean;
        this.worldpayWpgProperties = worldpayWpgProperties;
        this.worldpayWpgPaymentClientBean = worldpayWpgPaymentClientBean;
        this.worldpayWpgModificationClientBean = worldpayWpgModificationClientBean;
        this.checkoutComProperties = checkoutComProperties;
        this.checkoutComSessionClientBean = checkoutComSessionClientBean;
        this.checkoutComPaymentClientBean = checkoutComPaymentClientBean;
    }

    public PlaygroundExecuteResult execute(PlaygroundExecuteCommand cmd, int localPort) {
        boolean mockMode = !"LIVE".equalsIgnoreCase(cmd.targetMode());
        String modeLabel = mockMode ? "MOCK" : "LIVE";
        String traceId = UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        String outcome = StringUtils.hasText(cmd.simulateOutcome()) ? cmd.simulateOutcome() : "SUCCESS";
        String traceSlot = ("ERROR_4XX".equals(outcome) || "ERROR_5XX".equals(outcome))
                ? traceId + "__" + outcome
                : traceId;

        long startNanos = System.nanoTime();
        String resolvedEnv = mockMode ? "MOCK" : "SANDBOX";
        String effectiveBaseUrl = "";
        wireLogCapture.start();

        try {
            if (!StringUtils.hasText(cmd.pgId()) || !StringUtils.hasText(cmd.apiId())) {
                throw new IllegalArgumentException("pgId와 apiId는 필수입니다.");
            }
            ResolvedTarget target = resolveTargetEndpoint(cmd, localPort, traceSlot);
            resolvedEnv = target.resolvedEnvironment();
            effectiveBaseUrl = target.effectiveBaseUrl();
            Object sdkResponse = dispatch(cmd, target);
            long durationMs = (System.nanoTime() - startNanos) / 1_000_000L;
            List<String> logs = wireLogCapture.finish();
            CapturedWire capturedWire = mockMode ? mockWireRegistry.consume(traceId) : null;
            String rawResponseXml = WpgPlaygroundXmlCodec.extractMaskedResponseXml(cmd.pgId(), capturedWire, logs);

            JsonNode responseNode = objectMapper.valueToTree(sdkResponse);
            return new PlaygroundExecuteResult(
                    "SUCCESS",
                    200,
                    durationMs,
                    modeLabel,
                    resolvedEnv,
                    effectiveBaseUrl,
                    sdkResponse.getClass().getSimpleName(),
                    "SDK 1:1 호출 및 응답 DTO 역직렬화 성공",
                    responseNode,
                    rawResponseXml,
                    sdkResponse.toString(),
                    null,
                    logs,
                    capturedWire
            );
        } catch (ExternalApiException apiEx) {
            long durationMs = (System.nanoTime() - startNanos) / 1_000_000L;
            List<String> logs = wireLogCapture.finish();
            CapturedWire capturedWire = mockMode ? mockWireRegistry.consume(traceId) : null;
            String rawResponseXml = WpgPlaygroundXmlCodec.extractMaskedResponseXml(cmd.pgId(), capturedWire, logs);
            Map<String, Object> details = extractApiExceptionDetails(apiEx);
            return new PlaygroundExecuteResult(
                    "PG_API_ERROR",
                    apiEx.getHttpStatus().value(),
                    durationMs,
                    modeLabel,
                    resolvedEnv,
                    effectiveBaseUrl,
                    apiEx.getClass().getSimpleName(),
                    apiEx.getMessage(),
                    objectMapper.valueToTree(details),
                    rawResponseXml,
                    apiEx.toString(),
                    details,
                    logs,
                    capturedWire
            );
        } catch (ExternalTransportException transportEx) {
            long durationMs = (System.nanoTime() - startNanos) / 1_000_000L;
            List<String> logs = wireLogCapture.finish();
            CapturedWire capturedWire = mockMode ? mockWireRegistry.consume(traceId) : null;
            String rawResponseXml = WpgPlaygroundXmlCodec.extractMaskedResponseXml(cmd.pgId(), capturedWire, logs);
            Map<String, Object> details = new LinkedHashMap<>();
            details.put("exceptionType", transportEx.getClass().getSimpleName());
            details.put("operation", transportEx.getOperation());
            details.put("message", transportEx.getMessage());
            details.put("causeAttached", transportEx.getCause() != null);
            details.put("reconciliationGuidance", "타임아웃·전송 장애 시 즉시 실패 확정하지 않고 미확정(UNKNOWN) 적재 후 조회 API로 대사");
            return new PlaygroundExecuteResult(
                    "TRANSPORT_ERROR",
                    504,
                    durationMs,
                    modeLabel,
                    resolvedEnv,
                    effectiveBaseUrl,
                    transportEx.getClass().getSimpleName(),
                    transportEx.getMessage(),
                    objectMapper.valueToTree(details),
                    rawResponseXml,
                    transportEx.toString(),
                    details,
                    logs,
                    capturedWire
            );
        } catch (Exception ex) {
            long durationMs = (System.nanoTime() - startNanos) / 1_000_000L;
            List<String> logs = wireLogCapture.finish();
            CapturedWire capturedWire = mockMode ? mockWireRegistry.consume(traceId) : null;
            String rawResponseXml = WpgPlaygroundXmlCodec.extractMaskedResponseXml(cmd.pgId(), capturedWire, logs);
            Throwable root = unwrapValidationException(ex);
            Map<String, Object> details = new LinkedHashMap<>();
            details.put("exceptionType", root.getClass().getSimpleName());
            details.put("message", root.getMessage());
            details.put("stage", "HTTP 호출 전 SDK Fail-Fast / DTO 역직렬화 검증");
            return new PlaygroundExecuteResult(
                    "VALIDATION_ERROR",
                    400,
                    durationMs,
                    modeLabel,
                    resolvedEnv,
                    effectiveBaseUrl,
                    root.getClass().getSimpleName(),
                    root.getMessage(),
                    objectMapper.valueToTree(details),
                    rawResponseXml,
                    root.toString(),
                    details,
                    logs,
                    capturedWire
            );
        }
    }

    public ResolvedTarget resolveTargetEndpoint(PlaygroundExecuteCommand cmd, int localPort, String traceSlot) {
        boolean mockMode = !"LIVE".equalsIgnoreCase(cmd.targetMode());
        if (mockMode) {
            String mockUrl = "http://127.0.0.1:" + localPort + "/mock-pg/" + traceSlot + "/" + cmd.pgId();
            return new ResolvedTarget(true, "MOCK", EndpointEnvironment.SANDBOX, false, null, mockUrl);
        }

        String envInput = StringUtils.hasText(cmd.endpointEnvironment())
                ? cmd.endpointEnvironment().trim().toUpperCase(Locale.ROOT)
                : "";
        boolean explicitCustom = "CUSTOM".equals(envInput)
                || (envInput.isEmpty() && StringUtils.hasText(cmd.baseUrlOverride()));

        if (explicitCustom) {
            if (!StringUtils.hasText(cmd.baseUrlOverride())) {
                throw new IllegalArgumentException("직접 입력(CUSTOM) 환경에서는 https:// Base URL을 입력해야 합니다.");
            }
            String customUrl = requireHttpsUrl(RestClientOptions.validateBaseUrl(cmd.baseUrlOverride().trim()));
            return new ResolvedTarget(false, "CUSTOM", EndpointEnvironment.SANDBOX, true, null, customUrl);
        }

        return switch (cmd.pgId()) {
            case "naverpay" -> {
                EndpointEnvironment sdkEnv = parseSdkEnvironment(envInput);
                String url = requireHttpsUrl(naverPayProperties.resolveBaseUrl(sdkEnv));
                String partner = StringUtils.hasText(cmd.subdomainPrefix())
                        ? cmd.subdomainPrefix().trim()
                        : null;
                yield new ResolvedTarget(false, sdkEnv.name(), sdkEnv, false, partner, url);
            }
            case "paypal" -> {
                EndpointEnvironment sdkEnv = parseSdkEnvironment(envInput);
                String url = requireHttpsUrl(payPalProperties.resolveBaseUrl(sdkEnv));
                yield new ResolvedTarget(false, sdkEnv.name(), sdkEnv, false, null, url);
            }
            case "worldpayaccess" -> {
                EndpointEnvironment sdkEnv = parseSdkEnvironment(envInput);
                String url = requireHttpsUrl(worldpayAccessProperties.resolveBaseUrl(sdkEnv));
                yield new ResolvedTarget(false, sdkEnv.name(), sdkEnv, false, null, url);
            }
            case "worldpaywpg" -> {
                EndpointEnvironment sdkEnv = parseSdkEnvironment(envInput);
                String url = requireHttpsUrl(worldpayWpgProperties.resolveBaseUrl(sdkEnv));
                yield new ResolvedTarget(false, sdkEnv.name(), sdkEnv, false, null, url);
            }
            case "checkoutcom" -> {
                EndpointEnvironment sdkEnv = parseSdkEnvironment(envInput);
                if (StringUtils.hasText(cmd.subdomainPrefix())) {
                    String prefix = cmd.subdomainPrefix().trim();
                    String url = requireHttpsUrl(CheckoutComProperties.resolveSubdomainBaseUrl(prefix, sdkEnv));
                    yield new ResolvedTarget(false, sdkEnv.name(), sdkEnv, false, prefix, url);
                }
                String url = requireHttpsUrl(checkoutComProperties.resolveBaseUrl(sdkEnv));
                yield new ResolvedTarget(false, sdkEnv.name(), sdkEnv, false, null, url);
            }
            case "tosspayments", "omise", "stripe" -> {
                String defaultUrl = singleEndpointUrl(cmd.pgId());
                if (StringUtils.hasText(cmd.baseUrlOverride())
                        && !defaultUrl.equals(cmd.baseUrlOverride().trim())) {
                    String customUrl = requireHttpsUrl(RestClientOptions.validateBaseUrl(cmd.baseUrlOverride().trim()));
                    yield new ResolvedTarget(false, "CUSTOM", EndpointEnvironment.LIVE, true, null, customUrl);
                }
                yield new ResolvedTarget(false, "SINGLE", EndpointEnvironment.LIVE, false, null, defaultUrl);
            }
            default -> throw new IllegalArgumentException("지원하지 않는 PG 식별자입니다: " + cmd.pgId());
        };
    }

    private static EndpointEnvironment parseSdkEnvironment(String envInput) {
        if (!StringUtils.hasText(envInput) || "SANDBOX".equals(envInput)) {
            return EndpointEnvironment.SANDBOX;
        }
        if ("LIVE".equals(envInput)) {
            return EndpointEnvironment.LIVE;
        }
        throw new IllegalArgumentException("지원하지 않는 endpointEnvironment 값입니다: " + envInput);
    }

    private static String requireHttpsUrl(String url) {
        if (!url.toLowerCase(Locale.ROOT).startsWith("https://")) {
            throw new IllegalArgumentException("실제 외부 PG 호출(LIVE) 모드에서는 https:// Base URL만 허용됩니다.");
        }
        return url;
    }

    private static String singleEndpointUrl(String pgId) {
        return switch (pgId) {
            case "tosspayments" -> TossPaymentsProperties.DEFAULT_BASE_URL;
            case "omise" -> OmiseProperties.DEFAULT_BASE_URL;
            case "stripe" -> StripeProperties.DEFAULT_BASE_URL;
            default -> throw new IllegalArgumentException("단일 엔드포인트 PG가 아닙니다: " + pgId);
        };
    }

    private Object dispatch(PlaygroundExecuteCommand cmd, ResolvedTarget target)
            throws JsonProcessingException {
        Map<String, String> params = (cmd.pathParams() != null) ? cmd.pathParams() : Map.of();
        AuthInput authInput = (cmd.auth() != null) ? cmd.auth() : new AuthInput("", "", "", "");
        String idem = cmd.idempotencyKey();
        String json = cmd.requestJson();

        return switch (cmd.pgId()) {
            case "tosspayments" -> dispatchTossPayments(cmd.apiId(), target.effectiveBaseUrl(), authInput, params, idem, json);
            case "naverpay" -> dispatchNaverPay(cmd.apiId(), target, authInput, params, idem, json);
            case "paypal" -> dispatchPayPal(cmd.apiId(), target, authInput, params, idem, json);
            case "worldpayaccess" -> dispatchWorldpayAccess(cmd.apiId(), target, authInput, params, json);
            case "worldpaywpg" -> dispatchWorldpayWpg(cmd.apiId(), target, authInput, idem, cmd.extraParam(), json);
            case "checkoutcom" -> dispatchCheckoutCom(cmd.apiId(), target, authInput, params, idem, json);
            case "omise" -> dispatchOmise(cmd.apiId(), target.effectiveBaseUrl(), authInput, params, json);
            case "stripe" -> dispatchStripe(cmd.apiId(), target.effectiveBaseUrl(), authInput, params, idem, json);
            default -> throw new IllegalArgumentException("지원하지 않는 PG 식별자입니다: " + cmd.pgId());
        };
    }

    private Object dispatchPayPal(
            String apiId,
            ResolvedTarget target,
            AuthInput authInput,
            Map<String, String> params,
            String idem,
            String json
    ) throws JsonProcessingException {
        PayPalAuthClient authClient;
        PayPalOrderClient orderClient;
        PayPalPaymentClient paymentClient;
        PayPalVaultClient vaultClient;
        if (target.mockMode()) {
            String mockUrl = target.effectiveBaseUrl();
            RestClient rc = payPalRestClient.mutate().baseUrl(mockUrl).build();
            PayPalProperties props = new PayPalProperties(
                    mockUrl,
                    mockUrl,
                    EndpointEnvironment.LIVE,
                    payPalProperties.preferRepresentation(),
                    payPalProperties.connectTimeout(),
                    payPalProperties.readTimeout()
            );
            authClient = new PayPalAuthClient(rc, props, objectMapper);
            orderClient = new PayPalOrderClient(rc, props, objectMapper);
            paymentClient = new PayPalPaymentClient(rc, props, objectMapper);
            vaultClient = new PayPalVaultClient(rc, props, objectMapper);
        } else if (target.customUrlOverride()) {
            authClient = payPalAuthClientBean.withBaseUrl(target.effectiveBaseUrl());
            orderClient = payPalOrderClientBean.withBaseUrl(target.effectiveBaseUrl());
            paymentClient = payPalPaymentClientBean.withBaseUrl(target.effectiveBaseUrl());
            vaultClient = payPalVaultClientBean.withBaseUrl(target.effectiveBaseUrl());
        } else {
            authClient = payPalAuthClientBean.forEnvironment(target.sdkEnvironment());
            orderClient = payPalOrderClientBean.forEnvironment(target.sdkEnvironment());
            paymentClient = payPalPaymentClientBean.forEnvironment(target.sdkEnvironment());
            vaultClient = payPalVaultClientBean.forEnvironment(target.sdkEnvironment());
        }

        if ("paypal.issueToken".equals(apiId)) {
            BasicAuth basicAuth = PayPalAuth.clientCredentials(
                    defaultIfBlank(authInput.username(), "AePayPalMockClientId2026"),
                    defaultIfBlank(authInput.password(), "EPayPalMockClientSecret2026")
            );
            return authClient.issueToken(basicAuth, parseBody(json, PayPalOAuthTokenRequest.class));
        }

        HttpAuth bearerAuth = PayPalAuth.bearerWithContext(
                defaultIfBlank(authInput.bearerToken(), "A21AA_MOCK_PAYPAL_SERVER_ACCESS_TOKEN_2026"),
                authInput.extraHeaderValue(),
                null,
                null
        );

        return switch (apiId) {
            case "paypal.createOrder" ->
                    orderClient.createOrder(bearerAuth, parseBody(json, PayPalOrderCreateRequest.class), idem);
            case "paypal.getOrder" ->
                    orderClient.getOrder(bearerAuth, params.get("orderId"));
            case "paypal.updateOrder" -> {
                orderClient.updateOrder(bearerAuth, params.get("orderId"), parseBody(json, PayPalOrderUpdateRequest.class));
                yield Map.of("httpStatus", 204, "status", "NO_CONTENT", "operation", apiId);
            }
            case "paypal.authorizeOrder" ->
                    orderClient.authorizeOrder(
                            bearerAuth, params.get("orderId"), parseOptionalBody(json, PayPalOrderActionRequest.class), idem);
            case "paypal.captureOrder" ->
                    orderClient.captureOrder(
                            bearerAuth, params.get("orderId"), parseOptionalBody(json, PayPalOrderActionRequest.class), idem);
            case "paypal.getAuthorization" ->
                    paymentClient.getAuthorization(bearerAuth, params.get("authorizationId"));
            case "paypal.captureAuthorization" ->
                    paymentClient.captureAuthorization(
                            bearerAuth,
                            params.get("authorizationId"),
                            parseOptionalBody(json, PayPalAuthorizationCaptureRequest.class),
                            idem
                    );
            case "paypal.reauthorizeAuthorization" ->
                    paymentClient.reauthorizeAuthorization(
                            bearerAuth,
                            params.get("authorizationId"),
                            parseOptionalBody(json, PayPalReauthorizeRequest.class),
                            idem
                    );
            case "paypal.voidAuthorization" -> {
                paymentClient.voidAuthorization(bearerAuth, params.get("authorizationId"), idem);
                yield Map.of("httpStatus", 204, "status", "NO_CONTENT", "operation", apiId);
            }
            case "paypal.getCapture" ->
                    paymentClient.getCapture(bearerAuth, params.get("captureId"));
            case "paypal.refundCapture" ->
                    paymentClient.refundCapture(
                            bearerAuth,
                            params.get("captureId"),
                            parseOptionalBody(json, PayPalRefundRequest.class),
                            idem
                    );
            case "paypal.getRefund" ->
                    paymentClient.getRefund(bearerAuth, params.get("refundId"));
            case "paypal.createSetupToken" ->
                    vaultClient.createSetupToken(bearerAuth, parseBody(json, PayPalSetupTokenCreateRequest.class), idem);
            case "paypal.getSetupToken" ->
                    vaultClient.getSetupToken(bearerAuth, params.get("setupTokenId"));
            case "paypal.createPaymentToken" ->
                    vaultClient.createPaymentToken(bearerAuth, parseBody(json, PayPalPaymentTokenCreateRequest.class), idem);
            case "paypal.getPaymentToken" ->
                    vaultClient.getPaymentToken(bearerAuth, params.get("paymentTokenId"));
            case "paypal.listCustomerPaymentTokens" ->
                    vaultClient.listCustomerPaymentTokens(bearerAuth, params.get("customerId"));
            case "paypal.deletePaymentToken" -> {
                vaultClient.deletePaymentToken(bearerAuth, params.get("paymentTokenId"));
                yield Map.of("httpStatus", 204, "status", "NO_CONTENT", "operation", apiId);
            }
            default -> throw new IllegalArgumentException("알 수 없는 PayPal API: " + apiId);
        };
    }

    private Object dispatchNaverPay(
            String apiId,
            ResolvedTarget target,
            AuthInput authInput,
            Map<String, String> params,
            String idem,
            String json
    ) throws JsonProcessingException {
        NaverPayPaymentClient paymentClient;
        NaverPayRecurrentClient recurrentClient;
        if (target.mockMode()) {
            String mockUrl = target.effectiveBaseUrl();
            RestClient rc = naverPayRestClient.mutate().baseUrl(mockUrl).build();
            NaverPayProperties props = new NaverPayProperties(
                    mockUrl,
                    mockUrl,
                    EndpointEnvironment.LIVE,
                    naverPayProperties.partnerPrefix(),
                    naverPayProperties.connectTimeout(),
                    naverPayProperties.readTimeout()
            );
            paymentClient = new NaverPayPaymentClient(rc, props, objectMapper);
            recurrentClient = new NaverPayRecurrentClient(rc, props, objectMapper);
        } else if (target.customUrlOverride()) {
            paymentClient = naverPayPaymentClientBean.withBaseUrl(target.effectiveBaseUrl());
            recurrentClient = naverPayRecurrentClientBean.withBaseUrl(target.effectiveBaseUrl());
        } else if (StringUtils.hasText(target.subdomainPrefix())) {
            paymentClient = naverPayPaymentClientBean.forPartner(target.subdomainPrefix(), target.sdkEnvironment());
            recurrentClient = naverPayRecurrentClientBean.forPartner(target.subdomainPrefix(), target.sdkEnvironment());
        } else {
            paymentClient = naverPayPaymentClientBean.forEnvironment(target.sdkEnvironment());
            recurrentClient = naverPayRecurrentClientBean.forEnvironment(target.sdkEnvironment());
        }

        HttpAuth auth = NaverPayAuth.of(
                defaultIfBlank(authInput.username(), "npay_mock_client_id_01"),
                defaultIfBlank(authInput.password(), "npay_mock_client_secret_01"),
                authInput.extraHeaderValue()
        );

        return switch (apiId) {
            case "naverpay.reservePayment" ->
                    paymentClient.reservePayment(auth, parseBody(json, NaverPayReserveRequest.class), idem);
            case "naverpay.applyPayment" ->
                    paymentClient.applyPayment(auth, parseBody(json, NaverPayApplyRequest.class), idem);
            case "naverpay.cancelPayment" ->
                    paymentClient.cancelPayment(auth, parseBody(json, NaverPayCancelRequest.class), idem);
            case "naverpay.getPaymentHistoryById" ->
                    paymentClient.getPaymentHistoryById(
                            auth, params.get("paymentId"), parseBody(json, NaverPayHistoryQueryRequest.class));
            case "naverpay.listPaymentHistory" ->
                    paymentClient.listPaymentHistory(auth, parseBody(json, NaverPayHistoryQueryRequest.class));
            case "naverpay.getCashReceiptAmount" ->
                    paymentClient.getCashReceiptAmount(auth, parseBody(json, NaverPayCashReceiptRequest.class));
            case "naverpay.confirmPurchase" ->
                    paymentClient.confirmPurchase(auth, parseBody(json, NaverPayPurchaseConfirmRequest.class), idem);
            case "naverpay.reserveRegistration" ->
                    recurrentClient.reserveRegistration(
                            auth, parseBody(json, NaverPayRecurrentRegistReserveRequest.class), idem);
            case "naverpay.approveRegistration" ->
                    recurrentClient.approveRegistration(
                            auth, parseBody(json, NaverPayRecurrentRegistApprovalRequest.class), idem);
            case "naverpay.expireRegistration" ->
                    recurrentClient.expireRegistration(
                            auth, parseBody(json, NaverPayRecurrentExpireRequest.class), idem);
            case "naverpay.listRegistrations" ->
                    recurrentClient.listRegistrations(auth, parseBody(json, NaverPayRecurrentListRequest.class));
            case "naverpay.reserveRecurrentPayment" ->
                    recurrentClient.reserveRecurrentPayment(
                            auth, parseBody(json, NaverPayRecurrentPayReserveRequest.class), idem);
            case "naverpay.approveRecurrentPayment" ->
                    recurrentClient.approveRecurrentPayment(
                            auth, parseBody(json, NaverPayRecurrentPayApprovalRequest.class), idem);
            default -> throw new IllegalArgumentException("알 수 없는 Naver Pay API: " + apiId);
        };
    }

    private Object dispatchTossPayments(
            String apiId,
            String baseUrl,
            AuthInput authInput,
            Map<String, String> params,
            String idem,
            String json
    ) throws JsonProcessingException {
        RestClient rc = tossPaymentsRestClient.mutate().baseUrl(baseUrl).build();
        TossPaymentsPaymentClient paymentClient = new TossPaymentsPaymentClient(rc, objectMapper);
        TossPaymentsBillingClient billingClient = new TossPaymentsBillingClient(rc, objectMapper);
        BasicAuth auth = BasicAuth.of(defaultIfBlank(authInput.username(), "test_gsk_docs_mockTossKey2026"));

        return switch (apiId) {
            case "tosspayments.confirm" ->
                    paymentClient.confirm(auth, parseBody(json, TossPaymentsConfirmRequest.class), idem);
            case "tosspayments.cancel" ->
                    paymentClient.cancel(auth, params.get("paymentKey"), parseBody(json, TossPaymentsCancelRequest.class), idem);
            case "tosspayments.getByPaymentKey" ->
                    paymentClient.getPaymentByPaymentKey(auth, params.get("paymentKey"));
            case "tosspayments.getByOrderId" ->
                    paymentClient.getPaymentByOrderId(auth, params.get("orderId"));
            case "tosspayments.issueBillingKey" ->
                    billingClient.issueBillingKey(auth, parseBody(json, TossPaymentsBillingIssueRequest.class), idem);
            case "tosspayments.chargeBilling" ->
                    billingClient.chargeBilling(auth, params.get("billingKey"), parseBody(json, TossPaymentsBillingChargeRequest.class), idem);
            case "tosspayments.deleteBillingKey" ->
                    billingClient.deleteBillingKey(auth, params.get("billingKey"));
            default -> throw new IllegalArgumentException("알 수 없는 TossPayments API: " + apiId);
        };
    }

    private Object dispatchWorldpayAccess(
            String apiId,
            ResolvedTarget target,
            AuthInput authInput,
            Map<String, String> params,
            String json
    ) throws JsonProcessingException {
        WorldpayAccessPaymentClient paymentClient;
        WorldpayAccessManagementClient mgmtClient;
        if (target.mockMode()) {
            String mockUrl = target.effectiveBaseUrl();
            RestClient rc = worldpayAccessRestClient.mutate().baseUrl(mockUrl).build();
            WorldpayAccessProperties props = new WorldpayAccessProperties(
                    mockUrl,
                    mockUrl,
                    EndpointEnvironment.LIVE,
                    worldpayAccessProperties.apiVersion(),
                    worldpayAccessProperties.connectTimeout(),
                    worldpayAccessProperties.readTimeout()
            );
            paymentClient = new WorldpayAccessPaymentClient(rc, props, objectMapper);
            mgmtClient = new WorldpayAccessManagementClient(rc, props, objectMapper);
        } else if (target.customUrlOverride()) {
            paymentClient = worldpayAccessPaymentClientBean.withBaseUrl(target.effectiveBaseUrl());
            mgmtClient = worldpayAccessManagementClientBean.forEnvironment(target.sdkEnvironment());
        } else {
            paymentClient = worldpayAccessPaymentClientBean.forEnvironment(target.sdkEnvironment());
            mgmtClient = worldpayAccessManagementClientBean.forEnvironment(target.sdkEnvironment());
        }

        boolean mockMode = target.mockMode();
        String baseUrl = target.effectiveBaseUrl();
        BasicAuth auth = BasicAuth.of(
                defaultIfBlank(authInput.username(), "wp_access_entity_user"),
                defaultIfBlank(authInput.password(), "wp_access_mock_pwd")
        );

        return switch (apiId) {
            case "worldpayaccess.createPayment" ->
                    paymentClient.createPayment(auth, parseBody(json, WorldpayAccessPaymentRequest.class));
            case "worldpayaccess.supply3dsDeviceData" ->
                    paymentClient.supply3dsDeviceData(
                            auth,
                            adaptActionHref(params.get("supply3dsDeviceDataHref"), mockMode, baseUrl),
                            parseBody(json, WorldpayAccessThreeDsDeviceDataRequest.class)
                    );
            case "worldpayaccess.complete3dsChallenge" ->
                    paymentClient.complete3dsChallenge(
                            auth,
                            adaptActionHref(params.get("complete3dsChallengeHref"), mockMode, baseUrl)
                    );
            case "worldpayaccess.queryPayment" ->
                    mgmtClient.queryPayment(auth, adaptActionHref(params.get("selfHref"), mockMode, baseUrl));
            case "worldpayaccess.settle" ->
                    mgmtClient.settle(auth, adaptActionHref(params.get("settleHref"), mockMode, baseUrl));
            case "worldpayaccess.partialSettle" ->
                    mgmtClient.partialSettle(
                            auth,
                            adaptActionHref(params.get("partialSettleHref"), mockMode, baseUrl),
                            parseBody(json, WorldpayAccessPartialSettleRequest.class)
                    );
            case "worldpayaccess.cancel" -> {
                String href = adaptActionHref(params.get("cancelHref"), mockMode, baseUrl);
                if (!StringUtils.hasText(json)) {
                    yield mgmtClient.cancel(auth, href);
                }
                yield mgmtClient.cancel(auth, href, parseBody(json, WorldpayAccessCancelRequest.class));
            }
            case "worldpayaccess.partialCancel" ->
                    mgmtClient.partialCancel(
                            auth,
                            adaptActionHref(params.get("partialCancelHref"), mockMode, baseUrl),
                            parseBody(json, WorldpayAccessPartialCancelRequest.class)
                    );
            case "worldpayaccess.refund" ->
                    mgmtClient.refund(auth, adaptActionHref(params.get("refundHref"), mockMode, baseUrl));
            case "worldpayaccess.partialRefund" ->
                    mgmtClient.partialRefund(
                            auth,
                            adaptActionHref(params.get("partialRefundHref"), mockMode, baseUrl),
                            parseBody(json, WorldpayAccessPartialRefundRequest.class)
                    );
            case "worldpayaccess.reverse" ->
                    mgmtClient.reverse(auth, adaptActionHref(params.get("reverseHref"), mockMode, baseUrl));
            case "worldpayaccess.incrementalAuthorize" ->
                    mgmtClient.incrementalAuthorize(
                            auth,
                            adaptActionHref(params.get("incrementalAuthHref"), mockMode, baseUrl),
                            parseBody(json, WorldpayAccessIncrementalAuthRequest.class)
                    );
            default -> throw new IllegalArgumentException("알 수 없는 Worldpay Access API: " + apiId);
        };
    }

    private static String adaptActionHref(String rawHref, boolean mockMode, String mockBaseUrl) {
        if (!mockMode || !StringUtils.hasText(rawHref)) {
            return rawHref;
        }
        String trimmed = rawHref.trim();
        if (trimmed.startsWith("https://try.access.worldpay.com/")) {
            return mockBaseUrl + trimmed.substring("https://try.access.worldpay.com".length());
        }
        if (trimmed.startsWith("https://access.worldpay.com/")) {
            return mockBaseUrl + trimmed.substring("https://access.worldpay.com".length());
        }
        if (trimmed.startsWith("/api/")) {
            return mockBaseUrl + trimmed;
        }
        return rawHref;
    }

    private Object dispatchWorldpayWpg(
            String apiId,
            ResolvedTarget target,
            AuthInput authInput,
            String idem,
            String extraParam,
            String json
    ) throws JsonProcessingException {
        WorldpayWpgPaymentClient paymentClient;
        WorldpayWpgModificationClient modClient;
        if (target.mockMode()) {
            RestClient rc = worldpayWpgRestClient.mutate().baseUrl(target.effectiveBaseUrl()).build();
            paymentClient = new WorldpayWpgPaymentClient(rc);
            modClient = new WorldpayWpgModificationClient(rc);
        } else if (target.customUrlOverride()) {
            paymentClient = worldpayWpgPaymentClientBean.withBaseUrl(target.effectiveBaseUrl());
            modClient = worldpayWpgModificationClientBean.withBaseUrl(target.effectiveBaseUrl());
        } else {
            paymentClient = worldpayWpgPaymentClientBean.forEnvironment(target.sdkEnvironment());
            modClient = worldpayWpgModificationClientBean.forEnvironment(target.sdkEnvironment());
        }

        BasicAuth auth = BasicAuth.of(
                defaultIfBlank(authInput.username(), "WPG_XML_MERCHANT_USER"),
                defaultIfBlank(authInput.password(), "wpg_xml_mock_pwd")
        );

        boolean xmlInput = WpgPlaygroundXmlCodec.looksLikeXml(json);
        return switch (apiId) {
            case "worldpaywpg.authorize" -> {
                WorldpayWpgPaymentRequest req = xmlInput
                        ? WpgPlaygroundXmlCodec.parseAuthorizeXml(json)
                        : parseBody(json, WorldpayWpgPaymentRequest.class);
                yield paymentClient.authorize(auth, req, idem);
            }
            case "worldpaywpg.completeThreeDs" -> {
                WorldpayWpgThreeDsCompleteRequest req = xmlInput
                        ? WpgPlaygroundXmlCodec.parseThreeDsCompleteXml(json)
                        : parseBody(json, WorldpayWpgThreeDsCompleteRequest.class);
                yield paymentClient.completeThreeDs(auth, req, extraParam);
            }
            case "worldpaywpg.capture" -> {
                WorldpayWpgCaptureRequest req = xmlInput
                        ? WpgPlaygroundXmlCodec.parseCaptureXml(json)
                        : parseBody(json, WorldpayWpgCaptureRequest.class);
                yield modClient.capture(auth, req);
            }
            case "worldpaywpg.cancel" -> {
                WorldpayWpgCancelRequest req = xmlInput
                        ? WpgPlaygroundXmlCodec.parseCancelXml(json)
                        : parseBody(json, WorldpayWpgCancelRequest.class);
                yield modClient.cancel(auth, req);
            }
            case "worldpaywpg.refund" -> {
                WorldpayWpgRefundRequest req = xmlInput
                        ? WpgPlaygroundXmlCodec.parseRefundXml(json)
                        : parseBody(json, WorldpayWpgRefundRequest.class);
                yield modClient.refund(auth, req);
            }
            case "worldpaywpg.cancelOrRefund" -> {
                WorldpayWpgCancelOrRefundRequest req = xmlInput
                        ? WpgPlaygroundXmlCodec.parseCancelOrRefundXml(json)
                        : parseBody(json, WorldpayWpgCancelOrRefundRequest.class);
                yield modClient.cancelOrRefund(auth, req);
            }
            case "worldpaywpg.inquireOrder" -> {
                WorldpayWpgOrderInquiryRequest req = xmlInput
                        ? WpgPlaygroundXmlCodec.parseOrderInquiryXml(json)
                        : parseBody(json, WorldpayWpgOrderInquiryRequest.class);
                yield modClient.inquireOrder(auth, req);
            }
            default -> throw new IllegalArgumentException("알 수 없는 Worldpay WPG API: " + apiId);
        };
    }

    private Object dispatchCheckoutCom(
            String apiId,
            ResolvedTarget target,
            AuthInput authInput,
            Map<String, String> params,
            String idem,
            String json
    ) throws JsonProcessingException {
        CheckoutComSessionClient sessionClient;
        CheckoutComPaymentClient paymentClient;
        if (target.mockMode()) {
            String mockUrl = target.effectiveBaseUrl();
            RestClient rc = checkoutComRestClient.mutate().baseUrl(mockUrl).build();
            CheckoutComProperties props = new CheckoutComProperties(
                    mockUrl,
                    mockUrl,
                    EndpointEnvironment.LIVE,
                    checkoutComProperties.connectTimeout(),
                    checkoutComProperties.readTimeout()
            );
            sessionClient = new CheckoutComSessionClient(rc, props, objectMapper);
            paymentClient = new CheckoutComPaymentClient(rc, props, objectMapper);
        } else if (target.customUrlOverride()) {
            sessionClient = checkoutComSessionClientBean.withBaseUrl(target.effectiveBaseUrl());
            paymentClient = checkoutComPaymentClientBean.withBaseUrl(target.effectiveBaseUrl());
        } else if (StringUtils.hasText(target.subdomainPrefix())) {
            sessionClient = checkoutComSessionClientBean.forSubdomain(target.subdomainPrefix(), target.sdkEnvironment());
            paymentClient = checkoutComPaymentClientBean.forSubdomain(target.subdomainPrefix(), target.sdkEnvironment());
        } else {
            sessionClient = checkoutComSessionClientBean.forEnvironment(target.sdkEnvironment());
            paymentClient = checkoutComPaymentClientBean.forEnvironment(target.sdkEnvironment());
        }

        BearerAuth auth = BearerAuth.of(defaultIfBlank(authInput.bearerToken(), "cko_sbox_secret_mockToken2026"));

        return switch (apiId) {
            case "checkoutcom.createSession" ->
                    sessionClient.createSession(auth, parseBody(json, CheckoutComSessionCreateRequest.class), idem);
            case "checkoutcom.submitSession" ->
                    sessionClient.submitSession(auth, params.get("sessionId"), parseBody(json, CheckoutComSessionSubmitRequest.class), idem);
            case "checkoutcom.completeSession" ->
                    sessionClient.completeSession(auth, parseBody(json, CheckoutComSessionCompleteRequest.class), idem);
            case "checkoutcom.requestPayment" ->
                    paymentClient.requestPayment(auth, parseBody(json, CheckoutComPaymentRequest.class), idem);
            case "checkoutcom.getPayment" ->
                    paymentClient.getPayment(auth, params.get("paymentId"));
            case "checkoutcom.getPaymentActions" ->
                    paymentClient.getPaymentActions(auth, params.get("paymentId"));
            case "checkoutcom.capturePayment" ->
                    paymentClient.capturePayment(auth, params.get("paymentId"), parseBody(json, CheckoutComCaptureRequest.class), idem);
            case "checkoutcom.voidPayment" ->
                    paymentClient.voidPayment(auth, params.get("paymentId"), parseBody(json, CheckoutComVoidRequest.class), idem);
            case "checkoutcom.refundPayment" ->
                    paymentClient.refundPayment(auth, params.get("paymentId"), parseBody(json, CheckoutComRefundRequest.class), idem);
            default -> throw new IllegalArgumentException("알 수 없는 Checkout.com API: " + apiId);
        };
    }

    private Object dispatchOmise(
            String apiId,
            String baseUrl,
            AuthInput authInput,
            Map<String, String> params,
            String json
    ) throws JsonProcessingException {
        RestClient rc = omiseRestClient.mutate().baseUrl(baseUrl).build();
        OmiseChargeClient chargeClient = new OmiseChargeClient(rc, objectMapper);
        OmiseCustomerClient customerClient = new OmiseCustomerClient(rc, objectMapper);
        BasicAuth auth = BasicAuth.of(defaultIfBlank(authInput.username(), "skey_test_mockOmiseStore01"));

        return switch (apiId) {
            case "omise.createCharge" ->
                    chargeClient.createCharge(auth, parseBody(json, OmiseChargeCreateRequest.class));
            case "omise.getCharge" ->
                    chargeClient.getCharge(auth, params.get("chargeId"));
            case "omise.captureCharge" -> {
                if (!StringUtils.hasText(json)) {
                    yield chargeClient.captureCharge(auth, params.get("chargeId"));
                }
                yield chargeClient.captureCharge(auth, params.get("chargeId"), parseBody(json, OmiseChargeCaptureRequest.class));
            }
            case "omise.reverseCharge" ->
                    chargeClient.reverseCharge(auth, params.get("chargeId"));
            case "omise.createRefund" ->
                    chargeClient.createRefund(auth, params.get("chargeId"), parseBody(json, OmiseRefundCreateRequest.class));
            case "omise.getRefund" ->
                    chargeClient.getRefund(auth, params.get("chargeId"), params.get("refundId"));
            case "omise.createCustomer" ->
                    customerClient.createCustomer(auth, parseBody(json, OmiseCustomerCreateRequest.class));
            case "omise.getCustomer" ->
                    customerClient.getCustomer(auth, params.get("customerId"));
            case "omise.updateCustomer" ->
                    customerClient.updateCustomer(auth, params.get("customerId"), parseBody(json, OmiseCustomerUpdateRequest.class));
            case "omise.deleteCustomer" ->
                    customerClient.deleteCustomer(auth, params.get("customerId"));
            case "omise.getCard" ->
                    customerClient.getCard(auth, params.get("customerId"), params.get("cardId"));
            case "omise.updateCard" ->
                    customerClient.updateCard(auth, params.get("customerId"), params.get("cardId"), parseBody(json, OmiseCardUpdateRequest.class));
            case "omise.deleteCard" ->
                    customerClient.deleteCard(auth, params.get("customerId"), params.get("cardId"));
            default -> throw new IllegalArgumentException("알 수 없는 Omise API: " + apiId);
        };
    }

    private Object dispatchStripe(
            String apiId,
            String baseUrl,
            AuthInput authInput,
            Map<String, String> params,
            String idem,
            String json
    ) throws JsonProcessingException {
        RestClient rc = stripeRestClient.mutate().baseUrl(baseUrl).build();
        StripePaymentIntentClient intentClient = new StripePaymentIntentClient(rc, objectMapper);
        StripePaymentMethodClient pmClient = new StripePaymentMethodClient(rc, objectMapper);

        BearerAuth bearer = BearerAuth.of(defaultIfBlank(authInput.bearerToken(), "sk_" + "test_mockStripeStore01"));
        HttpAuth auth = StringUtils.hasText(authInput.extraHeaderValue())
                ? bearer.andThen(HeaderAuth.of("Stripe-Account", authInput.extraHeaderValue().trim()))
                : bearer;

        return switch (apiId) {
            case "stripe.createPaymentIntent" ->
                    intentClient.createPaymentIntent(auth, parseBody(json, StripePaymentIntentCreateRequest.class), idem);
            case "stripe.confirmPaymentIntent" ->
                    intentClient.confirmPaymentIntent(auth, params.get("paymentIntentId"), parseBody(json, StripePaymentIntentConfirmRequest.class), idem);
            case "stripe.capturePaymentIntent" ->
                    intentClient.capturePaymentIntent(auth, params.get("paymentIntentId"), parseBody(json, StripePaymentIntentCaptureRequest.class), idem);
            case "stripe.cancelPaymentIntent" ->
                    intentClient.cancelPaymentIntent(auth, params.get("paymentIntentId"), parseBody(json, StripePaymentIntentCancelRequest.class), idem);
            case "stripe.getPaymentIntent" ->
                    intentClient.getPaymentIntent(auth, params.get("paymentIntentId"));
            case "stripe.createRefund" ->
                    intentClient.createRefund(auth, parseBody(json, StripeRefundCreateRequest.class), idem);
            case "stripe.getRefund" ->
                    intentClient.getRefund(auth, params.get("refundId"));
            case "stripe.createSetupIntent" ->
                    pmClient.createSetupIntent(auth, parseBody(json, StripeSetupIntentCreateRequest.class), idem);
            case "stripe.getSetupIntent" ->
                    pmClient.getSetupIntent(auth, params.get("setupIntentId"));
            case "stripe.createCustomer" ->
                    pmClient.createCustomer(auth, parseBody(json, StripeCustomerCreateRequest.class), idem);
            case "stripe.getCustomer" ->
                    pmClient.getCustomer(auth, params.get("customerId"));
            case "stripe.getPaymentMethod" ->
                    pmClient.getPaymentMethod(auth, params.get("paymentMethodId"));
            case "stripe.attachPaymentMethod" ->
                    pmClient.attachPaymentMethod(auth, params.get("paymentMethodId"), parseBody(json, StripePaymentMethodAttachRequest.class), idem);
            case "stripe.detachPaymentMethod" ->
                    pmClient.detachPaymentMethod(auth, params.get("paymentMethodId"), idem);
            default -> throw new IllegalArgumentException("알 수 없는 Stripe API: " + apiId);
        };
    }

    private <T> T parseBody(String json, Class<T> dtoType) throws JsonProcessingException {
        if (!StringUtils.hasText(json)) {
            throw new IllegalArgumentException(dtoType.getSimpleName() + " 요청 JSON 페이로드가 비어 있습니다.");
        }
        return objectMapper.readValue(json, dtoType);
    }

    private <T> T parseOptionalBody(String json, Class<T> dtoType) throws JsonProcessingException {
        if (!StringUtils.hasText(json)) {
            return null;
        }
        return objectMapper.readValue(json, dtoType);
    }

    private static String defaultIfBlank(String value, String fallback) {
        return StringUtils.hasText(value) ? value.trim() : fallback;
    }

    private static Throwable unwrapValidationException(Throwable ex) {
        if (ex instanceof ValueInstantiationException vie && vie.getCause() != null) {
            return vie.getCause();
        }
        return ex;
    }

    private static Map<String, Object> extractApiExceptionDetails(ExternalApiException apiEx) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("exceptionType", apiEx.getClass().getSimpleName());
        details.put("httpStatus", apiEx.getHttpStatus().value());
        details.put("is4xxClientError", apiEx.is4xxClientError());
        details.put("is5xxServerError", apiEx.is5xxServerError());
        details.put("errorCode", apiEx.getErrorCode());
        details.put("errorMessage", apiEx.getErrorMessage());

        if (apiEx instanceof NaverPayApiException npayEx) {
            details.put("knownErrorCode", npayEx.resolveKnownErrorCode().name());
            details.put("errorType", npayEx.getErrorType());
            details.put("idempotencyKey", npayEx.getIdempotencyKey());
            details.put("businessReplyError", npayEx.isBusinessReplyError());
            details.put("idempotentConflict", npayEx.isIdempotentConflict());
        } else if (apiEx instanceof PayPalApiException ppEx) {
            details.put("knownErrorCode", ppEx.resolveKnownErrorCode().name());
            details.put("errorName", ppEx.getErrorName());
            details.put("paypalDebugId", ppEx.getDebugId());
            details.put("details", ppEx.getDetails());
        } else if (apiEx instanceof WorldpayAccessApiException wpEx) {
            details.put("wpCorrelationId", wpEx.getCorrelationId());
            details.put("validationErrors", wpEx.getValidationErrors());
        } else if (apiEx instanceof WorldpayWpgApiException wpgEx) {
            details.put("orderCode", wpgEx.getOrderCode());
            details.put("xmlReplyError", wpgEx.isXmlReplyError());
        } else if (apiEx instanceof CheckoutComApiException ckoEx) {
            details.put("knownErrorCode", ckoEx.resolveKnownErrorCode().name());
            details.put("ckoRequestId", ckoEx.getRequestId());
            details.put("errorCodes", ckoEx.getErrorCodes());
        } else if (apiEx instanceof OmiseApiException omiseEx) {
            details.put("knownErrorCode", omiseEx.resolveKnownErrorCode().name());
            details.put("errorLocation", omiseEx.getErrorLocation());
        } else if (apiEx instanceof StripeApiException stripeEx) {
            details.put("knownErrorCode", stripeEx.resolveKnownErrorCode().name());
            details.put("stripeRequestId", stripeEx.getRequestId());
            details.put("errorType", stripeEx.getErrorType());
            details.put("declineCode", stripeEx.getDeclineCode());
            details.put("param", stripeEx.getParam());
            details.put("docUrl", stripeEx.getDocUrl());
            details.put("errorDetail", stripeEx.getErrorDetail());
        }
        return details;
    }
}
