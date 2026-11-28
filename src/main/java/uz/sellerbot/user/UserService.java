package uz.sellerbot.user;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.sellerbot.auth.TelegramUser;

import java.util.Objects;

@Service
public class UserService {

    private final UserRepository repo;

    public UserService(UserRepository repo) {
        this.repo = repo;
    }

    /** Creates the user on first visit; keeps name and username fresh. Language is set once. */
    @Transactional
    public UserEntity upsert(TelegramUser tg) {
        UserEntity user = repo.findById(tg.id()).orElseGet(() -> {
            UserEntity u = new UserEntity(tg.id());
            u.setLanguage(tg.languageCode() != null && tg.languageCode().startsWith("ru") ? "ru" : "uz");
            return u;
        });
        if (user.getCreatedAt() == null
                || !Objects.equals(user.getFirstName(), tg.firstName())
                || !Objects.equals(user.getUsername(), tg.username())) {
            user.setFirstName(tg.firstName());
            user.setUsername(tg.username());
            user = repo.save(user);
        }
        return user;
    }
}
