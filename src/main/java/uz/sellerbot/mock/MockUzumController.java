package uz.sellerbot.mock;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import uz.sellerbot.mock.MockUzumStore.Product;
import uz.sellerbot.mock.MockUzumStore.Question;
import uz.sellerbot.mock.MockUzumStore.Review;
import uz.sellerbot.mock.MockUzumStore.Sku;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Fake Uzum server for local testing (profile "dev"). No real Uzum account needed.
 *
 * <ul>
 *   <li>/mock-uzum/api/seller-openapi/... imitates the official Seller OpenAPI (token in Authorization, no Bearer)</li>
 *   <li>/mock-uzum/api/seller/... imitates the unofficial seller cabinet API (Bearer token).
 *       Paths and fields there are our best guess until we capture the real calls.</li>
 *   <li>/mock-uzum/control/... changes the fake data to simulate events (stock drops, new review, new question)</li>
 * </ul>
 * Response shapes follow what HttpUzumClient parses. Keep both in step when the real format is confirmed.
 */
@RestController
@Profile("dev")
@RequestMapping("/mock-uzum")
public class MockUzumController {

    private final MockUzumStore store;

    public MockUzumController(MockUzumStore store) {
        this.store = store;
    }

    // ================= Official Seller OpenAPI =================

    @GetMapping("/api/seller-openapi/v1/shops")
    public ResponseEntity<?> shops(@RequestHeader(value = "Authorization", required = false) String token) {
        ResponseEntity<?> err = checkOpenApi(token);
        if (err != null) return err;
        return ResponseEntity.ok(store.shopsFor(token).stream()
                .map(s -> Map.of("id", s.id(), "name", s.name())).toList());
    }

    /** Products of a shop with SKUs and stock. quantityActive = FBO (Uzum warehouse), quantityFbs = seller warehouse. */
    @GetMapping("/api/seller-openapi/v1/product/shop/{shopId}")
    public ResponseEntity<?> products(@RequestHeader(value = "Authorization", required = false) String token,
                                      @PathVariable long shopId,
                                      @RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "20") int size,
                                      @RequestParam(required = false) String searchQuery) {
        ResponseEntity<?> err = checkOpenApi(token);
        if (err != null) return err;
        if (!MockUzumStore.TOKENS.get(token).contains(shopId)) return error(HttpStatus.FORBIDDEN, "Access denied to shop");
        List<Product> all = store.products(shopId).stream()
                .filter(p -> searchQuery == null || p.title().toLowerCase().contains(searchQuery.toLowerCase()))
                .toList();
        size = Math.max(1, Math.min(size, 100));
        List<Map<String, Object>> list = all.stream().skip((long) page * size).limit(size).map(this::productJson).toList();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("productList", list);
        body.put("totalProductsAmount", all.size());
        return ResponseEntity.ok(body);
    }

    /** FBS stock of every SKU the token opens. */
    @GetMapping("/api/seller-openapi/v2/fbs/sku/stocks")
    public ResponseEntity<?> fbsStocks(@RequestHeader(value = "Authorization", required = false) String token) {
        ResponseEntity<?> err = checkOpenApi(token);
        if (err != null) return err;
        List<Map<String, Object>> list = new ArrayList<>();
        for (Product p : store.products(MockUzumStore.TOKENS.get(token))) {
            for (Sku s : p.skus()) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("skuId", s.skuId);
                m.put("skuTitle", s.skuTitle);
                m.put("productTitle", p.title());
                m.put("barcode", s.barcode);
                m.put("amount", s.fbs);
                m.put("fbsAllowed", true);
                list.add(m);
            }
        }
        return ResponseEntity.ok(Map.of("payload", Map.of("skuAmountList", list)));
    }

    /** Set FBS stock. Body {"skuAmountList":[{"skuId":1,"amount":5}]}. */
    @PutMapping("/api/seller-openapi/v2/fbs/sku/stocks")
    public ResponseEntity<?> updateFbsStocks(@RequestHeader(value = "Authorization", required = false) String token,
                                             @RequestBody Map<String, List<Map<String, Number>>> body) {
        ResponseEntity<?> err = checkOpenApi(token);
        if (err != null) return err;
        List<Long> mine = MockUzumStore.TOKENS.get(token);
        int updated = 0;
        for (Map<String, Number> item : body.getOrDefault("skuAmountList", List.of())) {
            long skuId = item.get("skuId").longValue();
            if (store.shopOfSku(skuId).filter(mine::contains).isEmpty()) continue;
            store.sku(skuId).ifPresent(s -> s.fbs = Math.max(0, item.get("amount").intValue()));
            updated++;
        }
        return ResponseEntity.ok(Map.of("payload", Map.of("updatedRecords", updated)));
    }

    // ================= Unofficial seller cabinet API (guessed shape) =================

    @GetMapping("/api/seller/product-reviews")
    public ResponseEntity<?> reviews(@RequestHeader(value = "Authorization", required = false) String auth,
                                     @RequestParam long shopId,
                                     @RequestParam(defaultValue = "0") int page,
                                     @RequestParam(defaultValue = "20") int size) {
        ResponseEntity<?> err = checkCabinet(auth, shopId);
        if (err != null) return err;
        List<Map<String, Object>> list = store.reviews(shopId).stream()
                .skip((long) page * size).limit(size).map(this::reviewJson).toList();
        return ResponseEntity.ok(Map.of("payload", list));
    }

    @PostMapping("/api/seller/product-reviews/{reviewId}/reply")
    public ResponseEntity<?> replyReview(@RequestHeader(value = "Authorization", required = false) String auth,
                                         @PathVariable long reviewId,
                                         @RequestBody Map<String, String> body) {
        Review r = store.review(reviewId).orElse(null);
        if (r == null) return error(HttpStatus.NOT_FOUND, "Review not found");
        ResponseEntity<?> err = checkCabinet(auth, r.shopId);
        if (err != null) return err;
        String text = body.get("content");
        if (text == null || text.isBlank()) return error(HttpStatus.BAD_REQUEST, "content is required");
        r.reply = text;
        return ResponseEntity.ok(Map.of("payload", reviewJson(r)));
    }

    @GetMapping("/api/seller/questions")
    public ResponseEntity<?> questions(@RequestHeader(value = "Authorization", required = false) String auth,
                                       @RequestParam long shopId,
                                       @RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = "20") int size) {
        ResponseEntity<?> err = checkCabinet(auth, shopId);
        if (err != null) return err;
        List<Map<String, Object>> list = store.questions(shopId).stream()
                .skip((long) page * size).limit(size).map(this::questionJson).toList();
        return ResponseEntity.ok(Map.of("payload", list));
    }

    @PostMapping("/api/seller/questions/{questionId}/answer")
    public ResponseEntity<?> answerQuestion(@RequestHeader(value = "Authorization", required = false) String auth,
                                            @PathVariable long questionId,
                                            @RequestBody Map<String, String> body) {
        Question q = store.question(questionId).orElse(null);
        if (q == null) return error(HttpStatus.NOT_FOUND, "Question not found");
        ResponseEntity<?> err = checkCabinet(auth, q.shopId);
        if (err != null) return err;
        String text = body.get("content");
        if (text == null || text.isBlank()) return error(HttpStatus.BAD_REQUEST, "content is required");
        q.answer = text;
        return ResponseEntity.ok(Map.of("payload", questionJson(q)));
    }

    // ================= Control: simulate events =================

    /** Tokens, shops and counts. Open in a browser: http://localhost:8080/mock-uzum/control */
    @GetMapping("/control")
    public Map<String, Object> summary() {
        return store.summary();
    }

    /** Body {"skuId":..., "fbo":0, "fbs":2}. Either amount can be left out. */
    @PostMapping("/control/stock")
    public ResponseEntity<?> setStock(@RequestBody Map<String, Number> body) {
        Number skuId = body.get("skuId");
        if (skuId == null) return error(HttpStatus.BAD_REQUEST, "skuId is required");
        Sku s = store.sku(skuId.longValue()).orElse(null);
        if (s == null) return error(HttpStatus.NOT_FOUND, "SKU not found");
        if (body.get("fbo") != null) s.fbo = Math.max(0, body.get("fbo").intValue());
        if (body.get("fbs") != null) s.fbs = Math.max(0, body.get("fbs").intValue());
        return ResponseEntity.ok(skuJson(s));
    }

    /** Body {"shopId":1001, "productId":0, "rating":1, "text":"...", "customerName":"..."}. Only shopId is needed. */
    @PostMapping("/control/reviews")
    public ResponseEntity<?> addReview(@RequestBody Map<String, Object> body) {
        try {
            long shopId = num(body, "shopId", 0);
            int rating = (int) num(body, "rating", 1 + (int) (Math.random() * 5));
            Review r = store.review(shopId, num(body, "productId", 0), Math.max(1, Math.min(5, rating)),
                    str(body, "text", "Test sharh " + Instant.now()), str(body, "customerName", "Test xaridor"),
                    Instant.now());
            return ResponseEntity.status(HttpStatus.CREATED).body(reviewJson(r));
        } catch (IllegalArgumentException e) {
            return error(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    /** Body {"shopId":1001, "productId":0, "text":"...", "customerName":"..."}. Only shopId is needed. */
    @PostMapping("/control/questions")
    public ResponseEntity<?> addQuestion(@RequestBody Map<String, Object> body) {
        try {
            Question q = store.question(num(body, "shopId", 0), num(body, "productId", 0),
                    str(body, "text", "Test savol " + Instant.now()), str(body, "customerName", "Test xaridor"),
                    Instant.now());
            return ResponseEntity.status(HttpStatus.CREATED).body(questionJson(q));
        } catch (IllegalArgumentException e) {
            return error(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    /** Puts all fake data back to the start. */
    @PostMapping("/control/reset")
    public Map<String, Object> reset() {
        store.reset();
        return store.summary();
    }

    // ================= helpers =================

    /** null when the token is fine, otherwise the error Uzum would send. */
    private ResponseEntity<?> checkOpenApi(String token) {
        if (MockUzumStore.TOKEN_DOWN.equals(token)) return error(HttpStatus.SERVICE_UNAVAILABLE, "Service unavailable");
        if (token == null || !MockUzumStore.TOKENS.containsKey(token)) return error(HttpStatus.NOT_FOUND, "Token not found");
        return null;
    }

    private ResponseEntity<?> checkCabinet(String auth, long shopId) {
        if (auth == null || !auth.equals("Bearer " + MockUzumStore.CABINET_TOKEN)) {
            return error(HttpStatus.UNAUTHORIZED, "Unauthorized");
        }
        if (!store.shopExists(shopId)) return error(HttpStatus.FORBIDDEN, "Access denied to shop");
        return null;
    }

    private static ResponseEntity<Map<String, Object>> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of(
                "errors", List.of(Map.of("code", String.valueOf(status.value()), "message", message))));
    }

    private Map<String, Object> productJson(Product p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("productId", p.productId());
        m.put("title", p.title());
        m.put("previewImg", p.photo());
        m.put("skuList", p.skus().stream().map(this::skuJson).toList());
        return m;
    }

    private Map<String, Object> skuJson(Sku s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("skuId", s.skuId);
        m.put("skuTitle", s.skuTitle);
        m.put("barcode", s.barcode);
        m.put("price", s.price);
        m.put("quantityActive", s.fbo);
        m.put("quantityFbs", s.fbs);
        return m;
    }

    private Map<String, Object> reviewJson(Review r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("reviewId", r.id);
        m.put("product", Map.of("productId", r.productId, "productTitle", r.productTitle));
        m.put("rating", r.rating);
        m.put("content", r.text);
        m.put("customerName", r.customerName);
        m.put("dateCreated", r.date.toEpochMilli());
        m.put("reply", r.reply == null ? null : Map.of("content", r.reply));
        return m;
    }

    private Map<String, Object> questionJson(Question q) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("questionId", q.id);
        m.put("product", Map.of("productId", q.productId, "productTitle", q.productTitle));
        m.put("content", q.text);
        m.put("customerName", q.customerName);
        m.put("dateCreated", q.date.toEpochMilli());
        m.put("answer", q.answer == null ? null : Map.of("content", q.answer));
        return m;
    }

    private static long num(Map<String, Object> body, String key, long fallback) {
        Object v = body.get(key);
        if (v == null) {
            if (fallback == 0 && key.equals("shopId")) throw new IllegalArgumentException("shopId is required");
            return fallback;
        }
        if (v instanceof Number n) return n.longValue();
        try {
            return Long.parseLong(v.toString());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(key + " must be a number");
        }
    }

    private static String str(Map<String, Object> body, String key, String fallback) {
        Object v = body.get(key);
        return v == null || v.toString().isBlank() ? fallback : v.toString();
    }
}
