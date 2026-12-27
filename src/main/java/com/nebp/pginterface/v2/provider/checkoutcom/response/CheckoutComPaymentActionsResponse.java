package com.nebp.pginterface.v2.provider.checkoutcom.response;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonValue;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComPaymentActionInfo;
import java.util.List;

/**
 * 체크아웃닷컴(Checkout.com) 결제 액션 이력 조회 API({@code GET /payments/{id}/actions})가
 * 최상위 JSON 배열({@code [...]})로 반환하는 생애주기 액션 목록을 감싸는 불변 응답 레코드입니다.
 *
 * @param items 시간 역순으로 반환되는 결제 액션 이력 불변 목록({@code null}이면 빈 리스트로 정규화)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CheckoutComPaymentActionsResponse(
        @JsonValue List<CheckoutComPaymentActionInfo> items
) {

    /**
     * 액션 목록을 방어적으로 복사하며 {@code null} 입력은 빈 불변 리스트로 정규화합니다.
     */
    public CheckoutComPaymentActionsResponse {
        items = (items != null) ? List.copyOf(items) : List.of();
    }

    /**
     * 최상위 JSON 배열({@code [{...}, ...]})을 {@link CheckoutComPaymentActionsResponse} 레코드로
     * 역직렬화하기 위한 Jackson 위임 팩토리 메서드입니다.
     *
     * @param items 역직렬화된 결제 액션 목록
     * @return {@link CheckoutComPaymentActionsResponse} 인스턴스
     */
    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static CheckoutComPaymentActionsResponse of(List<CheckoutComPaymentActionInfo> items) {
        return new CheckoutComPaymentActionsResponse(items);
    }
}
