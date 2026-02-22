package backend.academy.linktracker.bot.repository;

public interface UpdateOffsetRepository {
    int getOffset();

    void saveOffset(int offset);
}
