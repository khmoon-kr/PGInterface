/**
 * 월드페이 엑세스(Worldpay Access) API 연결 설정 프로퍼티({@code nebp.pg.v2.worldpayaccess})와
 * 호스트 애플리케이션으로부터 격리된 전용 {@link org.springframework.web.client.RestClient} Bean 구성을
 * 담당하는 패키지입니다.
 *
 * <p>멀티 스토어 환경을 위해 가맹점별 HTTP Basic 인증 자격 증명은 설정 파일에 고정하지 않고
 * 호출 시점에 동적으로 주입받으며, 공통 기본 URL·{@code WP-Api-Version} 헤더·타임아웃만 구성합니다.
 */
package com.nebp.pginterface.v2.provider.worldpayaccess.config;
