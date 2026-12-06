package uz.sellerbot.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import uz.sellerbot.config.AppProperties;
import uz.sellerbot.user.UserService;

import java.time.Clock;
import java.time.Duration;
import java.util.List;

@Configuration
public class AuthConfig implements WebMvcConfigurer {

    public static final long DEV_USER_ID = 100_000_001L;
    private static final Logger log = LoggerFactory.getLogger(AuthConfig.class);

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    InitDataValidator initDataValidator(AppProperties props, Clock clock) {
        String token = props.telegram().botToken() == null ? "" : props.telegram().botToken();
        // Sessions expire after 24 hours (NFR-7).
        return new InitDataValidator(token, Duration.ofHours(24), clock);
    }

    /**
     * app.dev-login=true (set by the "dev" profile): requests without Telegram initData
     * log in as a fixed test user, so the mini app works in a normal browser.
     */
    @Bean
    FilterRegistrationBean<TelegramAuthFilter> telegramAuthFilter(InitDataValidator validator, UserService users,
                                                                  @Value("${app.dev-login:false}") boolean devLogin,
                                                                  Environment env) {
        TelegramUser devUser = null;
        // Needs the "dev" profile too, so one stray env variable cannot turn it on in production.
        if (devLogin && env.acceptsProfiles(Profiles.of("dev"))) {
            devUser = new TelegramUser(DEV_USER_ID, "Test seller", "test_seller", "uz");
            log.warn("DEV LOGIN ON: /api calls without Telegram initData act as test user {}. Never use in production.", DEV_USER_ID);
        }
        FilterRegistrationBean<TelegramAuthFilter> reg = new FilterRegistrationBean<>(new TelegramAuthFilter(validator, users, devUser));
        reg.addUrlPatterns("/api/*");
        return reg;
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(new CurrentUserResolver());
    }
}
