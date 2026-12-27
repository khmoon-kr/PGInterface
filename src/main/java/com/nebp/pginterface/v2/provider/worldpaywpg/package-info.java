/**
 * 월드페이 WPG(Worldwide Payment Gateway) XML Direct API({@code paymentService} v1.4) 연동을 위한
 * 프로바이더 루트 패키지입니다.
 *
 * <p>하위 패키지는 역할에 따라 {@code config}(연결 프로퍼티·격리 XML {@code RestClient} 구성),
 * {@code client}(카드·토큰 Direct 승인·3DS 완료 클라이언트, 매입·취소·환불·주문조회 클라이언트 및
 * XXE 차단 내부 XML 코덱), {@code request}(최상위 요청 불변 레코드), {@code response}(최상위 응답 불변 레코드),
 * {@code model}(중첩·공통 하위 모델 불변 레코드), {@code exception}(API·전송 예외 및 에러 코드)으로
 * 구성되며, 루트에는 공통 민감정보 마스킹 정책
 * ({@link com.nebp.pginterface.v2.provider.worldpaywpg.WorldpayWpgMasking})을 둡니다.
 *
 * <p>이 패키지와 하위 패키지는 {@code com.nebp.pginterface.v2.core}에만 단방향 의존하며,
 * 외부 호출자에게 원시 XML DOM을 노출하지 않고 불변 Java {@code record} 계약을 유지합니다.
 */
package com.nebp.pginterface.v2.provider.worldpaywpg;
