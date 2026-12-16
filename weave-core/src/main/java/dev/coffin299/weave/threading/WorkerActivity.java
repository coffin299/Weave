package dev.coffin299.weave.threading;

/**
 * ワーカーが外から観測できる状態。
 */
public enum WorkerActivity {
    /** 起動直後。 */
    STARTING,
    /** タスクを待っている。 */
    IDLE,
    /** タスクを実行している。 */
    RUNNING,
    /** 停止済み。 */
    STOPPED
}
