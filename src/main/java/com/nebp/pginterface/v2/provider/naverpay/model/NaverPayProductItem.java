package com.nebp.pginterface.v2.provider.naverpay.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 네이버페이 단건결제 예약 요청의 개별 주문 상품 상세({@code productItems[]})를 표현하는 불변 레코드입니다.
 *
 * @param categoryType 결제 상품 대분류 코드(예: {@code PRODUCT}, {@code BOOK}, {@code ETC})
 * @param categoryId 결제 상품 중분류 코드(예: {@code GENERAL}, {@code ETC})
 * @param uid 가맹점 내 상품 고유 식별값
 * @param name 상품명(옵션 포함 가능)
 * @param payReferrer 유입 경로 코드(선택)
 * @param startDate 이용 시작일({@code yyyyMMdd}, 선택)
 * @param endDate 이용 종료일({@code yyyyMMdd}, 선택)
 * @param sellerId 하위 판매자 식별키(선택)
 * @param count 결제 상품 수량(필수)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record NaverPayProductItem(
        String categoryType,
        String categoryId,
        String uid,
        String name,
        String payReferrer,
        String startDate,
        String endDate,
        String sellerId,
        Integer count
) {
}
