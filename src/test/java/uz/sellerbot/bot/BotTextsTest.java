package uz.sellerbot.bot;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BotTextsTest {

    @Test
    void russianOnlyWhenTelegramSaysRu() {
        assertThat(BotTexts.welcome("ru", "Ali")).startsWith("Здравствуйте, Ali");
        assertThat(BotTexts.welcome("uz", "Ali")).startsWith("Assalomu alaykum, Ali");
        assertThat(BotTexts.welcome(null, null)).startsWith("Assalomu alaykum!");
        assertThat(BotTexts.openApp("en")).isEqualTo("Ilovani ochish");
    }
}
