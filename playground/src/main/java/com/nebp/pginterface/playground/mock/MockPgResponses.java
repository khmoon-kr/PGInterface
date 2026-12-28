package com.nebp.pginterface.playground.mock;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/**
 * 8개 PG 프로바이더(TossPayments, Naver Pay, PayPal, Worldpay Access, Worldpay WPG, Checkout.com, Omise, Stripe)의
 * 공식 응답 스키마와 동일한 Mock PG 응답을 생성하는 헬퍼 클래스입니다.
 */
final class MockPgResponses {

    private MockPgResponses() {
    }

    static ResponseEntity<String> respond(
            String pgId,
            String method,
            String subPath,
            String rawBody,
            String outcome,
            String mockPgBaseUrl
    ) {
        return switch (pgId) {
            case "tosspayments" -> tossPayments(method, subPath, outcome);
            case "naverpay" -> naverPay(subPath, outcome);
            case "paypal" -> payPal(method, subPath, outcome);
            case "worldpayaccess" -> worldpayAccess(method, subPath, outcome, mockPgBaseUrl);
            case "worldpaywpg" -> worldpayWpg(rawBody, outcome);
            case "checkoutcom" -> checkoutCom(method, subPath, outcome);
            case "omise" -> omise(method, subPath, outcome);
            case "stripe" -> stripe(subPath, outcome);
            default -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body("{\"error\":\"Unknown mock PG: " + pgId + "\"}");
        };
    }

    private static ResponseEntity<String> tossPayments(String method, String subPath, String outcome) {
        if ("ERROR_4XX".equals(outcome)) {
            return json(HttpStatus.BAD_REQUEST, """
                    {
                      "code": "ALREADY_PROCESSED_PAYMENT",
                      "message": "이미 처리된 결제 입니다."
                    }
                    """);
        }
        if ("ERROR_5XX".equals(outcome)) {
            return json(HttpStatus.INTERNAL_SERVER_ERROR, """
                    {
                      "code": "FAILED_PAYMENT_INTERNAL_SYSTEM_PROCESSING",
                      "message": "결제 처리 중 일시적인 오류가 발생했습니다."
                    }
                    """);
        }
        if (subPath.startsWith("/v1/billing/authorizations/issue")) {
            return json(HttpStatus.OK, """
                    {
                      "mId": "tvivarepublica",
                      "customerKey": "CUST-20261227-01",
                      "authenticatedAt": "2026-12-27T10:15:00+09:00",
                      "method": "카드",
                      "billingKey": "bill_mock_20261227_key01",
                      "cardCompany": "현대",
                      "cardNumber": "433012******1234",
                      "card": {
                        "issuerCode": "61",
                        "acquirerCode": "61",
                        "number": "433012******1234",
                        "cardType": "신용",
                        "ownerType": "개인"
                      }
                    }
                    """);
        }
        if ("DELETE".equalsIgnoreCase(method) && subPath.startsWith("/v1/billing/")) {
            return json(HttpStatus.OK, """
                    {
                      "mId": "tvivarepublica",
                      "customerKey": "CUST-20261227-01",
                      "deletedAt": "2026-12-27T10:20:00+09:00"
                    }
                    """);
        }
        String status = subPath.endsWith("/cancel") ? "CANCELED" : "DONE";
        return json(HttpStatus.OK, """
                {
                  "version": "2022-11-16",
                  "paymentKey": "tgen_20261227_mock001",
                  "type": "NORMAL",
                  "orderId": "ORD-TOSS-20261227-01",
                  "orderName": "EBP 프리미엄 구독 1개월",
                  "mId": "tvivarepublica",
                  "currency": "KRW",
                  "method": "카드",
                  "totalAmount": 15000,
                  "balanceAmount": %d,
                  "status": "%s",
                  "requestedAt": "2026-12-27T10:14:20+09:00",
                  "approvedAt": "2026-12-27T10:14:22+09:00",
                  "suppliedAmount": 13636,
                  "vat": 1364,
                  "isPartialCancelable": true,
                  "card": {
                    "amount": 15000,
                    "issuerCode": "61",
                    "acquirerCode": "61",
                    "number": "433012******1234",
                    "installmentPlanMonths": 0,
                    "approveNo": "00991234",
                    "cardType": "신용",
                    "ownerType": "개인",
                    "acquireStatus": "READY",
                    "isInterestFree": false
                  },
                  "receipt": {
                    "url": "https://dashboard.tosspayments.com/receipt/redirection?transactionId=mock"
                  },
                  "cancels": %s
                }
                """.formatted(
                "CANCELED".equals(status) ? 0 : 15000,
                status,
                "CANCELED".equals(status)
                        ? "[{\"cancelAmount\":15000,\"cancelReason\":\"고객 단순 변심\",\"canceledAt\":\"2026-12-27T10:18:00+09:00\",\"transactionKey\":\"tx_cancel_01\",\"cancelStatus\":\"DONE\"}]"
                        : "null"
        ));
    }

    private static ResponseEntity<String> worldpayAccess(
            String method,
            String subPath,
            String outcome,
            String mockPgBaseUrl
    ) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("WP-CorrelationId", "wp-corr-mock-20261227");

        if ("ERROR_4XX".equals(outcome)) {
            return new ResponseEntity<>("""
                    {
                      "errorName": "bodyDoesNotMatchSchema",
                      "message": "Request body failed Worldpay Access 2024-06-01 schema validation",
                      "validationErrors": [
                        {
                          "errorName": "fieldMustBePresent",
                          "message": "expiryDate is required",
                          "jsonPath": "$.instruction.paymentInstrument.expiryDate"
                        }
                      ]
                    }
                    """, headers, HttpStatus.BAD_REQUEST);
        }
        if ("ERROR_5XX".equals(outcome)) {
            return new ResponseEntity<>("""
                    {
                      "errorName": "internalServerError",
                      "message": "Worldpay Access upstream acquirer timeout"
                    }
                    """, headers, HttpStatus.SERVICE_UNAVAILABLE);
        }

        String linkRoot = mockPgBaseUrl + "/api/payments/eyJ0eXAiOiJKV1QiLCJhbGciOiJIUzI1NiJ9";
        if ("GET".equalsIgnoreCase(method)) {
            return new ResponseEntity<>("""
                    {
                      "outcome": "authorized",
                      "transactionReference": "WP-TX-20261227-01",
                      "value": { "currency": "GBP", "amount": 2500 },
                      "issuer": { "authorizationCode": "A98123" },
                      "paymentInstrument": {
                        "type": "card/plain+masked",
                        "cardBrand": "VISA",
                        "lastFour": "1111",
                        "countryCode": "GB"
                      },
                      "_links": { "self": { "href": "%s" } },
                      "_actions": {
                        "settlePayment": { "href": "%s/settlements", "method": "POST" },
                        "partiallySettlePayment": { "href": "%s/partialSettlements", "method": "POST" },
                        "cancelPayment": { "href": "%s/cancellations", "method": "POST" }
                      }
                    }
                    """.formatted(linkRoot, linkRoot, linkRoot, linkRoot), headers, HttpStatus.OK);
        }
        if (subPath.equals("/api/payments") || subPath.endsWith("/3dsDeviceData")
                || subPath.endsWith("/3dsChallenges") || subPath.endsWith("/incrementalAuthorizations")) {
            String wpOutcome = subPath.endsWith("/3dsDeviceData") ? "3dsChallenged" : "authorized";
            return new ResponseEntity<>("""
                    {
                      "outcome": "%s",
                      "transactionReference": "WP-TX-20261227-01",
                      "issuer": { "authorizationCode": "A98123" },
                      "paymentInstrument": {
                        "type": "card/plain+masked",
                        "cardBrand": "VISA",
                        "lastFour": "1111"
                      },
                      "deviceDataCollection": {
                        "bin": "444433",
                        "url": "https://centinelapistag.cardinalcommerce.com/V1/Cruise/Collect",
                        "jwt": "eyJhbGciOiJIUzI1NiJ9.mockDdcJwt"
                      },
                      "challenge": {
                        "reference": "3ds-chal-ref-01",
                        "url": "https://centinelapistag.cardinalcommerce.com/V2/Cruise/StepUp",
                        "jwt": "eyJhbGciOiJIUzI1NiJ9.mockChallengeJwt",
                        "payload": "mockChallengePayload"
                      },
                      "_links": { "self": { "href": "%s" } },
                      "_actions": {
                        "supply3dsDeviceData": { "href": "%s/3dsDeviceData", "method": "POST" },
                        "complete3dsChallenge": { "href": "%s/3dsChallenges", "method": "POST" },
                        "settlePayment": { "href": "%s/settlements", "method": "POST" },
                        "partiallySettlePayment": { "href": "%s/partialSettlements", "method": "POST" },
                        "cancelPayment": { "href": "%s/cancellations", "method": "POST" },
                        "refundPayment": { "href": "%s/refunds", "method": "POST" }
                      }
                    }
                    """.formatted(wpOutcome, linkRoot, linkRoot, linkRoot, linkRoot, linkRoot, linkRoot, linkRoot),
                    headers,
                    HttpStatus.CREATED);
        }
        return new ResponseEntity<>("""
                {
                  "_links": { "self": { "href": "%s" } },
                  "_actions": {
                    "refundPayment": { "href": "%s/refunds", "method": "POST" },
                    "partiallyRefundPayment": { "href": "%s/partialRefunds", "method": "POST" }
                  }
                }
                """.formatted(linkRoot, linkRoot, linkRoot), headers, HttpStatus.ACCEPTED);
    }

    private static ResponseEntity<String> worldpayWpg(String rawBody, String outcome) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/xml; charset=UTF-8"));
        headers.add(HttpHeaders.SET_COOKIE, "machine=01fe92bc; Path=/");

        if ("ERROR_4XX".equals(outcome)) {
            return new ResponseEntity<>("""
                    <?xml version="1.0" encoding="UTF-8"?>
                    <paymentService version="1.4" merchantCode="MERCHANT_KR_01">
                      <reply>
                        <error code="5">Duplicate orderCode or invalid modification state</error>
                      </reply>
                    </paymentService>
                    """, headers, HttpStatus.OK);
        }
        if ("ERROR_5XX".equals(outcome)) {
            return new ResponseEntity<>("""
                    <?xml version="1.0" encoding="UTF-8"?>
                    <paymentService version="1.4" merchantCode="MERCHANT_KR_01">
                      <reply>
                        <error code="7">WPG upstream gateway unavailable</error>
                      </reply>
                    </paymentService>
                    """, headers, HttpStatus.INTERNAL_SERVER_ERROR);
        }
        String xml = (rawBody != null) ? rawBody : "";
        if (xml.contains("<capture")) {
            return new ResponseEntity<>("""
                    <?xml version="1.0" encoding="UTF-8"?>
                    <paymentService version="1.4" merchantCode="MERCHANT_KR_01">
                      <reply>
                        <ok>
                          <captureReceived orderCode="ORD-WPG-20261227">
                            <amount value="15000" currencyCode="KRW" exponent="0"/>
                          </captureReceived>
                        </ok>
                      </reply>
                    </paymentService>
                    """, headers, HttpStatus.OK);
        }
        if (xml.contains("<cancelOrRefund") || xml.contains("<cancel")) {
            return new ResponseEntity<>("""
                    <?xml version="1.0" encoding="UTF-8"?>
                    <paymentService version="1.4" merchantCode="MERCHANT_KR_01">
                      <reply>
                        <ok>
                          <cancelReceived orderCode="ORD-WPG-20261227"/>
                        </ok>
                      </reply>
                    </paymentService>
                    """, headers, HttpStatus.OK);
        }
        if (xml.contains("<refund")) {
            return new ResponseEntity<>("""
                    <?xml version="1.0" encoding="UTF-8"?>
                    <paymentService version="1.4" merchantCode="MERCHANT_KR_01">
                      <reply>
                        <ok>
                          <refundReceived orderCode="ORD-WPG-20261227">
                            <amount value="5000" currencyCode="KRW" exponent="0"/>
                          </refundReceived>
                        </ok>
                      </reply>
                    </paymentService>
                    """, headers, HttpStatus.OK);
        }
        return new ResponseEntity<>("""
                <?xml version="1.0" encoding="UTF-8"?>
                <paymentService version="1.4" merchantCode="MERCHANT_KR_01">
                  <reply>
                    <orderStatus orderCode="ORD-WPG-20261227">
                      <payment>
                        <paymentMethod>VISA-SSL</paymentMethod>
                        <amount value="15000" currencyCode="KRW" exponent="0" debitCreditIndicator="credit"/>
                        <lastEvent>AUTHORISED</lastEvent>
                        <AuthorisationId id="981234"/>
                        <ISO8583ReturnCode code="0" description="AUTHORISED"/>
                        <CVCResultCode description="APPROVED"/>
                        <AVSResultCode description="APPROVED"/>
                        <cardNumber>4444********1111</cardNumber>
                      </payment>
                      <token>
                        <authenticatedShopperID>SHOPPER-101</authenticatedShopperID>
                        <tokenEventReference>TOK-REF-01</tokenEventReference>
                        <tokenDetails tokenEvent="NEW">
                          <paymentTokenID>9958112233445566</paymentTokenID>
                        </tokenDetails>
                      </token>
                    </orderStatus>
                  </reply>
                </paymentService>
                """, headers, HttpStatus.OK);
    }

    private static ResponseEntity<String> checkoutCom(String method, String subPath, String outcome) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Cko-Request-Id", "cko-req-mock-20261227");

        if ("ERROR_4XX".equals(outcome)) {
            return new ResponseEntity<>("""
                    {
                      "request_id": "cko-req-err-422",
                      "error_type": "request_invalid",
                      "error_codes": ["payment_source_required", "cvv_invalid"]
                    }
                    """, headers, HttpStatus.UNPROCESSABLE_ENTITY);
        }
        if ("ERROR_5XX".equals(outcome)) {
            return new ResponseEntity<>("""
                    {
                      "request_id": "cko-req-err-502",
                      "error_type": "processing_error",
                      "error_codes": ["acquirer_network_error"]
                    }
                    """, headers, HttpStatus.BAD_GATEWAY);
        }
        if (subPath.equals("/payment-sessions")) {
            return new ResponseEntity<>("""
                    {
                      "id": "ps_2mMockFlowSession01",
                      "payment_session_token": "pst_mock_token_01",
                      "payment_session_secret": "pss_mock_secret_01",
                      "_links": {
                        "self": { "href": "https://api.sandbox.checkout.com/payment-sessions/ps_2mMockFlowSession01" }
                      }
                    }
                    """, headers, HttpStatus.CREATED);
        }
        if (subPath.startsWith("/payment-sessions/")) {
            return new ResponseEntity<>("""
                    {
                      "id": "pay_mock_flow_20261227",
                      "status": "Authorized",
                      "type": "card",
                      "reference": "ORD-CKO-20261227-01"
                    }
                    """, headers, HttpStatus.CREATED);
        }
        if ("GET".equalsIgnoreCase(method) && subPath.endsWith("/actions")) {
            return new ResponseEntity<>("""
                    [
                      {
                        "id": "act_mock_auth_01",
                        "type": "Authorization",
                        "processed_on": "2026-12-27T10:15:00Z",
                        "amount": 2500,
                        "approved": true,
                        "auth_code": "774411",
                        "response_code": "10000",
                        "response_summary": "Approved",
                        "reference": "ORD-CKO-20261227-01"
                      }
                    ]
                    """, headers, HttpStatus.OK);
        }
        if (subPath.endsWith("/captures") || subPath.endsWith("/voids") || subPath.endsWith("/refunds")) {
            return new ResponseEntity<>("""
                    {
                      "action_id": "act_mock_mod_20261227",
                      "reference": "MOD-CKO-20261227-01"
                    }
                    """, headers, HttpStatus.ACCEPTED);
        }
        return new ResponseEntity<>("""
                {
                  "id": "pay_mock_20261227",
                  "action_id": "act_mock_auth_01",
                  "amount": 2500,
                  "currency": "USD",
                  "approved": true,
                  "status": "Authorized",
                  "auth_code": "774411",
                  "response_code": "10000",
                  "response_summary": "Approved",
                  "reference": "ORD-CKO-20261227-01",
                  "processed_on": "2026-12-27T10:15:00Z",
                  "source": {
                    "type": "card",
                    "id": "src_mock_inst_01",
                    "scheme": "Visa",
                    "last4": "4242",
                    "expiry_month": 12,
                    "expiry_year": 2029
                  },
                  "balances": {
                    "total_authorized": 2500,
                    "total_captured": 0,
                    "available_to_capture": 2500,
                    "available_to_void": 2500,
                    "available_to_refund": 0
                  }
                }
                """, headers, HttpStatus.CREATED);
    }

    private static ResponseEntity<String> omise(String method, String subPath, String outcome) {
        if ("ERROR_4XX".equals(outcome)) {
            return json(HttpStatus.BAD_REQUEST, """
                    {
                      "object": "error",
                      "location": "https://www.omise.co/api-errors#invalid-card-token",
                      "code": "invalid_card_token",
                      "message": "card token was already used or expired"
                    }
                    """);
        }
        if ("ERROR_5XX".equals(outcome)) {
            return json(HttpStatus.INTERNAL_SERVER_ERROR, """
                    {
                      "object": "error",
                      "location": "https://www.omise.co/api-errors#service-unavailable",
                      "code": "service_unavailable",
                      "message": "Omise upstream bank connection failed"
                    }
                    """);
        }
        if (subPath.contains("/refunds")) {
            return json(HttpStatus.OK, """
                    {
                      "object": "refund",
                      "id": "rfnd_test_mock_20261227",
                      "amount": 20000,
                      "currency": "THB",
                      "charge": "chrg_test_mock_20261227",
                      "voided": false,
                      "status": "closed",
                      "reason": "customer_cancel"
                    }
                    """);
        }
        if (subPath.startsWith("/charges")) {
            boolean reversed = subPath.endsWith("/reverse");
            return json(HttpStatus.OK, """
                    {
                      "object": "charge",
                      "id": "chrg_test_mock_20261227",
                      "livemode": false,
                      "amount": 100000,
                      "authorized_amount": 100000,
                      "captured_amount": %d,
                      "refunded_amount": 0,
                      "currency": "THB",
                      "status": "%s",
                      "authorized": true,
                      "capturable": false,
                      "paid": %s,
                      "reversed": %s,
                      "authorize_uri": "https://api.omise.co/payments/paym_mock_01/authorize",
                      "card": {
                        "object": "card",
                        "id": "card_test_mock_01",
                        "brand": "Visa",
                        "last_digits": "4242",
                        "expiration_month": 12,
                        "expiration_year": 2029
                      }
                    }
                    """.formatted(
                    reversed ? 0 : 100000,
                    reversed ? "reversed" : "successful",
                    reversed ? "false" : "true",
                    reversed ? "true" : "false"
            ));
        }
        boolean deleted = "DELETE".equalsIgnoreCase(method);
        if (subPath.contains("/cards/")) {
            return json(HttpStatus.OK, """
                    {
                      "object": "card",
                      "id": "card_test_mock_01",
                      "livemode": false,
                      "deleted": %s,
                      "brand": "Visa",
                      "last_digits": "4242",
                      "name": "HONG GILDONG",
                      "expiration_month": 12,
                      "expiration_year": 2029
                    }
                    """.formatted(deleted));
        }
        return json(HttpStatus.OK, """
                {
                  "object": "customer",
                  "id": "cust_test_mock_01",
                  "livemode": false,
                  "deleted": %s,
                  "email": "member@example.com",
                  "description": "EBP Store Member",
                  "default_card": "card_test_mock_01",
                  "cards": {
                    "object": "list",
                    "total": 1,
                    "data": [
                      {
                        "object": "card",
                        "id": "card_test_mock_01",
                        "brand": "Visa",
                        "last_digits": "4242",
                        "expiration_month": 12,
                        "expiration_year": 2029
                      }
                    ]
                  }
                }
                """.formatted(deleted));
    }

    private static ResponseEntity<String> stripe(String subPath, String outcome) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Request-Id", "req_mock_stripe_20261227");

        if ("ERROR_4XX".equals(outcome)) {
            return new ResponseEntity<>("""
                    {
                      "error": {
                        "type": "card_error",
                        "code": "card_declined",
                        "decline_code": "insufficient_funds",
                        "message": "Your card has insufficient funds.",
                        "param": "payment_method",
                        "doc_url": "https://docs.stripe.com/error-codes/card-declined",
                        "payment_intent": {
                          "id": "pi_3QxMockDeclined",
                          "object": "payment_intent",
                          "status": "requires_payment_method"
                        }
                      }
                    }
                    """, headers, HttpStatus.PAYMENT_REQUIRED);
        }
        if ("ERROR_5XX".equals(outcome)) {
            return new ResponseEntity<>("""
                    {
                      "error": {
                        "type": "api_error",
                        "message": "An internal error occurred on Stripe servers."
                      }
                    }
                    """, headers, HttpStatus.INTERNAL_SERVER_ERROR);
        }
        if (subPath.startsWith("/v1/refunds")) {
            return new ResponseEntity<>("""
                    {
                      "id": "re_3QxMockRefund01",
                      "object": "refund",
                      "amount": 1500,
                      "currency": "usd",
                      "payment_intent": "pi_3QxMockIntent01",
                      "charge": "ch_3QxMockCharge01",
                      "status": "succeeded",
                      "reason": "requested_by_customer"
                    }
                    """, headers, HttpStatus.OK);
        }
        if (subPath.startsWith("/v1/setup_intents")) {
            return new ResponseEntity<>("""
                    {
                      "id": "seti_1QxMockSetup01",
                      "object": "setup_intent",
                      "client_secret": "seti_1QxMockSetup01_secret_mockToken01",
                      "customer": "cus_MockCustomer01",
                      "payment_method": "pm_1QxVisa4242",
                      "status": "succeeded",
                      "usage": "off_session",
                      "payment_method_types": ["card"]
                    }
                    """, headers, HttpStatus.OK);
        }
        if (subPath.startsWith("/v1/customers")) {
            return new ResponseEntity<>("""
                    {
                      "id": "cus_MockCustomer01",
                      "object": "customer",
                      "email": "member@example.com",
                      "name": "Hong Gildong",
                      "invoice_settings": {
                        "default_payment_method": "pm_1QxVisa4242"
                      },
                      "metadata": {
                        "member_id": "M-20261227"
                      }
                    }
                    """, headers, HttpStatus.OK);
        }
        if (subPath.startsWith("/v1/payment_methods")) {
            boolean detached = subPath.endsWith("/detach");
            return new ResponseEntity<>("""
                    {
                      "id": "pm_1QxVisa4242",
                      "object": "payment_method",
                      "type": "card",
                      "customer": %s,
                      "card": {
                        "brand": "visa",
                        "country": "US",
                        "exp_month": 12,
                        "exp_year": 2029,
                        "funding": "credit",
                        "last4": "4242",
                        "checks": { "cvc_check": "pass" }
                      }
                    }
                    """.formatted(detached ? "null" : "\"cus_MockCustomer01\""), headers, HttpStatus.OK);
        }
        boolean canceled = subPath.endsWith("/cancel");
        return new ResponseEntity<>("""
                {
                  "id": "pi_3QxMockIntent01",
                  "object": "payment_intent",
                  "amount": 2500,
                  "amount_capturable": 0,
                  "amount_received": %d,
                  "currency": "usd",
                  "status": "%s",
                  "capture_method": "automatic_async",
                  "confirmation_method": "automatic",
                  "client_secret": "pi_3QxMockIntent01_secret_mockToken01",
                  "customer": "cus_MockCustomer01",
                  "payment_method": "pm_1QxVisa4242",
                  "latest_charge": "ch_3QxMockCharge01",
                  "cancellation_reason": %s,
                  "payment_method_types": ["card"],
                  "metadata": {
                    "order_id": "ORD-STRIPE-20261227-01"
                  }
                }
                """.formatted(
                canceled ? 0 : 2500,
                canceled ? "canceled" : "succeeded",
                canceled ? "\"requested_by_customer\"" : "null"
        ), headers, HttpStatus.OK);
    }

    private static ResponseEntity<String> naverPay(String subPath, String outcome) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-NaverPay-Idempotency-Key", "idem-npay-mock-20261228");

        if ("ERROR_4XX".equals(outcome)) {
            return new ResponseEntity<>("""
                    {
                      "code": "Fail",
                      "message": "계좌 잔액 또는 카드 한도가 부족합니다.",
                      "error": {
                        "type": "insufficient_funds"
                      }
                    }
                    """, headers, HttpStatus.OK);
        }
        if ("ERROR_5XX".equals(outcome)) {
            return new ResponseEntity<>("""
                    {
                      "code": "MaintenanceOngoing",
                      "message": "네이버페이 또는 제휴 금융사 정기점검 중입니다."
                    }
                    """, headers, HttpStatus.SERVICE_UNAVAILABLE);
        }
        if (subPath.endsWith("/payments/v2/reserve")) {
            return new ResponseEntity<>("""
                    {
                      "code": "Success",
                      "message": "성공",
                      "body": {
                        "reserveId": "NPAY_RES_20261228_01"
                      }
                    }
                    """, headers, HttpStatus.OK);
        }
        if (subPath.endsWith("/payments/v1/cancel")) {
            return new ResponseEntity<>("""
                    {
                      "code": "Success",
                      "message": "성공",
                      "body": {
                        "paymentId": "20261228NP100001",
                        "payHistId": "20261228NP_CANCEL_01",
                        "primaryPayMeans": "CARD",
                        "primaryPayCancelAmount": 15000,
                        "primaryPayRestAmount": 0,
                        "npointCancelAmount": 0,
                        "npointRestAmount": 0,
                        "totalRestAmount": 0,
                        "taxScopeAmount": 15000,
                        "taxExScopeAmount": 0,
                        "taxScopeRestAmount": 0,
                        "taxExScopeRestAmount": 0,
                        "cancelYmdt": "20261228102000"
                      }
                    }
                    """, headers, HttpStatus.OK);
        }
        if (subPath.contains("/payments/v2.3/list/history")) {
            return new ResponseEntity<>("""
                    {
                      "code": "Success",
                      "message": "성공",
                      "body": {
                        "list": [
                          {
                            "paymentId": "20261228NP100001",
                            "payHistId": "20261228NP100002",
                            "merchantId": "npay_merchant_kr_01",
                            "merchantName": "EBP 스토어",
                            "merchantPayKey": "ORD-NPAY-20261228-01",
                            "merchantUserKey": "USER-HASH-NPAY-01",
                            "admissionTypeCode": "01",
                            "admissionYmdt": "20261228101500",
                            "tradeConfirmYmdt": "20261228101502",
                            "admissionState": "SUCCESS",
                            "totalPayAmount": 15000,
                            "applyPayAmount": 15000,
                            "primaryPayAmount": 15000,
                            "npointPayAmount": 0,
                            "primaryPayMeans": "CARD",
                            "cardCorpCode": "C0",
                            "cardNo": "4658-****-****-1234",
                            "cardAuthNo": "99881234",
                            "cardInstCount": 0,
                            "productName": "EBP 프리미엄 무선청소기",
                            "taxScopeAmount": 15000,
                            "taxExScopeAmount": 0,
                            "settleExpected": true,
                            "settleInfo": {
                              "totalCommissionAmount": 330,
                              "primaryPayCommissionAmount": 330
                            }
                          }
                        ],
                        "totalCount": 1,
                        "responseCount": 1,
                        "totalPageCount": 1,
                        "currentPageNumber": 1
                      }
                    }
                    """, headers, HttpStatus.OK);
        }
        if (subPath.endsWith("/payments/v2/receipt/cash-amount")) {
            return new ResponseEntity<>("""
                    {
                      "code": "Success",
                      "message": "성공",
                      "body": [
                        {
                          "paymentId": "20261228NP100001",
                          "resultCode": "Success",
                          "resultMessage": "성공",
                          "cashReceiptAmount": {
                            "totalCashAmount": 15000,
                            "supplyCashAmount": 13637,
                            "vatCashAmount": 1363,
                            "taxFreeCashAmount": 0,
                            "primaryCashAmount": 15000,
                            "npointCashAmount": 0
                          }
                        }
                      ]
                    }
                    """, headers, HttpStatus.OK);
        }
        if (subPath.endsWith("/payments/v1/purchase-confirm")) {
            return new ResponseEntity<>("""
                    {
                      "code": "Success",
                      "message": "성공",
                      "body": {
                        "paymentId": "20261228NP100001",
                        "confirmTime": "20261228103000"
                      }
                    }
                    """, headers, HttpStatus.OK);
        }
        if (subPath.endsWith("/recurrent/regist/v1/reserve")) {
            return new ResponseEntity<>("""
                    {
                      "code": "Success",
                      "message": "성공",
                      "body": {
                        "reserveId": "NPAY_REG_RES_20261228_01"
                      }
                    }
                    """, headers, HttpStatus.OK);
        }
        if (subPath.endsWith("/recurrent/regist/v1/approval")) {
            return new ResponseEntity<>("""
                    {
                      "code": "Success",
                      "message": "성공",
                      "body": {
                        "reserveId": "NPAY_REG_RES_20261228_01",
                        "tempReceiptId": "TEMP_RCPT_20261228_SECRET_01",
                        "recurrentId": "20261228RE_MOCK_KEY_01",
                        "productCode": "EBP-SUB-PLAN-PRO",
                        "merchantUserId": "USER-HASH-NPAY-01",
                        "userIdentifier": "t1GLYqqJ05MnViYdR/GdMDpzdocRclgTL4mBLn0R1Ls=",
                        "userEmail": "member@example.com"
                      }
                    }
                    """, headers, HttpStatus.OK);
        }
        if (subPath.endsWith("/recurrent/expire/v1/request")) {
            return new ResponseEntity<>("""
                    {
                      "code": "Success",
                      "message": "성공",
                      "body": {
                        "recurrentId": "20261228RE_MOCK_KEY_01"
                      }
                    }
                    """, headers, HttpStatus.OK);
        }
        if (subPath.endsWith("/recurrent/v1/list")) {
            return new ResponseEntity<>("""
                    {
                      "code": "Success",
                      "message": "성공",
                      "body": {
                        "list": [
                          {
                            "recurrentId": "20261228RE_MOCK_KEY_01",
                            "productCode": "EBP-SUB-PLAN-PRO",
                            "naverPointUse": "Y",
                            "primaryPayMeans": "CARD",
                            "primaryPayMeansCorpCd": "C0",
                            "primaryPayMeansNo": "4658-****-****-1234",
                            "recurrentState": "VALID",
                            "registYmdt": "20261228100000"
                          }
                        ],
                        "totalCount": 1,
                        "responseCount": 1,
                        "totalPageCount": 1,
                        "currentPageNumber": 1
                      }
                    }
                    """, headers, HttpStatus.OK);
        }
        if (subPath.endsWith("/recurrent/pay/v3/reserve")) {
            return new ResponseEntity<>("""
                    {
                      "code": "Success",
                      "message": "성공",
                      "body": {
                        "recurrentId": "20261228RE_MOCK_KEY_01",
                        "paymentId": "20261228NP_REC_100001"
                      }
                    }
                    """, headers, HttpStatus.OK);
        }
        boolean recurrentPay = subPath.endsWith("/recurrent/pay/v3/approval");
        return new ResponseEntity<>("""
                {
                  "code": "Success",
                  "message": "성공",
                  "body": {
                    "recurrentId": %s,
                    "paymentId": "%s",
                    "detail": {
                      "paymentId": "%s",
                      "payHistId": "20261228NP_HIST_01",
                      "merchantId": "npay_merchant_kr_01",
                      "merchantName": "EBP 스토어",
                      "merchantPayKey": "%s",
                      "merchantUserKey": "USER-HASH-NPAY-01",
                      "admissionTypeCode": "%s",
                      "admissionYmdt": "20261228101500",
                      "tradeConfirmYmdt": "20261228101502",
                      "admissionState": "SUCCESS",
                      "totalPayAmount": %d,
                      "applyPayAmount": %d,
                      "primaryPayAmount": %d,
                      "npointPayAmount": 0,
                      "primaryPayMeans": "CARD",
                      "cardCorpCode": "C0",
                      "cardNo": "4658-****-****-1234",
                      "cardAuthNo": "99881234",
                      "productName": "%s",
                      "userIdentifier": "t1GLYqqJ05MnViYdR/GdMDpzdocRclgTL4mBLn0R1Ls=",
                      "settleExpected": true
                    }
                  }
                }
                """.formatted(
                recurrentPay ? "\"20261228RE_MOCK_KEY_01\"" : "null",
                recurrentPay ? "20261228NP_REC_100001" : "20261228NP100001",
                recurrentPay ? "20261228NP_REC_100001" : "20261228NP100001",
                recurrentPay ? "ORD-NPAY-REC-20261228-01" : "ORD-NPAY-20261228-01",
                recurrentPay ? "03" : "01",
                recurrentPay ? 9900 : 15000,
                recurrentPay ? 9900 : 15000,
                recurrentPay ? 9900 : 15000,
                recurrentPay ? "EBP 프로 멤버십 정기구독 1회차" : "EBP 프리미엄 무선청소기"
        ), headers, HttpStatus.OK);
    }

    private static ResponseEntity<String> payPal(String method, String subPath, String outcome) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Paypal-Debug-Id", "pp-debug-mock-20261228");

        if ("ERROR_4XX".equals(outcome)) {
            if (subPath.equals("/v1/oauth2/token")) {
                return new ResponseEntity<>("""
                        {
                          "error": "invalid_client",
                          "error_description": "Client Authentication failed"
                        }
                        """, headers, HttpStatus.UNAUTHORIZED);
            }
            return new ResponseEntity<>("""
                    {
                      "name": "UNPROCESSABLE_ENTITY",
                      "message": "The requested action could not be performed, semantically incorrect, or failed business validation.",
                      "debug_id": "pp-debug-err-422-20261228",
                      "details": [
                        {
                          "issue": "INSTRUMENT_DECLINED",
                          "description": "The instrument presented was either declined by the processor or bank, or it can't be used for this payment."
                        }
                      ]
                    }
                    """, headers, HttpStatus.UNPROCESSABLE_ENTITY);
        }
        if ("ERROR_5XX".equals(outcome)) {
            return new ResponseEntity<>("""
                    {
                      "name": "INTERNAL_SERVER_ERROR",
                      "message": "An internal server error has occurred.",
                      "debug_id": "pp-debug-err-500-20261228"
                    }
                    """, headers, HttpStatus.INTERNAL_SERVER_ERROR);
        }
        if (subPath.equals("/v1/oauth2/token")) {
            return new ResponseEntity<>("""
                    {
                      "scope": "https://uri.paypal.com/services/payments/orders/client_sdk_orders_api https://uri.paypal.com/services/vault/payment-tokens/readwrite",
                      "access_token": "A21AA_MOCK_PAYPAL_TOKEN_20261228",
                      "token_type": "Bearer",
                      "app_id": "APP-80W284485P519543T",
                      "expires_in": 900,
                      "nonce": "2026-12-28T10:00:00Z_mock_nonce"
                    }
                    """, headers, HttpStatus.OK);
        }
        if ("PATCH".equalsIgnoreCase(method)
                || "DELETE".equalsIgnoreCase(method)
                || subPath.endsWith("/void")) {
            return ResponseEntity.noContent().build();
        }
        if (subPath.startsWith("/v3/vault/setup-tokens")) {
            boolean getCall = "GET".equalsIgnoreCase(method);
            return new ResponseEntity<>("""
                    {
                      "id": "44B624267N824670N",
                      "customer": {
                        "id": "customer_4029352050",
                        "merchant_customer_id": "EBP-MEMBER-20261228"
                      },
                      "status": "%s",
                      "payment_source": {
                        "paypal": {
                          "description": "EBP Pro Monthly Subscription",
                          "usage_type": "MERCHANT"
                        }
                      },
                      "links": [
                        {
                          "href": "https://www.sandbox.paypal.com/agreements/approve?approval_session_id=44B624267N824670N",
                          "rel": "approve",
                          "method": "GET"
                        }
                      ]
                    }
                    """.formatted(getCall ? "APPROVED" : "PAYER_ACTION_REQUIRED"),
                    headers,
                    getCall ? HttpStatus.OK : HttpStatus.CREATED);
        }
        if ("GET".equalsIgnoreCase(method) && subPath.equals("/v3/vault/payment-tokens")) {
            return new ResponseEntity<>("""
                    {
                      "total_items": 1,
                      "total_pages": 1,
                      "customer": {
                        "id": "customer_4029352050",
                        "merchant_customer_id": "EBP-MEMBER-20261228"
                      },
                      "payment_tokens": [
                        {
                          "id": "vault_pm_tok_mock_20261228",
                          "customer": {
                            "id": "customer_4029352050"
                          },
                          "payment_source": {
                            "paypal": {
                              "email_address": "member@example.com",
                              "account_id": "PAYER_MOCK_01"
                            }
                          }
                        }
                      ]
                    }
                    """, headers, HttpStatus.OK);
        }
        if (subPath.startsWith("/v3/vault/payment-tokens")) {
            boolean postCall = "POST".equalsIgnoreCase(method);
            return new ResponseEntity<>("""
                    {
                      "id": "vault_pm_tok_mock_20261228",
                      "customer": {
                        "id": "customer_4029352050",
                        "merchant_customer_id": "EBP-MEMBER-20261228"
                      },
                      "payment_source": {
                        "paypal": {
                          "email_address": "member@example.com",
                          "account_id": "PAYER_MOCK_01",
                          "account_status": "VERIFIED"
                        }
                      }
                    }
                    """, headers, postCall ? HttpStatus.CREATED : HttpStatus.OK);
        }
        if (subPath.contains("/refund") || subPath.startsWith("/v2/payments/refunds/")) {
            return new ResponseEntity<>("""
                    {
                      "id": "1JU08902781691411",
                      "status": "COMPLETED",
                      "amount": {
                        "currency_code": "USD",
                        "value": "10.00"
                      },
                      "invoice_id": "REF-PP-20261228-01",
                      "note_to_payer": "Partial item return refund",
                      "seller_payable_breakdown": {
                        "gross_amount": { "currency_code": "USD", "value": "10.00" },
                        "paypal_fee": { "currency_code": "USD", "value": "0.35" },
                        "net_amount": { "currency_code": "USD", "value": "9.65" },
                        "total_refunded_amount": { "currency_code": "USD", "value": "10.00" }
                      },
                      "create_time": "2026-12-28T10:25:00Z",
                      "update_time": "2026-12-28T10:25:01Z"
                    }
                    """, headers, "POST".equalsIgnoreCase(method) ? HttpStatus.CREATED : HttpStatus.OK);
        }
        if (subPath.endsWith("/authorizations/0VF52814937998046/capture")
                || subPath.startsWith("/v2/payments/captures/")) {
            return new ResponseEntity<>("""
                    {
                      "id": "2GG279541U471931P",
                      "status": "COMPLETED",
                      "amount": {
                        "currency_code": "USD",
                        "value": "25.00"
                      },
                      "final_capture": true,
                      "invoice_id": "INV-PP-20261228-01",
                      "seller_receivable_breakdown": {
                        "gross_amount": { "currency_code": "USD", "value": "25.00" },
                        "paypal_fee": { "currency_code": "USD", "value": "1.17" },
                        "net_amount": { "currency_code": "USD", "value": "23.83" }
                      },
                      "create_time": "2026-12-28T10:20:00Z",
                      "update_time": "2026-12-28T10:20:01Z"
                    }
                    """, headers, "POST".equalsIgnoreCase(method) ? HttpStatus.CREATED : HttpStatus.OK);
        }
        if (subPath.startsWith("/v2/payments/authorizations/")) {
            return new ResponseEntity<>("""
                    {
                      "id": "0VF52814937998046",
                      "status": "CREATED",
                      "amount": {
                        "currency_code": "USD",
                        "value": "25.00"
                      },
                      "invoice_id": "INV-PP-20261228-01",
                      "expiration_time": "2027-01-26T10:15:00Z",
                      "create_time": "2026-12-28T10:15:00Z",
                      "update_time": "2026-12-28T10:15:00Z"
                    }
                    """, headers, HttpStatus.OK);
        }
        boolean completed = subPath.endsWith("/capture")
                || subPath.endsWith("/authorize")
                || "GET".equalsIgnoreCase(method);
        return new ResponseEntity<>("""
                {
                  "id": "5O190127TN364715T",
                  "intent": "CAPTURE",
                  "status": "%s",
                  "payer": {
                    "payer_id": "PAYER_MOCK_01",
                    "email_address": "member@example.com",
                    "name": {
                      "given_name": "Gildong",
                      "surname": "Hong"
                    }
                  },
                  "purchase_units": [
                    {
                      "reference_id": "default",
                      "invoice_id": "INV-PP-20261228-01",
                      "amount": {
                        "currency_code": "USD",
                        "value": "25.00"
                      },
                      "payments": {
                        "captures": [
                          {
                            "id": "2GG279541U471931P",
                            "status": "COMPLETED",
                            "amount": { "currency_code": "USD", "value": "25.00" },
                            "final_capture": true,
                            "seller_receivable_breakdown": {
                              "gross_amount": { "currency_code": "USD", "value": "25.00" },
                              "paypal_fee": { "currency_code": "USD", "value": "1.17" },
                              "net_amount": { "currency_code": "USD", "value": "23.83" }
                            }
                          }
                        ]
                      }
                    }
                  ],
                  "create_time": "2026-12-28T10:15:00Z",
                  "update_time": "2026-12-28T10:15:05Z",
                  "links": [
                    {
                      "href": "https://api-m.sandbox.paypal.com/v2/checkout/orders/5O190127TN364715T",
                      "rel": "self",
                      "method": "GET"
                    }
                  ]
                }
                """.formatted(completed ? "COMPLETED" : "PAYER_ACTION_REQUIRED"),
                headers,
                "GET".equalsIgnoreCase(method) ? HttpStatus.OK : HttpStatus.CREATED);
    }

    private static ResponseEntity<String> json(HttpStatus status, String body) {
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body);
    }
}


