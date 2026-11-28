package uz.sellerbot.shop;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.sellerbot.crypto.TokenCrypto;
import uz.sellerbot.uzum.UzumClient;
import uz.sellerbot.uzum.UzumShop;

import java.util.List;

@Service
public class ShopService {

    private final ShopRepository shops;
    private final UzumClient uzum;
    private final TokenCrypto crypto;

    public ShopService(ShopRepository shops, UzumClient uzum, TokenCrypto crypto) {
        this.shops = shops;
        this.uzum = uzum;
        this.crypto = crypto;
    }

    public List<ShopDto> list(long telegramId) {
        return shops.findByTelegramIdOrderById(telegramId).stream().map(ShopDto::of).toList();
    }

    /**
     * FR-3: checks the token with Uzum (GET /v1/shops) and saves every shop it gives access to.
     * Re-connecting the same shop replaces its token.
     */
    @Transactional
    public List<ShopDto> connect(long telegramId, String apiToken) {
        List<UzumShop> found = uzum.getShops(apiToken.trim());
        if (found.isEmpty()) throw new NoShopsException();
        String enc = crypto.encrypt(apiToken.trim());
        for (UzumShop s : found) {
            ShopEntity shop = shops.findByTelegramIdAndUzumShopId(telegramId, s.id())
                    .orElseGet(() -> new ShopEntity(telegramId, s.id()));
            shop.setName(s.name());
            shop.setApiTokenEnc(enc);
            shop.setTokenStatus("OK");
            shops.save(shop);
        }
        return list(telegramId);
    }

    /** FR-5: removing a shop deletes its tokens and all its data (cascade). */
    @Transactional
    public boolean remove(long telegramId, long shopId) {
        return shops.findByIdAndTelegramId(shopId, telegramId).map(s -> {
            shops.delete(s);
            return true;
        }).orElse(false);
    }

    public static class NoShopsException extends RuntimeException {}
}
