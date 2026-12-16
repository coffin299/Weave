package dev.coffin299.weave.sandbox;

import dev.coffin299.weave.api.compatibility.UnknownModPolicy;
import dev.coffin299.weave.threading.WorkerCountPolicy;

/**
 * エンジン起動時に確定する設定。Minecraftの設定APIには依存しない。
 *
 * @param workerCount 固定ワーカー数
 * @param autoWorkerCount プロセッサ数から決めるか
 * @param workStealing リージョン無しタスクを空きワーカーが取るか
 * @param reserveMainThread 自動計算時にメインスレッド分を残すか
 * @param availableProcessors 計算に使う論理プロセッサ数
 * @param queueCapacity 待機キューの上限
 * @param regionSize リージョンの一辺。検討値
 * @param safetyMargin 境界マージン。検討値
 * @param regionEnabled リージョン経路をTickから呼ぶか
 * @param graphEnabled グラフ経路をTickから呼ぶか
 * @param maxParallelNodes 1波面の並列計算数
 * @param snapshotValidation コミット前に入力を見比べるか
 * @param commitValidation 結果世代を見比べるか
 * @param cycleDetection 循環を診断情報に残すか。検出自体は常に行う
 * @param unknownModPolicy 未知MODの方針
 * @param autoDowngrade 未知MODを台帳へ記録するか
 * @param strictValidation 致命的不整合でサーバー停止を許すか
 * @param safeMode 違反時に並列を続けないか
 * @param debug 詳細ログを出すか
 */
public record EngineConfig(
        int workerCount,
        boolean autoWorkerCount,
        boolean workStealing,
        boolean reserveMainThread,
        int availableProcessors,
        int queueCapacity,
        int regionSize,
        int safetyMargin,
        boolean regionEnabled,
        boolean graphEnabled,
        int maxParallelNodes,
        boolean snapshotValidation,
        boolean commitValidation,
        boolean cycleDetection,
        UnknownModPolicy unknownModPolicy,
        boolean autoDowngrade,
        boolean strictValidation,
        boolean safeMode,
        boolean debug) {

    /** @return 既定の安全側設定。並列Tickはオフ */
    public static EngineConfig defaults() {
        return new EngineConfig(
                6,
                false,
                true,
                true,
                Runtime.getRuntime().availableProcessors(),
                8192,
                8,
                2,
                false,
                false,
                6,
                true,
                true,
                true,
                UnknownModPolicy.LEGACY,
                true,
                true,
                true,
                false);
    }

    /** @return 実際に起動するワーカー数 */
    public int resolvedWorkers() {
        return WorkerCountPolicy.resolve(autoWorkerCount, workerCount, reserveMainThread, availableProcessors);
    }
}
