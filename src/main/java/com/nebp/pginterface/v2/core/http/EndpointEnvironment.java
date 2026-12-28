package com.nebp.pginterface.v2.core.http;

/**
 * 운영(Live)과 테스트(Sandbox) API 엔드포인트 URL이 분리되어 있는 외부 공급사를 호출할 때
 * 대상 엔드포인트 환경을 지정하는 열거형입니다.
 *
 * <ul>
 *   <li>{@link #LIVE}: 실제 승인·매입·정산이 수행되는 운영(Production / Live) 엔드포인트</li>
 *   <li>{@link #SANDBOX}: 연동 검증·통합 테스트가 수행되는 샌드박스(Sandbox / Try / Test) 엔드포인트</li>
 * </ul>
 */
public enum EndpointEnvironment {

    /** 실제 승인·정산이 수행되는 운영(Live / Production) 엔드포인트 환경 */
    LIVE,

    /** 연동 검증·테스트가 수행되는 샌드박스(Sandbox / Try / Test) 엔드포인트 환경 */
    SANDBOX;

    /**
     * 현재 환경 상수가 {@link #SANDBOX}인지 여부를 반환합니다.
     *
     * @return {@link #SANDBOX}이면 {@code true}, {@link #LIVE}이면 {@code false}
     */
    public boolean isSandbox() {
        return this == SANDBOX;
    }

    /**
     * 불리언 플래그({@code sandbox})에 대응하는 {@link EndpointEnvironment} 상수를 반환합니다.
     *
     * @param sandbox {@code true}이면 {@link #SANDBOX}, {@code false}이면 {@link #LIVE}
     * @return 매핑된 {@link EndpointEnvironment}
     */
    public static EndpointEnvironment ofSandbox(boolean sandbox) {
        return sandbox ? SANDBOX : LIVE;
    }
}
