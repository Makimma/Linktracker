package backend.academy.linktracker.scrapper.services.updates;

import backend.academy.linktracker.scrapper.models.UpdateNotification;

public interface NotificationTransport {
    boolean send(UpdateNotification notification);
}
