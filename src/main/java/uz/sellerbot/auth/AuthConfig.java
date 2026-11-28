package uz.sellerbot.auth;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import uz.sellerbot.config.AppProperties;
import uz.sellerbot.user.UserService;

import java.time.Clock;
import java.time.Duration;
import java.util.List;

@Configuration
public class AuthConfig implements WebMvcConfigurer {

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

    @Bean
    FilterRegistrationBean<TelegramAuthFilter> telegramAuthFilter(InitDataValidator validator, UserService users) {
        FilterRegistrationBean<TelegramAuthFilter> reg = new FilterRegistrationBean<>(new TelegramAuthFilter(validator, users));
        reg.addUrlPatterns("/api/*");
        return reg;
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(new CurrentUserResolver());
    }
}
