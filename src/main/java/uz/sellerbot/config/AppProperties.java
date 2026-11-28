package uz.sellerbot.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * App settings, read from application.yml / environment variables.
 *
 * @param telegram   bot settings
 * @param webappUrl  public HTTPS URL of the mini app (frontend)
 * @param encryptionKey secret used to encrypt sellers' Uzum tokens (step 2)
 * @param corsOrigins origins allowed to call the REST API
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        Telegram telegram,
        String webappUrl,
        String encryptionKey,
        String[] corsOrigins
) {
    public record Telegram(String botToken, String botUsername, Boolean botEnabled) {}
}
