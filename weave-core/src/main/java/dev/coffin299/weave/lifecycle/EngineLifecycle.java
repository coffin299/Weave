package dev.coffin299.weave.lifecycle;

/**
 * 起動と停止を持つエンジンの境界。
 */
public interface EngineLifecycle extends AutoCloseable {
    /** @return 新規作業を受け付ける状態か */
    boolean isRunning();

    /** ワーカーを止め、スレッドが残らないところまで待つ。 */
    @Override
    void close();
}
