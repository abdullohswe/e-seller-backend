package uz.sellerbot.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;

@Entity
@Table(name = "users")
public class UserEntity {

    @Id
    @Column(name = "telegram_id")
    private Long telegramId;

    private String firstName;
    private String username;

    @Column(nullable = false)
    private String language = "uz";

    @Column(nullable = false)
    private String plan = "FREE";

    @Column(name = "created_at", insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    protected UserEntity() {}

    public UserEntity(Long telegramId) {
        this.telegramId = telegramId;
    }

    public Long getTelegramId() { return telegramId; }
    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
    public String getPlan() { return plan; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
