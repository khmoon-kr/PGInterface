/**
 * 월드페이 엑세스(Worldpay Access) Payments API({@code WP-Api-Version: 2024-06-01}) 연동을 위한
 * 프로바이더 루트 패키지입니다.
 *
 * <p>하위 패키지는 역할에 따라 {@code config}(연결 프로퍼티·격리 {@code RestClient} 구성),
 * {@code client}(결제·3DS 및 HATEOAS 사후관리 API 클라이언트), {@code request}(최상위 요청 레코드),
 * {@code response}(최상위 응답·오류 레코드), {@code model}(중첩·공통 하위 모델 레코드),
 * {@code exception}(API·전송 예외 및 에러 코드)으로 분리되며, 루트에는 공통 민감정보 마스킹 정책
 * ({@link com.nebp.pginterface.v2.provider.worldpayaccess.WorldpayAccessMasking})을 둡니다.
 *
 * <p>이 패키지와 하위 패키지는 {@code com.nebp.pginterface.v2.core}에만 단방향 의존하며,
 * 다른 PG 프로바이더 패키지를 참조하거나 원장 대조·암복호화·DB 영속화 등 상위 애플리케이션의
 * 비즈니스 로직을 포함하지 않습니다.
 */
package com.nebp.pginterface.v2.provider.worldpayaccess;
