package uz.sellerbot.shop;

/** What the mini app sees about a shop. Never includes tokens. */
public record ShopDto(long id, long uzumShopId, String name, int lowThreshold, String tokenStatus,
                      boolean reviewsConnected) {

    static ShopDto of(ShopEntity s) {
        return new ShopDto(s.getId(), s.getUzumShopId(), s.getName(), s.getLowThreshold(),
                s.getTokenStatus(), s.getCabinetTokenEnc() != null);
    }
}
