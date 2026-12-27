/**
 * 체크아웃닷컴(Checkout.com) Payment Sessions(Flow) 및 Unified Payments API 연동 전용
 * 프로바이더 루트 패키지입니다.
 *
 * <p>하위 패키지는 연결 설정({@code config}), 1:1 HTTP 클라이언트({@code client}),
 * 요청({@code request})·응답({@code response})·공통 하위 모델({@code model}),
 * 공급사 전용 API·전송 예외({@code exception})로 분리되어 있으며, 다른 PG 공급사 패키지와
 * 완전히 격리된 채 {@code com.nebp.pginterface.v2.core} 계층만 단방향으로 참조합니다.
 */
package com.nebp.pginterface.v2.provider.checkoutcom;
