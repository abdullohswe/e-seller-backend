package uz.sellerbot.user;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import uz.sellerbot.auth.CurrentUser;
import uz.sellerbot.auth.TelegramUser;
import uz.sellerbot.shop.ShopDto;
import uz.sellerbot.shop.ShopService;

import java.util.List;

@RestController
public class MeController {

    private final UserRepository users;
    private final ShopService shops;

    public MeController(UserRepository users, ShopService shops) {
        this.users = users;
        this.shops = shops;
    }

    public record MeResponse(long telegramId, String firstName, String language, String plan, List<ShopDto> shops) {}

    /** First call the mini app makes: who am I, and which shops do I have. */
    @GetMapping("/api/me")
    public MeResponse me(@CurrentUser TelegramUser tg) {
        UserEntity u = users.findById(tg.id()).orElseThrow();
        return new MeResponse(u.getTelegramId(), u.getFirstName(), u.getLanguage(), u.getPlan(), shops.list(tg.id()));
    }
}
