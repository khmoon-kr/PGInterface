package com.nebp.pginterface.v2;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMethod;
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

@AnalyzeClasses(
        packages = "com.nebp.pginterface.v2",
        importOptions = ImportOption.DoNotIncludeTests.class
)
class PgArchitectureTest {

    @ArchTest
    static final ArchRule classNamesMustNotContainV2 =
            classes().that().resideInAPackage("com.nebp.pginterface.v2..")
                    .should().haveSimpleNameNotContaining("V2")
                    .andShould().haveSimpleNameNotContaining("v2");

    @ArchTest
    static final ArchRule coreMustNotDependOnProviders =
            noClasses().that().resideInAPackage("..v2.core..")
                    .should().dependOnClassesThat().resideInAPackage("..v2.provider..");

    @ArchTest
    static final ArchRule prohibitedHttpClientsMustNotBeUsed =
            noClasses().that().resideInAPackage("com.nebp.pginterface.v2..")
                    .should().dependOnClassesThat().haveFullyQualifiedName("org.springframework.web.client.RestTemplate")
                    .orShould().dependOnClassesThat().resideInAnyPackage(
                            "org.springframework.web.reactive.function.client..",
                            "org.springframework.cloud.openfeign.."
                    );

    @ArchTest
    static final ArchRule providerDtosMustBeRecordsWithIgnoreUnknown =
            classes().that().resideInAPackage("..v2.provider..dto..")
                    .and(topLevelClasses())
                    .should(beRecordsWithIgnoreUnknownProperties());

    @ArchTest
    static final ArchRule springBeansMustUseExplicitV2Names =
            classes().that().resideInAPackage("com.nebp.pginterface.v2..")
                    .and(springStereotypeComponents())
                    .should(haveExplicitBeanNameStartingWithV2());

    @ArchTest
    static final ArchRule beanMethodsMustUseExplicitV2Names =
            methods().that().areDeclaredInClassesThat().resideInAPackage("com.nebp.pginterface.v2..")
                    .and().areAnnotatedWith(Bean.class)
                    .should(haveExplicitBeanMethodNameStartingWithV2());

    @ArchTest
    static final ArchRule configurationPropertiesMustUseNebpPgV2Prefix =
            classes().that().resideInAPackage("com.nebp.pginterface.v2..")
                    .and().areAnnotatedWith(ConfigurationProperties.class)
                    .should(havePrefixStartingWithNebpPgV2());

    private static DescribedPredicate<JavaClass> topLevelClasses() {
        return new DescribedPredicate<>("are top-level classes") {
            @Override
            public boolean test(JavaClass javaClass) {
                return !javaClass.isNestedClass();
            }
        };
    }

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
