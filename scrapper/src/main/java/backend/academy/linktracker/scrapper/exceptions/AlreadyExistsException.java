package backend.academy.linktracker.scrapper.exceptions;

public class AlreadyExistsException extends RuntimeException {
    private static final String CHAT_ALREADY_EXISTS = "Chat already exists: chatId=%d";
    private static final String SUBSCRIPTION_ALREADY_EXISTS =
            "Subscription already exists: chatId=%d, linkId=%d, url=%s";

    public AlreadyExistsException(String message) {
        super(message);
    }

    public static AlreadyExistsException chat(Long chatId) {
        return new AlreadyExistsException(CHAT_ALREADY_EXISTS.formatted(chatId));
    }

    public static AlreadyExistsException subscription(Long chatId, Long linkId, String url) {
        return new AlreadyExistsException(SUBSCRIPTION_ALREADY_EXISTS.formatted(chatId, linkId, url));
    }
}
