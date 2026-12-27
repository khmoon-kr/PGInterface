package com.nebp.pginterface.playground;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * {@code com.nebp.pginterface.v2} 라이브러리의 전체 PG 프로바이더(TossPayments, Worldpay Access,
 * Worldpay WPG, Checkout.com, Omise, Stripe)를 웹 화면에서 JSON 에디터로 요청 조립·호출·응답 검증할 수 있는
 * End-to-End 플레이그라운드 애플리케이션입니다.
 */
@SpringBootApplication(scanBasePackages = {
        "com.nebp.pginterface.v2",
        "com.nebp.pginterface.playground"
})
public class PgPlaygroundApplication {

    public static void main(String[] args) {
        SpringApplication.run(PgPlaygroundApplication.class, args);
    }
}
