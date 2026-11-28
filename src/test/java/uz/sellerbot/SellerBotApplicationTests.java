package uz.sellerbot;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Starts the whole app against a real PostgreSQL (DATABASE_URL, default localhost:5432/uzum).
 * Checks Flyway created the schema and the health endpoint answers.
 * The bot does not start in tests (app.telegram.bot-enabled=false).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class SellerBotApplicationTests {

    @Autowired TestRestTemplate http;
    @Autowired JdbcTemplate jdbc;

    @Test
    void schemaIsCreatedAndHealthWorks() {
        List<String> tables = jdbc.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE table_schema = 'public'", String.class);
        assertThat(tables).contains("users", "shops", "sku_stock", "reviews", "questions", "alerts_log");

        String body = http.getForObject("/api/health", String.class);
        assertThat(body).contains("\"status\":\"ok\"");
    }
}
