package uz.sellerbot.bot;

/** Bot message texts. Uzbek (Latin) is the default, Russian if Telegram says "ru". */
public final class BotTexts {
    private BotTexts() {}

    public static boolean isRussian(String languageCode) {
        return languageCode != null && languageCode.startsWith("ru");
    }

    public static String welcome(String lang, String firstName) {
        String name = firstName == null ? "" : ", " + firstName;
        return isRussian(lang)
                ? "Здравствуйте" + name + "! Я помогу следить за вашим магазином на Uzum: остатки, отзывы и вопросы покупателей.\n\nНажмите кнопку ниже, чтобы подключить магазин."
                : "Assalomu alaykum" + name + "! Men Uzum'dagi do'koningizni kuzatishga yordam beraman: qoldiqlar, sharhlar va xaridorlar savollari.\n\nDo'konni ulash uchun quyidagi tugmani bosing.";
    }

    public static String openApp(String lang) {
        return isRussian(lang) ? "Открыть приложение" : "Ilovani ochish";
    }

    public static String help(String lang) {
        return isRussian(lang)
                ? "Команды:\n/start — начать\n/help — помощь"
                : "Buyruqlar:\n/start — boshlash\n/help — yordam";
    }
}
