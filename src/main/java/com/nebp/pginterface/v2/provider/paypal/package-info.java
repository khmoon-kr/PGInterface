/**
 * 페이팔(PayPal) Web SDK v6 및 최신 백엔드 REST API(OAuth2 토큰·{@code client_token} v1,
 * Orders v2, Payments v2, Payment Method Tokens / Vault v3)와 1:1로 연동하는 프로바이더 최상위 패키지입니다.
 *
 * <p>하위 패키지는 설정·인증({@code config}), API 클라이언트({@code client}), 요청({@code request})·응답
 * ({@code response})·공통 하위 모델({@code model}), 예외({@code exception})로 분리되며,
 * 코어 계층({@code com.nebp.pginterface.v2.core})에만 단방향 의존하고 다른 PG 공급사 패키지를 참조하지 않습니다.
 */
package com.nebp.pginterface.v2.provider.paypal;
