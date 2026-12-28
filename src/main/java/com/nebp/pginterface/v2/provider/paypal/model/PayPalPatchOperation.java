package com.nebp.pginterface.v2.provider.paypal.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 페이팔 주문 수정({@code PATCH /v2/checkout/orders/{id}})에 사용하는 RFC 6902 JSON Patch 연산 항목을
 * 표현하는 불변 레코드입니다.
 *
 * @param op 패치 연산 종류({@code "add"}, {@code "replace"}, {@code "remove"}, {@code "move"}, {@code "copy"}, {@code "test"})
 * @param path 대상 JSON Pointer 경로(예: {@code "/purchase_units/@reference_id=='default'/amount"})
 * @param value 적용할 값(문자열, 숫자, {@link PayPalOrderAmountInfo}, {@link PayPalAddressInfo} 등 임의 JSON 값)
 * @param from {@code move} 연산 시 원본 JSON Pointer 경로(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalPatchOperation(
        String op,
        String path,
        Object value,
        String from
) {

    /**
     * {@code replace} JSON Patch 연산을 생성합니다.
     *
     * @param path 수정할 대상 JSON Pointer 경로
     * @param value 대체할 값
     * @return {@link PayPalPatchOperation} 인스턴스
     */
    public static PayPalPatchOperation replace(String path, Object value) {
        return new PayPalPatchOperation("replace", path, value, null);
    }
}
