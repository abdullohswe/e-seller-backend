package uz.sellerbot.user;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.sellerbot.auth.TelegramUser;

@Service
public class UserService {

    private final UserRepository repo;

    public UserService(UserRepository repo) {
        this.repo = repo;
    }

    /** Creates the user on first visit; keeps name and username fresh. Language is set once. */
    @Transactional
    public void upsert(TelegramUser tg) {
        String language = tg.languageCode() != null && tg.languageCode().startsWith("ru") ? "ru" : "uz";
        repo.upsert(tg.id(), tg.firstName(), tg.username(), language);
    }
}
