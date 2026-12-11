package com.nebp.pginterface.v2;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.tngtech.archunit.base.DescribedPredicate;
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
 * {@code com.nebp.pginterface.v2} 라이브러리의 아키텍처 경계, Bean 네이밍 격리,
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
     * 공급사 DTO 패키지의 모든 최상위 타입이 Java {@code record}이며
     * {@code @JsonIgnoreProperties(ignoreUnknown = true)}를 선언했는지 검증합니다.
     */
    @ArchTest
    static final ArchRule providerDtosMustBeRecordsWithIgnoreUnknown =
            classes().that().resideInAPackage("..v2.provider..dto..")
                    .and(topLevelClasses())
                    .should(beRecordsWithIgnoreUnknownProperties());

    /**
     * 모든 {@code @Configuration}, {@code @Service}, {@code @Component} Bean 클래스가
     * {@code v2}로 시작하는 명시적 Bean 이름을 지정했는지 검증합니다.
     */
    @ArchTest
    static final ArchRule springBeansMustUseExplicitV2Names =
            classes().that().resideInAPackage("com.nebp.pginterface.v2..")
                    .and(springStereotypeComponents())
                    .should(haveExplicitBeanNameStartingWithV2());

    /**
     * 모든 {@code @Bean} 팩토리 메서드가 {@code v2}로 시작하는 명시적 Bean 이름을
     * 선언했는지 검증합니다.
     */
    @ArchTest
    static final ArchRule beanMethodsMustUseExplicitV2Names =
            methods().that().areDeclaredInClassesThat().resideInAPackage("com.nebp.pginterface.v2..")
                    .and().areAnnotatedWith(Bean.class)
                    .should(haveExplicitBeanMethodNameStartingWithV2());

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
     * 스테레오타입 클래스가 {@code v2}로 시작하는 명시적 Spring Bean 이름을 선언했는지
     * 검사하는 ArchUnit 조건을 생성합니다.
     *
     * @return 명시적 Bean 이름 접두사 검증 조건
     */
    private static ArchCondition<JavaClass> haveExplicitBeanNameStartingWithV2() {
        return new ArchCondition<>("specify an explicit Spring bean name starting with 'v2'") {
            @Override
            public void check(JavaClass item, ConditionEvents events) {
                String beanName = null;
                if (item.isAnnotatedWith(Configuration.class)) {
                    beanName = item.getAnnotationOfType(Configuration.class).value();
                } else if (item.isAnnotatedWith(Service.class)) {
                    beanName = item.getAnnotationOfType(Service.class).value();
                } else if (item.isAnnotatedWith(Component.class)) {
                    beanName = item.getAnnotationOfType(Component.class).value();
                }
                if (beanName == null || !beanName.startsWith("v2")) {
                    events.add(SimpleConditionEvent.violated(
                            item,
                            item.getName() + " must declare explicit Spring bean name starting with 'v2', got: '"
                                    + beanName + "'"
                    ));
                }
            }
        };
    }

    /**
     * {@code @Bean} 메서드가 {@code v2}로 시작하는 명시적 Bean 이름을 지정했는지 검사하는
     * ArchUnit 조건을 생성합니다.
     *
     * @return {@code @Bean} 메서드명 접두사 검증 조건
     */
    private static ArchCondition<JavaMethod> haveExplicitBeanMethodNameStartingWithV2() {
        return new ArchCondition<>("declare an explicit @Bean name or value starting with 'v2'") {
            @Override
            public void check(JavaMethod item, ConditionEvents events) {
                Bean bean = item.getAnnotationOfType(Bean.class);
                String[] names = bean.name().length > 0 ? bean.name() : bean.value();
                boolean valid = names.length > 0;
                for (String name : names) {
                    if (name == null || !name.startsWith("v2")) {
                        valid = false;
                        break;
                    }
                }
                if (!valid) {
                    events.add(SimpleConditionEvent.violated(
                            item,
                            item.getFullName() + " must declare @Bean(\"v2...\") explicit bean name"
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
}
