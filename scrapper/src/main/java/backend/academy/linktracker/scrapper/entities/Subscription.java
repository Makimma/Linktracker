package backend.academy.linktracker.scrapper.entities;

import lombok.Getter;
import lombok.Setter;
import java.util.List;

@Getter
@Setter
public class Subscription {

    private SubscriptionKey key;

    private List<String> tags;
}
