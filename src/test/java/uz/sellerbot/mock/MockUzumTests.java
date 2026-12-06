package uz.sellerbot.mock;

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

import static org.assertj.core.api.Assertions.assertThat;

/** Dev profile: the real backend talks over HTTP to the fake Uzum server, and the browser needs no Telegram login. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT, properties = "server.port=18089")
@ActiveProfiles({"test", "dev"})
class MockUzumTests {

    @Autowired TestRestTemplate http;
    @Autowired JdbcTemplate jdbc;
    @Autowired MockUzumStore store;

    @BeforeEach
    void clean() {
        jdbc.update("DELETE FROM shops");
        jdbc.update("DELETE FROM users");
        store.reset();
    }

    ResponseEntity<String> call(HttpMethod method, String path, String body, String auth) {
        HttpHeaders h = new HttpHeaders();
        h.setContentType(MediaType.APPLICATION_JSON);
        if (auth != null) h.set("Authorization", auth);
        return http.exchange(path, method, new HttpEntity<>(body, h), String.class);
    }

    @Test
    void browserWithoutTelegramLogsInAsTestUser() {
        ResponseEntity<String> me = call(HttpMethod.GET, "/api/me", null, null);
        assertThat(me.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(me.getBody()).contains("\"telegramId\":100000001");
    }

    @Test
    void connectShopThroughMock() {
        ResponseEntity<String> res = call(HttpMethod.POST, "/api/shops/connect", "{\"apiToken\":\"test-token\"}", null);
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getBody()).contains("Demo Kiyim Do'koni", "Demo Gadgets");

        assertThat(call(HttpMethod.POST, "/api/shops/connect", "{\"apiToken\":\"wrong\"}", null).getBody())
                .contains("invalid_token");
        assertThat(call(HttpMethod.POST, "/api/shops/connect", "{\"apiToken\":\"test-token-empty\"}", null).getBody())
                .contains("no_shops");
        ResponseEntity<String> down = call(HttpMethod.POST, "/api/shops/connect", "{\"apiToken\":\"test-token-down\"}", null);
        assertThat(down.getStatusCode()).isEqualTo(HttpStatus.BAD_GATEWAY);
    }

    @Test
    void stockCanBeChanged() {
        String path = "/mock-uzum/api/seller-openapi/v1/product/shop/1001?page=0&size=100";
        assertThat(call(HttpMethod.GET, path, null, "test-token").getBody())
                .contains("\"skuId\":2001011", "\"quantityActive\":40");
        assertThat(call(HttpMethod.GET, path, null, "test-token-one").getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        call(HttpMethod.POST, "/mock-uzum/control/stock", "{\"skuId\":2001011,\"fbo\":0}", null);
        assertThat(call(HttpMethod.GET, path, null, "test-token").getBody()).contains("\"quantityActive\":0,\"quantityFbs\":12");
    }

    @Test
    void reviewsAndQuestionsNeedCabinetToken() {
        String reviews = "/mock-uzum/api/seller/product-reviews?shopId=1002";
        assertThat(call(HttpMethod.GET, reviews, null, "test-token").getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(call(HttpMethod.GET, reviews, null, "Bearer test-cabinet").getBody()).contains("Jasur");

        ResponseEntity<String> added = call(HttpMethod.POST, "/mock-uzum/control/reviews",
                "{\"shopId\":1002,\"rating\":1,\"text\":\"Yangi sharh\"}", null);
        assertThat(added.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        // Newest first
        assertThat(call(HttpMethod.GET, reviews, null, "Bearer test-cabinet").getBody()).startsWith("{\"payload\":[{\"reviewId\"")
                .contains("Yangi sharh");

        long id = store.questions(1002).get(0).id;
        assertThat(call(HttpMethod.POST, "/mock-uzum/api/seller/questions/" + id + "/answer",
                "{\"content\":\"Ha, mos keladi\"}", "Bearer test-cabinet").getBody()).contains("Ha, mos keladi");
    }
}
