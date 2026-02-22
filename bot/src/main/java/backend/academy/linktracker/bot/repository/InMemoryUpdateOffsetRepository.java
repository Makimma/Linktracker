package backend.academy.linktracker.bot.repository;

import org.springframework.stereotype.Component;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class InMemoryUpdateOffsetRepository implements UpdateOffsetRepository {

    private AtomicInteger offset = new AtomicInteger(0);

    @Override
    public int getOffset() {
        return offset.get();
    }

    @Override
    public void saveOffset(int offset) {
        this.offset.set(offset);
    }
}
