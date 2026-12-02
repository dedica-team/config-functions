package team.dedica.config.functions;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;

import static org.assertj.core.api.Assertions.assertThat;

/// Verifies that the library is activated by Spring Boot itself, i.e. that Spring Boot picks up
/// the [FunctionsPropertySourceApplicationListener] from `META-INF/spring.factories`
/// and that `fn.` function calls in the application configuration are resolved.
class FunctionsPropertySourceActivationTest {

    /// Minimal application configuration.
    ///
    /// Contains no auto-configuration on purpose, so the test needs no further dependencies.
    @Configuration
    static class TestConfiguration {

        /// Needed to resolve `${...}` expressions in [#testBean(String)].
        @Bean
        static PropertySourcesPlaceholderConfigurer propertySourcesPlaceholderConfigurer() {
            return new PropertySourcesPlaceholderConfigurer();
        }

        @Bean
        TestBean testBean(@Value("${fn.firstNonEmpty(, a, b)}") final String value) {
            return new TestBean(value);
        }
    }

    /// Receives the resolved configuration value.
    record TestBean(String value) {
    }

    @Test
    void resolvesFunctionCallInApplicationConfiguration() {
        try (ConfigurableApplicationContext applicationContext = new SpringApplication(TestConfiguration.class)
            .run("--spring.main.banner-mode=off")
        ) {
            assertThat(applicationContext.getEnvironment().getPropertySources())
                .as("%s has not been registered.", FunctionsPropertySource.class.getSimpleName())
                .hasAtLeastOneElementOfType(FunctionsPropertySource.class);

            assertThat(applicationContext.getBean(TestBean.class).value())
                .as("The function call should have been resolved from the application configuration.")
                .isEqualTo("a");
        }
    }
}
