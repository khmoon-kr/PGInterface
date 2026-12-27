/**
 * 월드페이 WPG(Worldwide Payment Gateway) XML Direct API의 엔드포인트·타임아웃 설정 프로퍼티
 * ({@code nebp.pg.v2.worldpaywpg})와 호스트 애플리케이션으로부터 격리된 XML 전용
 * {@link org.springframework.web.client.RestClient} Bean 구성을 담당하는 패키지입니다.
 *
 * <p>멀티 스토어 환경을 위해 가맹점별 XML Basic 인증 자격 증명은 설정 파일에 고정하지 않고
 * 호출 시점에 {@link com.nebp.pginterface.v2.core.http.BasicAuth}로 동적 전달받습니다.
 */
package com.nebp.pginterface.v2.provider.worldpaywpg.config;
