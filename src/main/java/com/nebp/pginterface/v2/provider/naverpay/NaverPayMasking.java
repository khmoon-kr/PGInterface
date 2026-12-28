package com.nebp.pginterface.v2.provider.naverpay;

import com.nebp.pginterface.v2.core.support.SensitiveDataMasker;
import java.util.regex.Pattern;

/**
 * 네이버페이(Naver Pay) HTTP 통신 로그, 오류 본문 파서 및 전송 장애 예외 메시지에 공통 적용되는
 * 민감정보 마스킹 정책 상수를 보유한 유틸리티 클래스입니다.
 *
 * <p>{@code X-Naver-Client-Secret} 인증 헤더와 자동결제 등록번호({@code recurrentId}), 임시 접수 번호
 * ({@code tempReceiptId}), 카드·계좌번호, 구매자 식별자·개인정보 필드가 로그 및 예외 체인에 평문으로 노출되지 않도록 차단합니다.
 */
public final class NaverPayMasking {

    private static final Pattern FREE_TEXT_SECRET_KV_PATTERN = Pattern.compile(
            "(?i)\\b(recurrentId|tempReceiptId|X-Naver-Client-Secret)(\\s*[:=]\\s*)([^&\\s,;\"']+)"
    );

    /**
     * 네이버페이 전용 민감 헤더, 자유 텍스트 키-값 패턴 및 JSON·Form-UrlEncoded·쿼리 파라미터 마스킹 정책 인스턴스입니다.
     */
    public static final SensitiveDataMasker MASKER = SensitiveDataMasker.standard()
            .withUriPattern(FREE_TEXT_SECRET_KV_PATTERN, "$1$2[MASKED]")
            .withSensitiveHeaders("x-naver-client-secret")
            .withSensitiveFields(
                    "recurrentId",
                    "tempReceiptId",
                    "userIdentifier",
                    "userEmail",
                    "cardNo",
                    "bankAccountNo",
                    "primaryPayMeansNo",
                    "subPayMeansNo",
                    "purchaserName",
                    "purchaserBirthday",
                    "subMerchantBusinessNo",
                    "subMerchantTelephoneNo"
            );

    /**
     * 유틸리티 클래스의 인스턴스화를 방지하는 private 생성자입니다.
     */
    private NaverPayMasking() {
    }
}

