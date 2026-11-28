package uz.sellerbot.uzum;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.ArrayList;
import java.util.List;

/**
 * Calls https://api-seller.uzum.uz/api/seller-openapi.
 * Auth header is the raw token, no "Bearer" (with Bearer Uzum answers 404 "Token not found").
 * Response field names follow the community guide; verify against the official Swagger.
 */
@Component
public class HttpUzumClient implements UzumClient {

    private final RestClient http;

    public HttpUzumClient(RestClient.Builder builder,
                          @Value("${app.uzum.base-url:https://api-seller.uzum.uz/api/seller-openapi}") String baseUrl) {
        this.http = builder.baseUrl(baseUrl).build();
    }

    @Override
    public List<UzumShop> getShops(String apiToken) {
        JsonNode body;
        try {
            body = http.get()
                    .uri("/v1/shops")
                    .header("Authorization", apiToken)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientResponseException e) {
            throw new UzumApiException(e.getStatusCode().value(), e.getResponseBodyAsString());
        }
        return parseShops(body);
    }

    /** Accepts a plain array or {payload: [...]} / {shops: [...]}; id or shopId; name or shopTitle. */
    static List<UzumShop> parseShops(JsonNode body) {
        JsonNode list = body;
        if (body != null && body.isObject()) {
            list = body.has("payload") ? body.get("payload") : body.get("shops");
        }
        List<UzumShop> shops = new ArrayList<>();
        if (list == null || !list.isArray()) return shops;
        for (JsonNode s : list) {
            JsonNode id = s.has("id") ? s.get("id") : s.get("shopId");
            if (id == null || id.isNull()) continue;
            String name = s.hasNonNull("name") ? s.get("name").asText()
                    : s.hasNonNull("shopTitle") ? s.get("shopTitle").asText()
                    : id.asText();
            shops.add(new UzumShop(id.asLong(), name));
        }
        return shops;
    }

}
