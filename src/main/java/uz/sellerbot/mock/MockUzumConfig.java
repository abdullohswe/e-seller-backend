package uz.sellerbot.mock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("dev")
public class MockUzumConfig {

    private static final Logger log = LoggerFactory.getLogger(MockUzumConfig.class);

    @Bean
    MockUzumStore mockUzumStore(@Value("${server.port:8080}") int port) {
        log.warn("DEV MODE: fake Uzum server on http://localhost:{}/mock-uzum (see /mock-uzum/control). Never use the dev profile in production.", port);
        return new MockUzumStore();
    }
}
