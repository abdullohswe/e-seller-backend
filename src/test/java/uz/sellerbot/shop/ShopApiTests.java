package uz.sellerbot.shop;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import uz.sellerbot.auth.InitDataSigner;
import uz.sellerbot.crypto.TokenCrypto;
import uz.sellerbot.uzum.UzumApiException;
import uz.sellerbot.uzum.UzumClient;
import uz.sellerbot.uzum.UzumShop;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ShopApiTests {

    static final String BOT_TOKEN = "123456:TEST-TOKEN"; // same as application-test.yml

    @Autowired TestRestTemplate http;
    @Autowired JdbcTemplate jdbc;
    @Autowired TokenCrypto crypto;
    @MockitoBean UzumClient uzum;

    @BeforeEach
    void clean() {
        jdbc.update("DELETE FROM shops");
        jdbc.update("DELETE FROM users");
    }

    HttpHeaders as(long userId) {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        h.set("X-Telegram-Init-Data", InitDataSigner.sign(BOT_TOKEN, Instant.now().getEpochSecond(),
                InitDataSigner.user(userId, "Ali", "ru")));
        return h;
    }

    ResponseEntity<String> call(HttpMethod method, String path, String body, HttpHeaders headers) {
        return http.exchange(path, method, new HttpEntity<>(body, headers), String.class);
    }

    @Test
    void apiNeedsTelegramLogin() {
        assertThat(call(HttpMethod.GET, "/api/me", null, new HttpHeaders()).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        HttpHeaders bad = new HttpHeaders();
        bad.set("X-Telegram-Init-Data", "user=%7B%22id%22%3A1%7D&auth_date=1&hash=abc");
        assertThat(call(HttpMethod.GET, "/api/shops", null, bad).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(call(HttpMethod.GET, "/api/health", null, new HttpHeaders()).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void firstVisitCreatesUserWithTelegramLanguage() {
        ResponseEntity<String> me = call(HttpMethod.GET, "/api/me", null, as(42));
        assertThat(me.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(me.getBody()).contains("\"telegramId\":42", "\"language\":\"ru\"", "\"plan\":\"FREE\"", "\"shops\":[]");
    }

    @Test
    void manyFirstRequestsAtOnceDoNotFail() throws Exception {
        // The mini app sends several requests on open; the first ones race to create the user.
        var pool = java.util.concurrent.Executors.newFixedThreadPool(8);
        var calls = new java.util.ArrayList<java.util.concurrent.Future<HttpStatus>>();
        for (int i = 0; i < 8; i++) {
            calls.add(pool.submit(() -> (HttpStatus) call(HttpMethod.GET, "/api/me", null, as(42)).getStatusCode()));
        }
        for (var c : calls) assertThat(c.get()).isEqualTo(HttpStatus.OK);
        pool.shutdown();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM users", Integer.class)).isEqualTo(1);
    }

    @Test
    void connectSavesShopsWithEncryptedToken() {
        when(uzum.getShops("real-token")).thenReturn(List.of(new UzumShop(1001, "My Shop"), new UzumShop(1002, "Second")));

        ResponseEntity<String> res = call(HttpMethod.POST, "/api/shops/connect", "{\"apiToken\":\" real-token \"}", as(42));

        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getBody()).contains("My Shop", "Second").doesNotContain("real-token");
        String stored = jdbc.queryForObject("SELECT api_token_enc FROM shops WHERE uzum_shop_id = 1001", String.class);
        assertThat(stored).isNotEqualTo("real-token");
        assertThat(crypto.decrypt(stored)).isEqualTo("real-token");

        // Connecting again does not duplicate
        call(HttpMethod.POST, "/api/shops/connect", "{\"apiToken\":\"real-token\"}", as(42));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM shops", Integer.class)).isEqualTo(2);
    }

    @Test
    void badTokenGivesClearError() {
        when(uzum.getShops(anyString())).thenThrow(new UzumApiException(404, "Token not found"));
        ResponseEntity<String> res = call(HttpMethod.POST, "/api/shops/connect", "{\"apiToken\":\"wrong\"}", as(42));
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(res.getBody()).contains("invalid_token");
    }

    @Test
    void emptyTokenIsRejected() {
        assertThat(call(HttpMethod.POST, "/api/shops/connect", "{\"apiToken\":\"\"}", as(42)).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void userCanRemoveOnlyOwnShop() {
        when(uzum.getShops("t")).thenReturn(List.of(new UzumShop(1001, "My Shop")));
        call(HttpMethod.POST, "/api/shops/connect", "{\"apiToken\":\"t\"}", as(42));
        long id = jdbc.queryForObject("SELECT id FROM shops", Long.class);

        assertThat(call(HttpMethod.DELETE, "/api/shops/" + id, null, as(99)).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(call(HttpMethod.DELETE, "/api/shops/" + id, null, as(42)).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM shops", Integer.class)).isZero();
    }
}
