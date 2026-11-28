package uz.sellerbot.shop;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;

@Entity
@Table(name = "shops")
public class ShopEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "telegram_id", nullable = false)
    private Long telegramId;

    @Column(name = "uzum_shop_id", nullable = false)
    private Long uzumShopId;

    @Column(nullable = false)
    private String name;

    @Column(name = "api_token_enc", nullable = false)
    private String apiTokenEnc;

    @Column(name = "cabinet_token_enc")
    private String cabinetTokenEnc;

    @Column(name = "low_threshold", nullable = false)
    private int lowThreshold = 5;

    @Column(name = "token_status", nullable = false)
    private String tokenStatus = "OK";

    @Column(name = "last_checked_at")
    private OffsetDateTime lastCheckedAt;

    protected ShopEntity() {}

    public ShopEntity(Long telegramId, Long uzumShopId) {
        this.telegramId = telegramId;
        this.uzumShopId = uzumShopId;
    }

    public Long getId() { return id; }
    public Long getTelegramId() { return telegramId; }
    public Long getUzumShopId() { return uzumShopId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getApiTokenEnc() { return apiTokenEnc; }
    public void setApiTokenEnc(String apiTokenEnc) { this.apiTokenEnc = apiTokenEnc; }
    public String getCabinetTokenEnc() { return cabinetTokenEnc; }
    public int getLowThreshold() { return lowThreshold; }
    public String getTokenStatus() { return tokenStatus; }
    public void setTokenStatus(String tokenStatus) { this.tokenStatus = tokenStatus; }
    public OffsetDateTime getLastCheckedAt() { return lastCheckedAt; }
}
