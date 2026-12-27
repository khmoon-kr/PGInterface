/**
 * 월드페이 엑세스(Worldpay Access) Payments API({@code 2024-06-01})의 결제 승인·3DS 인증 엔드포인트와
 * HATEOAS 액션 링크 기반 사후관리(조회·매입·취소·환불·역거래·증액 승인) 엔드포인트를 1:1로 호출하는
 * 클라이언트 패키지입니다.
 *
 * <p>결제 생성 및 Integrated 3DS(DDC·Challenge 완료) 호출은
 * {@link com.nebp.pginterface.v2.provider.worldpayaccess.client.WorldpayAccessPaymentClient}가,
 * 응답의 {@code _links}·{@code _actions} 원문 {@code href}를 검증해 실행하는 사후관리는
 * {@link com.nebp.pginterface.v2.provider.worldpayaccess.client.WorldpayAccessManagementClient}가 담당합니다.
 */
package com.nebp.pginterface.v2.provider.worldpayaccess.client;
