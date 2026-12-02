package team.dedica.config.functions;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.event.ApplicationEnvironmentPreparedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.mock.env.MockEnvironment;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URL;
import java.util.Collections;
import java.util.List;
import java.util.Properties;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FunctionsPropertySourceApplicationListenerTest {

    /// System under test.
    private FunctionsPropertySourceApplicationListener listener;

    @BeforeEach
    void setup() {
        listener = new FunctionsPropertySourceApplicationListener();
    }

    @Test
    void registersPropertySource() {
        final MockEnvironment environment = new MockEnvironment();

        listener.onApplicationEvent(eventFor(environment));

        assertThat(environment.getPropertySources())
            .as("%s has not been registered.", FunctionsPropertySource.class.getSimpleName())
            .hasAtLeastOneElementOfType(FunctionsPropertySource.class);
    }

    @Test
    void registersPropertySourceOnlyOnceEvenIfCalledMultipleTimes() {
        final MockEnvironment environment = new MockEnvironment();
        final ApplicationEnvironmentPreparedEvent event = eventFor(environment);

        listener.onApplicationEvent(event);
        listener.onApplicationEvent(event);

        assertThat(environment.getPropertySources())
            .as("%s should be registered exactly once.", FunctionsPropertySource.class.getSimpleName())
            .satisfiesOnlyOnce(propertySource -> assertThat(propertySource).isInstanceOf(FunctionsPropertySource.class));
    }

    /// Verifies that the library is actually activated by Spring Boot, which only happens
    /// if the listener is listed in `META-INF/spring.factories` under the right key.
    ///
    /// All files with that name are inspected, because other libraries (e.g. Spring Boot itself)
    /// ship their own `spring.factories` and the class loader does not guarantee an order.
    @Test
    void isRegisteredInSpringFactories() throws IOException {
        final List<URL> springFactoriesFiles = Collections.list(
            getClass().getClassLoader().getResources("META-INF/spring.factories")
        );

        assertThat(springFactoriesFiles)
            .as("META-INF/spring.factories is missing.")
            .isNotEmpty();

        assertThat(springFactoriesFiles.stream()
            .flatMap(file -> registeredListeners(file).stream())
            .toList())
            .as(
                "The listener must be registered as '%s', as that key is identical in Spring Boot 3 and 4.",
                ApplicationListener.class.getName()
            )
            .contains(FunctionsPropertySourceApplicationListener.class.getName());
    }

    /// Returns the listeners that the given `spring.factories` file registers for [ApplicationListener].
    private static List<String> registeredListeners(final URL springFactoriesFile) {
        final Properties springFactories = new Properties();
        try (InputStream resource = springFactoriesFile.openStream()) {
            springFactories.load(resource);
        } catch (final IOException exception) {
            throw new UncheckedIOException("%s cannot be read.".formatted(springFactoriesFile), exception);
        }

        return Stream.of(springFactories.getProperty(ApplicationListener.class.getName(), "").split(","))
            .map(String::trim)
            .filter(listener -> !listener.isEmpty())
            .toList();
    }

    @SuppressWarnings({
        // We are currently not interested in the exact order value.
        // It is enough if the call does not fail.
        "ResultOfMethodCallIgnored"
    })
    @Test
    void providesOrder() {
        assertThatCode(() -> listener.getOrder())
            .doesNotThrowAnyException();
    }

    /// Creates an event for the given environment.
    ///
    /// The event is mocked, because its constructor differs between Spring Boot 3 and 4.
    private static ApplicationEnvironmentPreparedEvent eventFor(final MockEnvironment environment) {
        final ApplicationEnvironmentPreparedEvent event = mock(ApplicationEnvironmentPreparedEvent.class);
        when(event.getEnvironment()).thenReturn(environment);
        return event;
    }
}
