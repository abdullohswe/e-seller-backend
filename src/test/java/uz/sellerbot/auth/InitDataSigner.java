package uz.sellerbot.auth;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Test helper: builds initData signed the same way Telegram does. */
public final class InitDataSigner {
    private InitDataSigner() {}

    public static String sign(String botToken, long authDate, String userJson) {
        Map<String, String> fields = new TreeMap<>();
        fields.put("auth_date", String.valueOf(authDate));
        fields.put("query_id", "AAHdF6IQAAAAAN0XohDhrOrc");
        fields.put("user", userJson);
        String check = fields.entrySet().stream().map(e -> e.getKey() + "=" + e.getValue()).collect(Collectors.joining("\n"));
        byte[] secret = InitDataValidator.hmac("WebAppData".getBytes(StandardCharsets.UTF_8), botToken);
        String hash = HexFormat.of().formatHex(InitDataValidator.hmac(secret, check));
        fields.put("hash", hash);
        return fields.entrySet().stream()
                .map(e -> e.getKey() + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));
    }

    public static String user(long id, String firstName, String lang) {
        return "{\"id\":" + id + ",\"first_name\":\"" + firstName + "\",\"language_code\":\"" + lang + "\"}";
    }
}
