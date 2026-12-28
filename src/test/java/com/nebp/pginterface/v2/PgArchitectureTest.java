package com.nebp.pginterface.v2;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

/**
 * {@code com.nebp.pginterface.v2} 라이브러리의 아키텍처 경계, 기본 Spring Bean 네이밍 규칙,
 * HTTP 클라이언트 단일화 및 DTO 설계 규칙을 ArchUnit으로 자동 검증하는 테스트입니다.
 */
@AnalyzeClasses(
        packages = "com.nebp.pginterface.v2",
        importOptions = ImportOption.DoNotIncludeTests.class
)
class PgArchitectureTest {

    /**
     * 패키지 경로로 세대가 구분되므로 모든 클래스·인터페이스·레코드·열거형 이름에
     * {@code V2} 또는 {@code v2}가 포함되지 않았는지 검증합니다.
     */
    @ArchTest
    static final ArchRule classNamesMustNotContainV2 =
            classes().that().resideInAPackage("com.nebp.pginterface.v2..")
                    .should().haveSimpleNameNotContaining("V2")
                    .andShould().haveSimpleNameNotContaining("v2");

    /**
     * 코어 계층({@code v2.core..})이 공급사 계층({@code v2.provider..})에 역방향 의존하지
     * 않는지 검증합니다.
     */
    @ArchTest
    static final ArchRule coreMustNotDependOnProviders =
            noClasses().that().resideInAPackage("..v2.core..")
                    .should().dependOnClassesThat().resideInAPackage("..v2.provider..");

    /**
     * {@code RestTemplate}, {@code WebClient}, {@code FeignClient} 사용을 금지하고
     * Spring {@code RestClient} 단일화 원칙을 준수하는지 검증합니다.
     */
    @ArchTest
    static final ArchRule prohibitedHttpClientsMustNotBeUsed =
            noClasses().that().resideInAPackage("com.nebp.pginterface.v2..")
                    .should().dependOnClassesThat().haveFullyQualifiedName("org.springframework.web.client.RestTemplate")
                    .orShould().dependOnClassesThat().resideInAnyPackage(
                            "org.springframework.web.reactive.function.client..",
                            "org.springframework.cloud.openfeign.."
                    );

    /**
     * 공급사 {@code request}·{@code response}·{@code model} 패키지의 모든 최상위 타입이
     * Java {@code record}이며 {@code @JsonIgnoreProperties(ignoreUnknown = true)}를 선언했는지 검증합니다.
     */
    @ArchTest
    static final ArchRule providerDtosMustBeRecordsWithIgnoreUnknown =
            classes().that().resideInAnyPackage(
                            "..v2.provider..request..",
                            "..v2.provider..response..",
                            "..v2.provider..model.."
                    )
                    .and(topLevelClasses())
                    .should(beRecordsWithIgnoreUnknownProperties());

    /**
     * 공급사 계층({@code v2.provider..})에서 단일 {@code dto} 패키지를 사용하지 않고
     * {@code request}·{@code response}·{@code model} 역할별 패키지로 분리했는지 검증합니다.
     */
    @ArchTest
    static final ArchRule providerPackagesMustNotUseFlatDtoPackage =
            noClasses().that().resideInAPackage("..v2.provider..")
                    .should().resideInAPackage("..dto..");

    /**
     * 공급사 {@code request} 패키지의 모든 최상위 타입 이름이 {@code Request}로 끝나는지 검증합니다.
     */
    @ArchTest
    static final ArchRule providerRequestTypesMustEndWithRequest =
            classes().that().resideInAPackage("..v2.provider..request..")
                    .and(topLevelClasses())
                    .should().haveSimpleNameEndingWith("Request");

    /**
     * 공급사 {@code response} 패키지의 모든 최상위 타입 이름이 {@code Response}로 끝나는지 검증합니다.
     */
    @ArchTest
    static final ArchRule providerResponseTypesMustEndWithResponse =
            classes().that().resideInAPackage("..v2.provider..response..")
                    .and(topLevelClasses())
                    .should().haveSimpleNameEndingWith("Response");

    /**
     * 공급사 {@code model} 패키지의 모든 최상위 타입이 최상위 {@code Request}/{@code Response}가
     * 아닌 중첩·공통 하위 모델인지 검증합니다.
     */
    @ArchTest
    static final ArchRule providerModelTypesMustNotEndWithRequestOrResponse =
            classes().that().resideInAPackage("..v2.provider..model..")
                    .and(topLevelClasses())
                    .should().haveSimpleNameNotEndingWith("Request")
                    .andShould().haveSimpleNameNotEndingWith("Response");

    /**
     * 모든 {@code @Configuration}, {@code @Service}, {@code @Component} 스테레오타입 클래스가
     * {@code "v2..."} 등 명시적 Bean 이름을 선언하지 않고 기본 Bean 이름을 사용하는지 검증합니다.
     */
    @ArchTest
    static final ArchRule springStereotypesMustNotDeclareExplicitBeanNames =
            classes().that().resideInAPackage("com.nebp.pginterface.v2..")
                    .and(springStereotypeComponents())
                    .should(notDeclareExplicitBeanName());

    /**
     * 모든 {@code @Bean} 팩토리 메서드가 명시적 Bean 이름을 선언하지 않으며 메서드명에
     * {@code v2}/{@code V2}를 포함하지 않는지 검증합니다.
     */
    @ArchTest
    static final ArchRule beanMethodsMustNotUseV2Names =
            methods().that().areDeclaredInClassesThat().resideInAPackage("com.nebp.pginterface.v2..")
                    .and().areAnnotatedWith(Bean.class)
                    .should(notDeclareExplicitOrV2BeanName());

    /**
     * 모든 {@code @ConfigurationProperties} 클래스가 {@code nebp.pg.v2.} 접두사를
     * 사용하는지 검증합니다.
     */
    @ArchTest
    static final ArchRule configurationPropertiesMustUseNebpPgV2Prefix =
            classes().that().resideInAPackage("com.nebp.pginterface.v2..")
                    .and().areAnnotatedWith(ConfigurationProperties.class)
                    .should(havePrefixStartingWithNebpPgV2());

    /**
     * 토스페이먼츠(PG사)와 토스페이(결제수단)를 명확히 구분하고 네이밍을 통일하기 위해
     * {@code v2.provider.tosspayments..} 패키지의 모든 최상위 타입 이름이 {@code TossPayments}로
     * 시작하는지 검증합니다.
     */
    @ArchTest
    static final ArchRule tossPaymentsProviderTypesMustStartWithTossPayments =
            classes().that().resideInAPackage("..v2.provider.tosspayments..")
                    .and(topLevelClasses())
                    .should().haveSimpleNameStartingWith("TossPayments");

    /**
     * 월드페이 엑세스(Worldpay Access)와 WPG 프로바이더를 명확히 구분하고 네이밍을 통일하기 위해
     * {@code v2.provider.worldpayaccess..} 패키지의 모든 최상위 타입 이름이 {@code WorldpayAccess}로
     * 시작하는지 검증합니다.
     */
    @ArchTest
    static final ArchRule worldpayAccessProviderTypesMustStartWithWorldpayAccess =
            classes().that().resideInAPackage("..v2.provider.worldpayaccess..")
                    .and(topLevelClasses())
                    .should().haveSimpleNameStartingWith("WorldpayAccess");

    /**
     * 월드페이 WPG(XML Direct) 프로바이더의 네이밍 일관성과 월드페이 엑세스와의 구분을 위해
     * {@code v2.provider.worldpaywpg..} 패키지의 모든 최상위 타입 이름이 {@code WorldpayWpg}로
     * 시작하는지 검증합니다.
     */
    @ArchTest
    static final ArchRule worldpayWpgProviderTypesMustStartWithWorldpayWpg =
            classes().that().resideInAPackage("..v2.provider.worldpaywpg..")
                    .and(topLevelClasses())
                    .should().haveSimpleNameStartingWith("WorldpayWpg");

    /**
     * 체크아웃닷컴(Checkout.com) 프로바이더의 네이밍 일관성을 위해
     * {@code v2.provider.checkoutcom..} 패키지의 모든 최상위 타입 이름이 {@code CheckoutCom}으로
     * 시작하는지 검증합니다.
     */
    @ArchTest
    static final ArchRule checkoutComProviderTypesMustStartWithCheckoutCom =
            classes().that().resideInAPackage("..v2.provider.checkoutcom..")
                    .and(topLevelClasses())
                    .should().haveSimpleNameStartingWith("CheckoutCom");

    /**
     * 오미세(Omise) 프로바이더의 네이밍 일관성을 위해
     * {@code v2.provider.omise..} 패키지의 모든 최상위 타입 이름이 {@code Omise}로
     * 시작하는지 검증합니다.
     */
    @ArchTest
    static final ArchRule omiseProviderTypesMustStartWithOmise =
            classes().that().resideInAPackage("..v2.provider.omise..")
                    .and(topLevelClasses())
                    .should().haveSimpleNameStartingWith("Omise");

    /**
     * 스트라이프(Stripe) 프로바이더의 네이밍 일관성을 위해
     * {@code v2.provider.stripe..} 패키지의 모든 최상위 타입 이름이 {@code Stripe}로
     * 시작하는지 검증합니다.
     */
    @ArchTest
    static final ArchRule stripeProviderTypesMustStartWithStripe =
            classes().that().resideInAPackage("..v2.provider.stripe..")
                    .and(topLevelClasses())
                    .should().haveSimpleNameStartingWith("Stripe");

    /**
     * 네이버페이(Naver Pay) 프로바이더의 네이밍 일관성을 위해
     * {@code v2.provider.naverpay..} 패키지의 모든 최상위 타입 이름이 {@code NaverPay}로
     * 시작하는지 검증합니다.
     */
    @ArchTest
    static final ArchRule naverPayProviderTypesMustStartWithNaverPay =
            classes().that().resideInAPackage("..v2.provider.naverpay..")
                    .and(topLevelClasses())
                    .should().haveSimpleNameStartingWith("NaverPay");

    /**
     * 페이팔(PayPal) 프로바이더의 네이밍 일관성을 위해
     * {@code v2.provider.paypal..} 패키지의 모든 최상위 타입 이름이 {@code PayPal}로
     * 시작하는지 검증합니다.
     */
    @ArchTest
    static final ArchRule payPalProviderTypesMustStartWithPayPal =
            classes().that().resideInAPackage("..v2.provider.paypal..")
                    .and(topLevelClasses())
                    .should().haveSimpleNameStartingWith("PayPal");

    /**
     * 도메인·공급사 독립적인 코어 계층({@code v2.core..})의 모든 타입 이름에
     * 불필요한 {@code Pg} 또는 {@code Provider} 접두사가 포함되지 않았는지 검증합니다.
     */
    @ArchTest
    static final ArchRule coreClassesMustNotUsePgOrProviderPrefix =
            noClasses().that().resideInAPackage("..v2.core..")
                    .should().haveSimpleNameStartingWith("Pg")
                    .orShould().haveSimpleNameStartingWith("Provider");

    /**
     * 각 PG 공급사 패키지({@code v2.provider.<pgA>..})가 다른 공급사 패키지
     * ({@code v2.provider.<pgB>..})를 직접 참조하지 않고 완전히 격리되어 있는지 검증합니다.
     */
    @ArchTest
    static final ArchRule providersMustNotDependOnOtherProviders =
            classes().that().resideInAPackage("com.nebp.pginterface.v2.provider.*..")
                    .should(notDependOnOtherProviders());

    /**
     * 중첩 클래스, 합성 클래스 및 {@code package-info}를 제외한 최상위 소스 타입만 선별하는
     * 조건자를 반환합니다.
     *
     * @return 최상위 일반 클래스 선별 조건자
     */
    private static DescribedPredicate<JavaClass> topLevelClasses() {
        return new DescribedPredicate<>("are top-level classes") {
            @Override
            public boolean test(JavaClass javaClass) {
                return !javaClass.isNestedClass()
                        && !javaClass.getModifiers().contains(JavaModifier.SYNTHETIC)
                        && !"package-info".equals(javaClass.getSimpleName());
            }
        };
    }

    /**
     * {@code @Component}, {@code @Service}, {@code @Configuration} 스테레오타입 애노테이션이
     * 선언된 클래스만 선별하는 조건자를 반환합니다.
     *
     * @return Spring 스테레오타입 컴포넌트 선별 조건자
     */
    private static DescribedPredicate<JavaClass> springStereotypeComponents() {
        return new DescribedPredicate<>("are annotated with @Component, @Service, or @Configuration") {
            @Override
            public boolean test(JavaClass javaClass) {
                return !javaClass.isAnnotation()
                        && (javaClass.isAnnotatedWith(Component.class)
                                || javaClass.isAnnotatedWith(Service.class)
                                || javaClass.isAnnotatedWith(Configuration.class));
            }
        };
    }

    /**
     * 대상 타입이 Java {@code record}이고 {@code @JsonIgnoreProperties(ignoreUnknown = true)}가
     * 설정되어 있는지 검사하는 ArchUnit 조건을 생성합니다.
     *
     * @return DTO 레코드·역직렬화 호환성 검증 조건
     */
    private static ArchCondition<JavaClass> beRecordsWithIgnoreUnknownProperties() {
        return new ArchCondition<>("be Java records annotated with @JsonIgnoreProperties(ignoreUnknown = true)") {
            @Override
            public void check(JavaClass item, ConditionEvents events) {
                if (!item.reflect().isRecord()) {
                    events.add(SimpleConditionEvent.violated(item, item.getName() + " must be a Java record"));
                }
                if (!item.isAnnotatedWith(JsonIgnoreProperties.class)) {
                    events.add(SimpleConditionEvent.violated(
                            item,
                            item.getName() + " must be annotated with @JsonIgnoreProperties(ignoreUnknown = true)"
                    ));
                } else {
                    JsonIgnoreProperties annotation = item.getAnnotationOfType(JsonIgnoreProperties.class);
                    if (!annotation.ignoreUnknown()) {
                        events.add(SimpleConditionEvent.violated(
                                item,
                                item.getName() + " must set ignoreUnknown = true on @JsonIgnoreProperties"
                        ));
                    }
                }
            }
        };
    }

    /**
     * 스테레오타입 클래스가 명시적 Spring Bean 이름을 선언하지 않고 기본 Bean 이름을 사용하는지
     * 검사하는 ArchUnit 조건을 생성합니다.
     *
     * @return 명시적 Bean 이름 미사용 검증 조건
     */
    private static ArchCondition<JavaClass> notDeclareExplicitBeanName() {
        return new ArchCondition<>("not specify an explicit Spring bean name") {
            @Override
            public void check(JavaClass item, ConditionEvents events) {
                String beanName = "";
                if (item.isAnnotatedWith(Configuration.class)) {
                    beanName = item.getAnnotationOfType(Configuration.class).value();
                } else if (item.isAnnotatedWith(Service.class)) {
                    beanName = item.getAnnotationOfType(Service.class).value();
                } else if (item.isAnnotatedWith(Component.class)) {
                    beanName = item.getAnnotationOfType(Component.class).value();
                }
                if (beanName != null && !beanName.isEmpty()) {
                    events.add(SimpleConditionEvent.violated(
                            item,
                            item.getName() + " must not declare an explicit Spring bean name, got: '"
                                    + beanName + "'"
                    ));
                }
            }
        };
    }

    /**
     * {@code @Bean} 팩토리 메서드가 명시적 Bean 이름을 선언하지 않으며 메서드명에
     * {@code v2}/{@code V2}를 포함하지 않는지 검사하는 ArchUnit 조건을 생성합니다.
     *
     * @return {@code @Bean} 메서드 기본 네이밍 검증 조건
     */
    private static ArchCondition<JavaMethod> notDeclareExplicitOrV2BeanName() {
        return new ArchCondition<>("not declare an explicit @Bean name or contain 'v2' in method name") {
            @Override
            public void check(JavaMethod item, ConditionEvents events) {
                Bean bean = item.getAnnotationOfType(Bean.class);
                if (bean.name().length > 0 || bean.value().length > 0) {
                    events.add(SimpleConditionEvent.violated(
                            item,
                            item.getFullName() + " must not declare an explicit @Bean name; use default method bean name"
                    ));
                }
                String methodName = item.getName();
                if (methodName.contains("v2") || methodName.contains("V2")) {
                    events.add(SimpleConditionEvent.violated(
                            item,
                            item.getFullName() + " must not contain 'v2' in @Bean method name"
                    ));
                }
            }
        };
    }

    /**
     * {@code @ConfigurationProperties}의 {@code prefix} 또는 {@code value}가
     * {@code nebp.pg.v2.}로 시작하는지 검사하는 ArchUnit 조건을 생성합니다.
     *
     * @return 프로퍼티 접두사 검증 조건
     */
    private static ArchCondition<JavaClass> havePrefixStartingWithNebpPgV2() {
        return new ArchCondition<>("declare @ConfigurationProperties prefix starting with 'nebp.pg.v2.'") {
            @Override
            public void check(JavaClass item, ConditionEvents events) {
                ConfigurationProperties props = item.getAnnotationOfType(ConfigurationProperties.class);
                String prefix = (props.prefix() != null && !props.prefix().isBlank())
                        ? props.prefix()
                        : props.value();
                if (prefix == null || !prefix.startsWith("nebp.pg.v2.")) {
                    events.add(SimpleConditionEvent.violated(
                            item,
                            item.getName() + " must declare prefix starting with 'nebp.pg.v2.', got: '"
                                    + prefix + "'"
                    ));
                }
            }
        };
    }

    /**
     * 한 PG 공급사 패키지의 클래스가 다른 PG 공급사 패키지의 클래스에 직접 의존하지 않도록
     * 검사하는 ArchUnit 조건을 생성합니다.
     *
     * @return 프로바이더 간 상호 의존 금지 검증 조건
     */
    private static ArchCondition<JavaClass> notDependOnOtherProviders() {
        return new ArchCondition<>("not depend on classes from another provider package") {
            @Override
            public void check(JavaClass item, ConditionEvents events) {
                String sourceProvider = extractProviderName(item.getPackageName());
                if (sourceProvider == null) {
                    return;
                }
                for (Dependency dependency : item.getDirectDependenciesFromSelf()) {
                    String targetProvider = extractProviderName(dependency.getTargetClass().getPackageName());
                    if (targetProvider != null && !sourceProvider.equals(targetProvider)) {
                        events.add(SimpleConditionEvent.violated(
                                item,
                                item.getName() + " (" + sourceProvider + ") must not depend on "
                                        + dependency.getTargetClass().getName() + " (" + targetProvider + ")"
                        ));
                    }
                }
            }
        };
    }

    /**
     * 패키지명에서 {@code com.nebp.pginterface.v2.provider.} 직후의 단일 공급사 식별자명을 추출합니다.
     *
     * @param packageName 검사할 패키지 전체 이름
     * @return 공급사 식별자명(공급사 하위 패키지가 아니면 {@code null})
     */
    private static String extractProviderName(String packageName) {
        String prefix = "com.nebp.pginterface.v2.provider.";
        if (packageName == null || !packageName.startsWith(prefix)) {
            return null;
        }
        String remainder = packageName.substring(prefix.length());
        if (remainder.isEmpty()) {
            return null;
        }
        int dotIndex = remainder.indexOf('.');
        return (dotIndex >= 0) ? remainder.substring(0, dotIndex) : remainder;
    }
}
