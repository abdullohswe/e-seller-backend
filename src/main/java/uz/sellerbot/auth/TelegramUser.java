package uz.sellerbot.auth;

/** The Telegram user behind a mini app request, taken from checked initData. */
public record TelegramUser(long id, String firstName, String username, String languageCode) {}
