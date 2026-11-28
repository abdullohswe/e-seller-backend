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

    public TelegramAuthFilter(InitDataValidator validator, UserService users) {
        this.validator = validator;
        this.users = users;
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
        Optional<TelegramUser> user = validator.validate(request.getHeader(HEADER));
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
