package backend.academy.linktracker.scrapper.exceptions;

public class ConflictException extends RuntimeException {
    private static final String SUBSCRIPTION_ALREADY_EXISTS =
            "Subscription already exists: chatId=%d, linkId=%d, url=%s";

    public ConflictException(String message) {
        super(message);
    }

    public static ConflictException subscription(Long chatId, Long linkId, String url) {
        return new ConflictException(SUBSCRIPTION_ALREADY_EXISTS.formatted(chatId, linkId, url));
    }
}
