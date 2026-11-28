package uz.sellerbot.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Checks Telegram Mini App initData.
 * https://core.telegram.org/bots/webapps#validating-data-received-via-the-mini-app
 *
 * secret_key = HMAC_SHA256(key = "WebAppData", data = bot_token)
 * hash       = hex(HMAC_SHA256(key = secret_key, data = data_check_string))
 */
public class InitDataValidator {

    private final byte[] secretKey;
    private final Duration maxAge;
    private final Clock clock;
    private final ObjectMapper json = new ObjectMapper();

    public InitDataValidator(String botToken, Duration maxAge, Clock clock) {
        this.secretKey = hmac("WebAppData".getBytes(StandardCharsets.UTF_8), botToken);
        this.maxAge = maxAge;
        this.clock = clock;
    }

    /** Returns the user if initData is genuine and fresh, otherwise empty. */
    public Optional<TelegramUser> validate(String initData) {
        if (initData == null || initData.isBlank()) return Optional.empty();

        Map<String, String> fields = new TreeMap<>(); // sorted by key, as Telegram requires
        String hash = null;
        for (String pair : initData.split("&")) {
            int eq = pair.indexOf('=');
            if (eq <= 0) continue;
            String key = decode(pair.substring(0, eq));
            String value = decode(pair.substring(eq + 1));
            if (key.equals("hash")) hash = value;
            else fields.put(key, value);
        }
        if (hash == null) return Optional.empty();

        StringBuilder dataCheck = new StringBuilder();
        fields.forEach((k, v) -> {
            if (!dataCheck.isEmpty()) dataCheck.append('\n');
            dataCheck.append(k).append('=').append(v);
        });
        byte[] expected = hmac(secretKey, dataCheck.toString());
        byte[] given;
        try {
            given = HexFormat.of().parseHex(hash);
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
        if (!MessageDigest.isEqual(expected, given)) return Optional.empty();

        long authDate;
        try {
            authDate = Long.parseLong(fields.getOrDefault("auth_date", "0"));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
        long age = clock.instant().getEpochSecond() - authDate;
        if (authDate == 0 || age > maxAge.toSeconds()) return Optional.empty();

        try {
            JsonNode user = json.readTree(fields.getOrDefault("user", "null"));
            if (user == null || !user.hasNonNull("id")) return Optional.empty();
            return Optional.of(new TelegramUser(
                    user.get("id").asLong(),
                    text(user, "first_name"),
                    text(user, "username"),
                    text(user, "language_code")));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    private static String text(JsonNode node, String field) {
        return node.hasNonNull(field) ? node.get(field).asText() : null;
    }

    private static String decode(String s) {
        return URLDecoder.decode(s, StandardCharsets.UTF_8);
    }

    static byte[] hmac(byte[] key, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
