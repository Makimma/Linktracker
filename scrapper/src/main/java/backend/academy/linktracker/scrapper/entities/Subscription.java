package backend.academy.linktracker.scrapper.entities;

import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Subscription {

    private SubscriptionKey key;

    private List<String> tags;
}
