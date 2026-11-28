package uz.sellerbot.shop;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ShopRepository extends JpaRepository<ShopEntity, Long> {
    List<ShopEntity> findByTelegramIdOrderById(Long telegramId);
    Optional<ShopEntity> findByTelegramIdAndUzumShopId(Long telegramId, Long uzumShopId);
    Optional<ShopEntity> findByIdAndTelegramId(Long id, Long telegramId);
}
