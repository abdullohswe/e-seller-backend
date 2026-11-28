package uz.sellerbot.shop;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import uz.sellerbot.auth.CurrentUser;
import uz.sellerbot.auth.TelegramUser;
import uz.sellerbot.uzum.UzumApiException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/shops")
public class ShopController {

    private final ShopService service;

    public ShopController(ShopService service) {
        this.service = service;
    }

    public record ConnectRequest(@NotBlank @Size(max = 500) String apiToken) {}

    @GetMapping
    public List<ShopDto> list(@CurrentUser TelegramUser user) {
        return service.list(user.id());
    }

    @PostMapping("/connect")
    public List<ShopDto> connect(@CurrentUser TelegramUser user, @Valid @RequestBody ConnectRequest req) {
        return service.connect(user.id(), req.apiToken());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remove(@CurrentUser TelegramUser user, @PathVariable long id) {
        return service.remove(user.id(), id) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    @ExceptionHandler(UzumApiException.class)
    ResponseEntity<Map<String, String>> uzumError(UzumApiException e) {
        if (e.isBadToken()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", "invalid_token"));
        }
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(Map.of("error", "uzum_unavailable"));
    }

    @ExceptionHandler(ShopService.NoShopsException.class)
    ResponseEntity<Map<String, String>> noShops() {
        return ResponseEntity.badRequest().body(Map.of("error", "no_shops"));
    }
}
