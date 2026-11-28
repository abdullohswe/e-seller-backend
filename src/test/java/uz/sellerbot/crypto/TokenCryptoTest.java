package uz.sellerbot.crypto;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TokenCryptoTest {

    final TokenCrypto crypto = new TokenCrypto("a-very-secret-key-that-is-32-chars-long");

    @Test
    void encryptsAndDecrypts() {
        String enc = crypto.encrypt("uzum-token-123");
        assertThat(enc).doesNotContain("uzum-token-123");
        assertThat(crypto.decrypt(enc)).isEqualTo("uzum-token-123");
    }

    @Test
    void sameTextGivesDifferentCiphertext() {
        assertThat(crypto.encrypt("x")).isNotEqualTo(crypto.encrypt("x"));
    }

    @Test
    void otherKeyCannotDecrypt() {
        String enc = crypto.encrypt("secret");
        TokenCrypto other = new TokenCrypto("another-secret-key-that-is-32-chars!!");
        assertThatThrownBy(() -> other.decrypt(enc)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shortKeyIsRefused() {
        assertThatThrownBy(() -> new TokenCrypto("short")).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new TokenCrypto((String) null)).isInstanceOf(IllegalStateException.class);
    }
}
