package uz.sellerbot.uzum;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HttpUzumClientTest {

    final ObjectMapper json = new ObjectMapper();

    @Test
    void parsesArrayAndWrappedShapes() throws Exception {
        assertThat(HttpUzumClient.parseShops(json.readTree("[{\"id\":1,\"name\":\"A\"}]")))
                .containsExactly(new UzumShop(1, "A"));
        assertThat(HttpUzumClient.parseShops(json.readTree("{\"payload\":[{\"shopId\":2,\"shopTitle\":\"B\"}]}")))
                .containsExactly(new UzumShop(2, "B"));
        assertThat(HttpUzumClient.parseShops(json.readTree("{\"payload\":[{\"id\":3}]}")))
                .containsExactly(new UzumShop(3, "3"));
        assertThat(HttpUzumClient.parseShops(json.readTree("{}"))).isEmpty();
    }
}
