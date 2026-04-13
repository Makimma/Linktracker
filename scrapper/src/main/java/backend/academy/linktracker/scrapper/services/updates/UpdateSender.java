package backend.academy.linktracker.scrapper.services.updates;

public interface UpdateSender {
    boolean send(UpdateNotification notification);
}
