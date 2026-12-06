package uz.sellerbot.mock;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Fake Uzum data kept in memory. Restarting the app (or POST /mock-uzum/control/reset) brings it back to the start.
 * Only used with the "dev" profile.
 */
public class MockUzumStore {

    /** Official OpenAPI tokens and the shops each one opens. */
    public static final Map<String, List<Long>> TOKENS = Map.of(
            "test-token", List.of(1001L, 1002L),
            "test-token-one", List.of(1003L),
            "test-token-empty", List.of()
    );
    /** Token that makes the mock answer 503, to test "Uzum is down". */
    public static final String TOKEN_DOWN = "test-token-down";
    /** Cabinet (unofficial API) token, sent as "Bearer test-cabinet". Opens every mock shop. */
    public static final String CABINET_TOKEN = "test-cabinet";

    public record Shop(long id, String name) {}

    public static final class Sku {
        public final long skuId;
        public final String skuTitle;
        public final String barcode;
        public final long price;
        public volatile int fbo;
        public volatile int fbs;

        Sku(long skuId, String skuTitle, String barcode, long price, int fbo, int fbs) {
            this.skuId = skuId;
            this.skuTitle = skuTitle;
            this.barcode = barcode;
            this.price = price;
            this.fbo = fbo;
            this.fbs = fbs;
        }
    }

    public record Product(long shopId, long productId, String title, String photo, List<Sku> skus) {}

    public static final class Review {
        public final long id;
        public final long shopId;
        public final long productId;
        public final String productTitle;
        public final int rating;
        public final String text;
        public final String customerName;
        public final Instant date;
        public volatile String reply;

        Review(long id, long shopId, Product p, int rating, String text, String customerName, Instant date) {
            this.id = id;
            this.shopId = shopId;
            this.productId = p.productId();
            this.productTitle = p.title();
            this.rating = rating;
            this.text = text;
            this.customerName = customerName;
            this.date = date;
        }
    }

    public static final class Question {
        public final long id;
        public final long shopId;
        public final long productId;
        public final String productTitle;
        public final String text;
        public final String customerName;
        public final Instant date;
        public volatile String answer;

        Question(long id, long shopId, Product p, String text, String customerName, Instant date) {
            this.id = id;
            this.shopId = shopId;
            this.productId = p.productId();
            this.productTitle = p.title();
            this.text = text;
            this.customerName = customerName;
            this.date = date;
        }
    }

    private final Map<Long, Shop> shops = new LinkedHashMap<>();
    private final List<Product> products = new ArrayList<>();
    private final List<Review> reviews = new ArrayList<>();
    private final List<Question> questions = new ArrayList<>();
    private final AtomicLong ids = new AtomicLong();

    public MockUzumStore() {
        reset();
    }

    public synchronized void reset() {
        shops.clear();
        products.clear();
        reviews.clear();
        questions.clear();
        ids.set(5000);

        shops.put(1001L, new Shop(1001, "Demo Kiyim Do'koni"));
        shops.put(1002L, new Shop(1002, "Demo Gadgets"));
        shops.put(1003L, new Shop(1003, "Kichik Do'kon"));

        // Shop 1001: clothes. Mix of in stock, low (≤5) and out of stock.
        product(1001, 200101, "Erkaklar futbolkasi, paxta", new Object[][]{
                {"Oq, M", 40, 12}, {"Oq, L", 3, 0}, {"Qora, M", 0, 0}, {"Qora, L", 18, 5}});
        product(1001, 200102, "Ayollar ko'ylagi, yozgi", new Object[][]{
                {"Ko'k, S", 7, 2}, {"Ko'k, M", 1, 1}, {"Qizil, M", 25, 0}});
        product(1001, 200103, "Bolalar kurtkasi", new Object[][]{
                {"110 sm", 0, 4}, {"122 sm", 9, 0}});
        product(1001, 200104, "Sport shim", new Object[][]{{"L", 60, 20}});
        for (int i = 1; i <= 8; i++) {
            product(1001, 200110 + i, "Paypoq to'plami #" + i, new Object[][]{{"5 juft", 10 * i % 37, i % 3}});
        }
        // Shop 1002: gadgets.
        product(1002, 300201, "Simsiz quloqchin TWS Pro", new Object[][]{{"Qora", 15, 6}, {"Oq", 2, 0}});
        product(1002, 300202, "Telefon uchun g'ilof iPhone 15", new Object[][]{
                {"Shaffof", 120, 30}, {"Qora", 0, 0}});
        product(1002, 300203, "Quvvatlagich 20W USB-C", new Object[][]{{"Standart", 4, 0}});
        product(1002, 300204, "Powerbank 10000 mAh", new Object[][]{{"Qora", 33, 10}});
        // Shop 1003: one product.
        product(1003, 400301, "Qo'lda tikilgan sumka", new Object[][]{{"Jigarrang", 5, 0}});

        Instant now = Instant.now();
        review(1001, 200101, 5, "Sifati zo'r, o'lchami to'g'ri keldi. Rahmat!", "Dilnoza", now.minus(3, ChronoUnit.DAYS));
        review(1001, 200102, 2, "Rangi rasmdagidek emas, biroz xira.", "Aziz", now.minus(1, ChronoUnit.DAYS));
        review(1001, 200103, 4, "Хорошая куртка, но доставка была долгой.", "Ольга", now.minus(5, ChronoUnit.HOURS));
        review(1002, 300201, 1, "Bir hafta ishladi, keyin chap quloqchin o'chib qoldi.", "Jasur", now.minus(2, ChronoUnit.HOURS));
        review(1002, 300204, 5, "Отличный повербанк, держит долго.", "Тимур", now.minus(30, ChronoUnit.MINUTES));
        reviews.get(0).reply = "Rahmat, Dilnoza! Yana kutib qolamiz.";

        question(1001, 200101, "XL o'lcham qachon bo'ladi?", "Bekzod", now.minus(6, ChronoUnit.HOURS));
        question(1001, 200103, "Есть ли размер 128?", "Марина", now.minus(40, ChronoUnit.MINUTES));
        question(1002, 300202, "iPhone 15 Pro ga ham to'g'ri keladimi?", "Sardor", now.minus(10, ChronoUnit.MINUTES));
    }

    private void product(long shopId, long productId, String title, Object[][] skus) {
        List<Sku> list = new ArrayList<>();
        int n = 1;
        for (Object[] s : skus) {
            long skuId = productId * 10 + n++;
            list.add(new Sku(skuId, (String) s[0], "478" + skuId, 49_000 + (productId % 100) * 10_000,
                    (Integer) s[1], (Integer) s[2]));
        }
        products.add(new Product(shopId, productId, title,
                "https://picsum.photos/seed/" + productId + "/240/320", List.copyOf(list)));
    }

    // ---- reads ----

    public synchronized List<Shop> shopsFor(String token) {
        return TOKENS.getOrDefault(token, List.of()).stream().map(shops::get).toList();
    }

    public synchronized boolean shopExists(long shopId) {
        return shops.containsKey(shopId);
    }

    public synchronized List<Product> products(long shopId) {
        return products.stream().filter(p -> p.shopId() == shopId).toList();
    }

    public synchronized List<Product> products(List<Long> shopIds) {
        return products.stream().filter(p -> shopIds.contains(p.shopId())).toList();
    }

    public synchronized Optional<Sku> sku(long skuId) {
        return products.stream().flatMap(p -> p.skus().stream()).filter(s -> s.skuId == skuId).findFirst();
    }

    public synchronized Optional<Long> shopOfSku(long skuId) {
        return products.stream().filter(p -> p.skus().stream().anyMatch(s -> s.skuId == skuId))
                .map(Product::shopId).findFirst();
    }

    /** Newest first. */
    public synchronized List<Review> reviews(long shopId) {
        return reviews.stream().filter(r -> r.shopId == shopId)
                .sorted((a, b) -> b.date.compareTo(a.date)).toList();
    }

    public synchronized Optional<Review> review(long id) {
        return reviews.stream().filter(r -> r.id == id).findFirst();
    }

    /** Newest first. */
    public synchronized List<Question> questions(long shopId) {
        return questions.stream().filter(q -> q.shopId == shopId)
                .sorted((a, b) -> b.date.compareTo(a.date)).toList();
    }

    public synchronized Optional<Question> question(long id) {
        return questions.stream().filter(q -> q.id == id).findFirst();
    }

    // ---- writes (used by the control endpoints to simulate events) ----

    public synchronized Review review(long shopId, long productId, int rating, String text, String customer, Instant date) {
        Product p = productOf(shopId, productId);
        Review r = new Review(ids.incrementAndGet(), shopId, p, rating, text, customer, date);
        reviews.add(r);
        return r;
    }

    public synchronized Question question(long shopId, long productId, String text, String customer, Instant date) {
        Product p = productOf(shopId, productId);
        Question q = new Question(ids.incrementAndGet(), shopId, p, text, customer, date);
        questions.add(q);
        return q;
    }

    /** Product by id, or the shop's first product when productId is 0. */
    public synchronized Product productOf(long shopId, long productId) {
        return products.stream()
                .filter(p -> p.shopId() == shopId && (productId == 0 || p.productId() == productId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("no product " + productId + " in shop " + shopId));
    }

    public synchronized Map<String, Object> summary() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("tokens", Map.of(
                "openapi", TOKENS.keySet().stream().sorted().toList(),
                "openapiDown", TOKEN_DOWN,
                "cabinet", "Bearer " + CABINET_TOKEN));
        m.put("shops", shops.values().stream().map(s -> Map.of(
                "id", s.id(), "name", s.name(),
                "products", products(s.id()).size(),
                "reviews", reviews(s.id()).size(),
                "questions", questions(s.id()).size())).toList());
        return m;
    }
}
