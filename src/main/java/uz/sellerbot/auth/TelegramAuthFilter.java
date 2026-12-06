package uz.sellerbot.auth;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;
import uz.sellerbot.user.UserService;

import java.io.IOException;
import java.util.Optional;

/**
 * Every /api call (except health) must carry Telegram initData in the
 * X-Telegram-Init-Data header. Bad or missing data → 401.
 */
public class TelegramAuthFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Telegram-Init-Data";
    public static final String ATTRIBUTE = "telegramUser";

    private final InitDataValidator validator;
    private final UserService users;
    private final TelegramUser devUser;

    public TelegramAuthFilter(InitDataValidator validator, UserService users) {
        this(validator, users, null);
    }

    /**
     * @param devUser used when the header is missing (local testing in a normal browser).
     *                null = no fallback, the normal production behaviour.
     */
    public TelegramAuthFilter(InitDataValidator validator, UserService users, TelegramUser devUser) {
        this.validator = validator;
        this.users = users;
        this.devUser = devUser;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return !path.startsWith("/api/")
                || path.equals("/api/health")
                || "OPTIONS".equalsIgnoreCase(request.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String initData = request.getHeader(HEADER);
        Optional<TelegramUser> user = devUser != null && (initData == null || initData.isBlank())
                ? Optional.of(devUser)
                : validator.validate(initData);
        if (user.isEmpty()) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"unauthorized\"}");
            return;
        }
        users.upsert(user.get());
        request.setAttribute(ATTRIBUTE, user.get());
        chain.doFilter(request, response);
    }
}
