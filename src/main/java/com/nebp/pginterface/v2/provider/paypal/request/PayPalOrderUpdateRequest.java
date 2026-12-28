package com.nebp.pginterface.v2.provider.paypal.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalPatchOperation;
import java.util.List;

/**
 * 페이팔 Orders v2 주문 부분 수정({@code PATCH /v2/checkout/orders/{id}}) 요청 레코드입니다.
 *
 * <p>HTTP 전송 시 {@link #operations()} 배열이 RFC 6902 JSON Patch 최상위 배열({@code [ ... ]})로 직렬화됩니다.
 *
 * @param operations 적용할 JSON Patch 연산 목록(필수, 최소 1개)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalOrderUpdateRequest(
        List<PayPalPatchOperation> operations
) {

    /**
     * 패치 연산 목록을 불변 리스트로 방어적 복사합니다.
     */
    public PayPalOrderUpdateRequest {
        operations = (operations != null) ? List.copyOf(operations) : List.of();
    }

    /**
     * 단일 JSON Patch 연산으로 주문 수정 요청을 생성합니다.
     *
     * @param operation 적용할 단일 {@link PayPalPatchOperation}
     * @return {@link PayPalOrderUpdateRequest} 인스턴스
     */
    public static PayPalOrderUpdateRequest of(PayPalPatchOperation operation) {
        return new PayPalOrderUpdateRequest(List.of(operation));
    }
}
