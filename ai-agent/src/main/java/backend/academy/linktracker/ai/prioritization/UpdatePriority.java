package backend.academy.linktracker.ai.prioritization;

public enum UpdatePriority {
    HIGH(2),
    MEDIUM(1),
    LOW(0);

    private final int rank;

    UpdatePriority(int rank) {
        this.rank = rank;
    }

    public int rank() {
        return rank;
    }

    public static UpdatePriority from(String value) {
        return valueOf(value);
    }
}
