package dev.coffin299.weave.api.task;

/**
 * タスクの優先度。数が大きいほど先に取り出す。
 */
public enum TaskPriority {
    LOW(0),
    NORMAL(1),
    HIGH(2),
    CRITICAL(3);

    private final int weight;

    TaskPriority(int weight) {
        this.weight = weight;
    }

    /** @return 比較に使う重み */
    public int weight() {
        return weight;
    }
}
