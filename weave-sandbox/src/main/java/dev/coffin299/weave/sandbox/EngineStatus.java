package dev.coffin299.weave.sandbox;

/**
 * コマンドとレポートが共通で使う稼働状況。
 *
 * @param configuredWorkers 起動したワーカー数
 * @param aliveWorkers 生存しているワーカー数
 * @param activeRegions 使用中のリージョン数
 * @param queuedTasks 待機中のタスク数
 * @param averageExecutionMillis ワーカーの平均実行時間
 * @param fallbackCount メインスレッドへ戻した回数
 * @param violationCount 安全性違反の回数
 */
public record EngineStatus(
        int configuredWorkers,
        int aliveWorkers,
        int activeRegions,
        int queuedTasks,
        double averageExecutionMillis,
        long fallbackCount,
        long violationCount) {
}
