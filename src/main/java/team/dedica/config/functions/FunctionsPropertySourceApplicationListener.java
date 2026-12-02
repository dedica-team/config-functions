package team.dedica.config.functions;

import jakarta.annotation.Nonnull;
import org.springframework.boot.context.event.ApplicationEnvironmentPreparedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.Ordered;
import org.springframework.core.env.MutablePropertySources;
import org.springframework.core.env.PropertySource;

/// Registers the [FunctionsPropertySource] in the application environment.
///
/// This is implemented as an [ApplicationListener] instead of an `EnvironmentPostProcessor`,
/// because the `EnvironmentPostProcessor` interface moved from `org.springframework.boot.env`
/// to `org.springframework.boot` in Spring Boot 4 (and the old one was removed in 4.2).
/// A single class cannot implement both, so the same artifact could not support
/// Spring Boot 3 and 4 at the same time. The `org.springframework.context.ApplicationListener`
/// key, in contrast, is identical in both generations and still part of Spring Boot's
/// documented `spring.factories` mechanism.
///
/// This listener must be registered as `org.springframework.context.ApplicationListener`
/// in `src/main/resources/META-INF/spring.factories` to become active.
///
/// @see FunctionsPropertySource
public class FunctionsPropertySourceApplicationListener
    implements ApplicationListener<ApplicationEnvironmentPreparedEvent>, Ordered {

    /// The default order of this listener.
    ///
    /// [Ordered#LOWEST_PRECEDENCE] keeps the [FunctionsPropertySource] at the lowest-precedence
    /// position, so it never overrides properties from other sources.
    private static final int ORDER = Ordered.LOWEST_PRECEDENCE;

    @Override
    public void onApplicationEvent(@Nonnull final ApplicationEnvironmentPreparedEvent event) {
        final MutablePropertySources sources = event.getEnvironment().getPropertySources();
        final PropertySource<?> existing = sources.get(FunctionsPropertySource.FUNCTIONS_PROPERTY_SOURCE_NAME);
        if (existing != null) {
            return;
        }
        sources.addLast(new FunctionsPropertySource());
    }

    @Override
    public int getOrder() {
        return ORDER;
    }
}
