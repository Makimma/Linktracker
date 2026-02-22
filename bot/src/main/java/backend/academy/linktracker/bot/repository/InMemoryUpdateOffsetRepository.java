package backend.academy.linktracker.bot.repository;

import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.stereotype.Component;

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
