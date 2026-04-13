package backend.academy.linktracker.scrapper.exceptions;

public class NotFoundException extends RuntimeException {
    private static final String CHAT_NOT_FOUND = "Chat doesn't exist: chatId=%d";
    private static final String TRACK_SESSION_NOT_FOUND = "Track session doesn't exist: chatId=%d";
    private static final String LINK_NOT_FOUND_BY_URL = "Link not found: url=%s";
    private static final String LINK_NOT_FOUND_BY_ID = "Link not found: id=%d";
    private static final String SUBSCRIPTION_NOT_FOUND = "Subscription not found: chatId=%d, linkId=%d, url=%s";

    public NotFoundException(String message) {
        super(message);
    }

    public static NotFoundException chat(Long chatId) {
        return new NotFoundException(CHAT_NOT_FOUND.formatted(chatId));
    }

    public static NotFoundException trackSession(Long chatId) {
        return new NotFoundException(TRACK_SESSION_NOT_FOUND.formatted(chatId));
    }

    public static NotFoundException linkByUrl(String url) {
        return new NotFoundException(LINK_NOT_FOUND_BY_URL.formatted(url));
    }

    public static NotFoundException linkById(Long linkId) {
        return new NotFoundException(LINK_NOT_FOUND_BY_ID.formatted(linkId));
    }

    public static NotFoundException subscription(Long chatId, Long linkId, String url) {
        return new NotFoundException(SUBSCRIPTION_NOT_FOUND.formatted(chatId, linkId, url));
    }
}
