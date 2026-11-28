package uz.sellerbot.uzum;

import java.util.List;

/** Official Uzum Seller OpenAPI. */
public interface UzumClient {

    /** GET /v1/shops. Throws UzumApiException if the token is bad. */
    List<UzumShop> getShops(String apiToken);
}
