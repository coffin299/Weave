package dev.coffin299.weave.config;

import dev.coffin299.weave.api.compatibility.UnknownModPolicy;
import dev.coffin299.weave.sandbox.EngineConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * サーバー設定。初期値ではリージョンとグラフの並列実行をオフにする。
 */
public final class WeaveServerConfig {
    public static final ModConfigSpec.BooleanValue ENABLED;
    public static final ModConfigSpec.BooleanValue DEBUG;
    public static final ModConfigSpec.BooleanValue SAFE_MODE;
    public static final ModConfigSpec.IntValue WORKER_COUNT;
    public static final ModConfigSpec.BooleanValue AUTO_WORKER_COUNT;
    public static final ModConfigSpec.BooleanValue WORK_STEALING;
    public static final ModConfigSpec.BooleanValue RESERVE_MAIN_THREAD;
    public static final ModConfigSpec.BooleanValue REGION_ENABLED;
    public static final ModConfigSpec.IntValue REGION_SIZE;
    public static final ModConfigSpec.IntValue SAFETY_MARGIN;
    public static final ModConfigSpec.BooleanValue PARALLEL_ENTITIES;
    public static final ModConfigSpec.BooleanValue PARALLEL_BLOCK_ENTITIES;
    public static final ModConfigSpec.BooleanValue PARALLEL_RANDOM_TICKS;
    public static final ModConfigSpec.BooleanValue PARALLEL_SCHEDULED_TICKS;
    public static final ModConfigSpec.BooleanValue GRAPH_ENABLED;
    public static final ModConfigSpec.IntValue MAX_PARALLEL_NODES;
    public static final ModConfigSpec.BooleanValue SNAPSHOT_VALIDATION;
    public static final ModConfigSpec.BooleanValue COMMIT_VALIDATION;
    public static final ModConfigSpec.BooleanValue CYCLE_DETECTION;
    public static final ModConfigSpec.EnumValue<UnknownModPolicy> UNKNOWN_MOD_POLICY;
    public static final ModConfigSpec.BooleanValue AUTO_DOWNGRADE;
    public static final ModConfigSpec.BooleanValue STRICT_VALIDATION;
    public static final ModConfigSpec.BooleanValue PROFILING_ENABLED;
    public static final ModConfigSpec.IntValue SAMPLE_INTERVAL_TICKS;
    public static final ModConfigSpec SPEC;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.comment("全般").push("general");
        ENABLED = builder.comment("Weaveを有効にする").define("enabled", true);
        DEBUG = builder.comment("詳細ログを出す").define("debug", false);
        SAFE_MODE = builder.comment("安全性違反のあと並列処理を続けない").define("safe_mode", true);
        builder.pop();

        builder.comment("ワーカー").push("threading");
        WORKER_COUNT = builder.comment("固定ワーカー数").defineInRange("worker_count", 6, 1, 128);
        AUTO_WORKER_COUNT = builder.comment("論理プロセッサ数からワーカー数を決める").define("auto_worker_count", false);
        WORK_STEALING = builder.comment("リージョンに属さないタスクだけを空きワーカーが取る").define("work_stealing", true);
        RESERVE_MAIN_THREAD = builder.comment("自動計算時にメインスレッド分のプロセッサを残す").define("reserve_main_thread", true);
        builder.pop();

        builder.comment("リージョン。サイズとマージンは検討値").push("region");
        REGION_ENABLED = builder.comment("リージョン経路を有効にする。バニラTickの置換ではない").define("enabled", false);
        REGION_SIZE = builder.comment("1リージョンの一辺のチャンク数").defineInRange("size", 8, 1, 64);
        SAFETY_MARGIN = builder.comment("境界としてメインスレッドへ戻すチャンク幅").defineInRange("safety_margin", 2, 0, 16);
        PARALLEL_ENTITIES = builder.comment("未検証のため、trueでもエンティティTickは並列化しない").define("parallel_entities", false);
        PARALLEL_BLOCK_ENTITIES = builder.comment("未検証のため、trueでもブロックエンティティTickは並列化しない").define("parallel_block_entities", false);
        PARALLEL_RANDOM_TICKS = builder.comment("未検証のため、trueでもランダムTickは並列化しない").define("parallel_random_ticks", false);
        PARALLEL_SCHEDULED_TICKS = builder.comment("未検証のため、trueでもスケジュールTickは並列化しない").define("parallel_scheduled_ticks", false);
        builder.pop();

        builder.comment("工業グラフ").push("graph");
        GRAPH_ENABLED = builder.comment("登録済みノードのグラフ実行を有効にする").define("enabled", false);
        MAX_PARALLEL_NODES = builder.comment("1波面で同時に計算するノード数").defineInRange("max_parallel_nodes", 6, 1, 128);
        SNAPSHOT_VALIDATION = builder.comment("コミット前に入力が変化していないことを確認する").define("snapshot_validation", true);
        COMMIT_VALIDATION = builder.comment("結果の世代がスナップショットと一致することを確認する").define("commit_validation", true);
        CYCLE_DETECTION = builder.comment("循環を診断へ残す。循環グラフは実行しない").define("cycle_detection", true);
        builder.pop();

        builder.comment("互換性").push("compatibility");
        UNKNOWN_MOD_POLICY = builder.comment("台帳に無いMODの扱い").defineEnum("unknown_mod_policy", UnknownModPolicy.LEGACY);
        AUTO_DOWNGRADE = builder.comment("未知のMODを台帳へ記録する").define("auto_downgrade", true);
        STRICT_VALIDATION = builder.comment("致命的な不整合ではサーバー停止を許す").define("strict_validation", true);
        builder.pop();

        builder.comment("計測").push("profiling");
        PROFILING_ENABLED = builder.comment("周期的にTick時間を記録する").define("enabled", true);
        SAMPLE_INTERVAL_TICKS = builder.comment("周期サンプルの間隔").defineInRange("sample_interval_ticks", 20, 1, 1200);
        builder.pop();

        SPEC = builder.build();
    }

    private WeaveServerConfig() {
    }

    /** @return サーバー起動後に読んだ設定 */
    public static Snapshot capture() {
        return new Snapshot(
                ENABLED.getAsBoolean(),
                DEBUG.getAsBoolean(),
                SAFE_MODE.getAsBoolean(),
                WORKER_COUNT.getAsInt(),
                AUTO_WORKER_COUNT.getAsBoolean(),
                WORK_STEALING.getAsBoolean(),
                RESERVE_MAIN_THREAD.getAsBoolean(),
                REGION_ENABLED.getAsBoolean(),
                REGION_SIZE.getAsInt(),
                SAFETY_MARGIN.getAsInt(),
                PARALLEL_ENTITIES.getAsBoolean(),
                PARALLEL_BLOCK_ENTITIES.getAsBoolean(),
                PARALLEL_RANDOM_TICKS.getAsBoolean(),
                PARALLEL_SCHEDULED_TICKS.getAsBoolean(),
                GRAPH_ENABLED.getAsBoolean(),
                MAX_PARALLEL_NODES.getAsInt(),
                SNAPSHOT_VALIDATION.getAsBoolean(),
                COMMIT_VALIDATION.getAsBoolean(),
                CYCLE_DETECTION.getAsBoolean(),
                UNKNOWN_MOD_POLICY.get(),
                AUTO_DOWNGRADE.getAsBoolean(),
                STRICT_VALIDATION.getAsBoolean(),
                PROFILING_ENABLED.getAsBoolean(),
                SAMPLE_INTERVAL_TICKS.getAsInt());
    }

    /**
     * 起動時に確定した設定値。
     *
     * @param enabled エンジンを起動するか
     * @param debug 詳細ログ
     * @param safeMode 違反後に並列を続けない
     * @param workerCount 固定ワーカー数
     * @param autoWorkerCount 自動ワーカー数
     * @param workStealing リージョン無しタスクの分散
     * @param reserveMainThread メインスレッド分を残す
     * @param regionEnabled リージョン経路
     * @param regionSize リージョンサイズ
     * @param safetyMargin 安全マージン
     * @param parallelEntities 未適用の設定値
     * @param parallelBlockEntities 未適用の設定値
     * @param parallelRandomTicks 未適用の設定値
     * @param parallelScheduledTicks 未適用の設定値
     * @param graphEnabled グラフ経路
     * @param maxParallelNodes 波面の並列数
     * @param snapshotValidation スナップショット検証
     * @param commitValidation コミット検証
     * @param cycleDetection 循環の診断
     * @param unknownModPolicy 未知MOD方針
     * @param autoDowngrade 未知MODの記録
     * @param strictValidation 致命時に停止を許す
     * @param profilingEnabled 周期計測
     * @param sampleIntervalTicks 計測間隔
     */
    public record Snapshot(
            boolean enabled,
            boolean debug,
            boolean safeMode,
            int workerCount,
            boolean autoWorkerCount,
            boolean workStealing,
            boolean reserveMainThread,
            boolean regionEnabled,
            int regionSize,
            int safetyMargin,
            boolean parallelEntities,
            boolean parallelBlockEntities,
            boolean parallelRandomTicks,
            boolean parallelScheduledTicks,
            boolean graphEnabled,
            int maxParallelNodes,
            boolean snapshotValidation,
            boolean commitValidation,
            boolean cycleDetection,
            UnknownModPolicy unknownModPolicy,
            boolean autoDowngrade,
            boolean strictValidation,
            boolean profilingEnabled,
            int sampleIntervalTicks) {

        /** @return エンジンへ渡す設定 */
        public EngineConfig toEngine() {
            return new EngineConfig(
                    workerCount,
                    autoWorkerCount,
                    workStealing,
                    reserveMainThread,
                    Runtime.getRuntime().availableProcessors(),
                    8192,
                    regionSize,
                    safetyMargin,
                    regionEnabled,
                    graphEnabled,
                    maxParallelNodes,
                    snapshotValidation,
                    commitValidation,
                    cycleDetection,
                    unknownModPolicy,
                    autoDowngrade,
                    strictValidation,
                    safeMode,
                    debug);
        }
    }
}
