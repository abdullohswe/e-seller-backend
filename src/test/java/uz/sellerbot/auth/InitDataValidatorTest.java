package uz.sellerbot.auth;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class InitDataValidatorTest {

    static final String TOKEN = "123456:ABC";
    static final Instant NOW = Instant.parse("2026-11-28T12:00:00Z");
    final InitDataValidator validator = new InitDataValidator(TOKEN, Duration.ofHours(24), Clock.fixed(NOW, ZoneOffset.UTC));

    String data(long authDate) {
        return InitDataSigner.sign(TOKEN, authDate, InitDataSigner.user(42, "Ali", "ru"));
    }

    @Test
    void acceptsGenuineData() {
        var user = validator.validate(data(NOW.getEpochSecond() - 60)).orElseThrow();
        assertThat(user.id()).isEqualTo(42);
        assertThat(user.firstName()).isEqualTo("Ali");
        assertThat(user.languageCode()).isEqualTo("ru");
    }

    @Test
    void rejectsTamperedData() {
        String tampered = data(NOW.getEpochSecond()).replace("%3A42", "%3A43");
        assertThat(tampered).isNotEqualTo(data(NOW.getEpochSecond()));
        assertThat(validator.validate(tampered)).isEmpty();
    }

    @Test
    void rejectsOtherBotToken() {
        String other = InitDataSigner.sign("999:OTHER", NOW.getEpochSecond(), InitDataSigner.user(42, "Ali", "ru"));
        assertThat(validator.validate(other)).isEmpty();
    }

    @Test
    void rejectsOldData() {
        assertThat(validator.validate(data(NOW.getEpochSecond() - Duration.ofHours(25).toSeconds()))).isEmpty();
    }

    @Test
    void rejectsEmptyOrBroken() {
        assertThat(validator.validate(null)).isEmpty();
        assertThat(validator.validate("")).isEmpty();
        assertThat(validator.validate("user=%7B%7D&auth_date=1")).isEmpty();
        assertThat(validator.validate("auth_date=1&hash=zz")).isEmpty();
    }
}
