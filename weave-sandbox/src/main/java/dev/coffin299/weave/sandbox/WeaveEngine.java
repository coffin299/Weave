package dev.coffin299.weave.sandbox;

import dev.coffin299.weave.api.compatibility.CompatibilityLevel;
import dev.coffin299.weave.api.industrial.IndustrialNode;
import dev.coffin299.weave.api.industrial.NodeId;
import dev.coffin299.weave.api.region.AccessDecision;
import dev.coffin299.weave.api.region.RegionExecutionState;
import dev.coffin299.weave.api.region.RegionId;
import dev.coffin299.weave.api.region.RegionMessage;
import dev.coffin299.weave.industrial.ExecutionReport;
import dev.coffin299.weave.industrial.GraphExecutor;
import dev.coffin299.weave.industrial.GraphManager;
import dev.coffin299.weave.industrial.GraphPlan;
import dev.coffin299.weave.lifecycle.EngineLifecycle;
import dev.coffin299.weave.metrics.EngineMetrics;
import dev.coffin299.weave.region.RegionLayout;
import dev.coffin299.weave.region.RegionMailbox;
import dev.coffin299.weave.region.RegionManager;
import dev.coffin299.weave.sandbox.compatibility.CompatibilityRegistry;
import dev.coffin299.weave.sandbox.fallback.FallbackRecorder;
import dev.coffin299.weave.sandbox.guard.AccessGuard;
import dev.coffin299.weave.sandbox.guard.ThreadGuard;
import dev.coffin299.weave.sandbox.ownership.OwnershipGuard;
import dev.coffin299.weave.sandbox.validation.CommitGuard;
import dev.coffin299.weave.sandbox.validation.SnapshotValidator;
import dev.coffin299.weave.threading.WorkerPool;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Minecraftに依存しないWeaveエンジン。サーバー層がTickの前後から呼ぶ。
 */
public final class WeaveEngine implements EngineLifecycle {
    private final EngineConfig config;
    private final EngineMetrics metrics = new EngineMetrics();
    private final WorkerPool pool;
    private final RegionManager regions = new RegionManager();
    private final RegionMailbox mailbox = new RegionMailbox();
    private final RegionLayout layout;
    private final GraphManager graph = new GraphManager();
    private final GraphExecutor executor = new GraphExecutor();
    private final FallbackRecorder fallbacks = new FallbackRecorder();
    private final CommitGuard commits;
    private final CompatibilityRegistry compatibility;
    private final OwnershipGuard ownership;
    private final ThreadGuard threadGuard;
    private final AccessGuard accessGuard;
    private final AtomicBoolean running = new AtomicBoolean(true);
    private final AtomicBoolean debug;
    private volatile ExecutionReport lastGraphReport = new ExecutionReport(false, List.of(), List.of());

    public WeaveEngine(EngineConfig config) {
        this.config = config;
        this.pool = new WorkerPool(config.resolvedWorkers(), config.queueCapacity(), config.workStealing(), metrics);
        this.layout = new RegionLayout(config.regionSize(), config.safetyMargin());
        this.commits = new CommitGuard(config.snapshotValidation(), config.commitValidation(), new SnapshotValidator());
        this.compatibility = new CompatibilityRegistry(config.unknownModPolicy(), config.autoDowngrade());
        this.ownership = new OwnershipGuard(fallbacks);
        this.threadGuard = new ThreadGuard(fallbacks);
        this.accessGuard = new AccessGuard(layout, fallbacks);
        this.debug = new AtomicBoolean(config.debug());
    }

    /** @return 起動に使った設定 */
    public EngineConfig config() {
        return config;
    }

    /** @return 計測 */
    public EngineMetrics metrics() {
        return metrics;
    }

    /** @return グラフ */
    public GraphManager graph() {
        return graph;
    }

    /** @return 直近のグラフ実行結果 */
    public ExecutionReport lastGraphReport() {
        return lastGraphReport;
    }

    /** @return 互換性台帳 */
    public CompatibilityRegistry compatibility() {
        return compatibility;
    }

    /** @return ワーカーの状態 */
    public List<WorkerPool.WorkerSnapshot> threads() {
        return pool.snapshots();
    }

    /** @return リージョンの状態 */
    public List<RegionManager.RegionView> regions() {
        return regions.list();
    }

    /** @return 詳細ログを出すか */
    public boolean debug() {
        return debug.get();
    }

    /** @param enabled 詳細ログ */
    public void setDebug(boolean enabled) {
        debug.set(enabled);
    }

    /**
     * ロード済みMODを台帳へ入れる。工業MODも含め、未検証なら LEGACY のまま。
     *
     * @param modId MOD ID
     * @param reason 理由
     */
    public void classifyMod(String modId, String reason) {
        CompatibilityLevel level = switch (config.unknownModPolicy()) {
            case LEGACY -> CompatibilityLevel.LEGACY;
            case DISABLED -> CompatibilityLevel.DISABLED;
        };
        compatibility.note(modId, level, reason);
    }

    /** @param node 後から実行する工業ノード */
    public void registerNode(IndustrialNode node) {
        graph.addNode(node);
    }

    /**
     * @param prerequisite 先に完了するノード
     * @param dependent 後続
     */
    public void addDependency(NodeId prerequisite, NodeId dependent) {
        graph.addDependency(prerequisite, dependent);
    }

    /**
     * グラフが有効なときだけ実行する。循環は実行せずフォールバックとして数える。
     *
     * @return 今回の結果。無効または空なら直前の結果
     */
    public ExecutionReport runRegisteredGraph() {
        if (!running.get() || !config.graphEnabled() || graph.isEmpty()) {
            return lastGraphReport;
        }
        GraphPlan plan = graph.compile();
        if (plan.cyclic()) {
            fallbacks.recordFallback();
            ExecutionReport skipped = new ExecutionReport(true, List.of(), plan.cyclicNodes());
            lastGraphReport = skipped;
            return skipped;
        }
        ExecutionReport report = executor.execute(
                graph,
                plan,
                pool,
                commits,
                config.maxParallelNodes() > 1,
                config.maxParallelNodes());
        lastGraphReport = report;
        return report;
    }

    /**
     * 所有スレッドに届いたメールを取り出す。中身の適用は呼び出し側が所有権を持ったまま行う。
     *
     * @param threadId 所有者
     * @return 取り出したメール。リージョン経路が無効なら空
     */
    public List<RegionMessage> drainForThread(long threadId) {
        if (!config.regionEnabled()) {
            return List.of();
        }
        List<RegionMessage> messages = new ArrayList<>();
        for (RegionManager.RegionView view : regions.list()) {
            if (view.ownerThreadId() == threadId && view.accepting()) {
                messages.addAll(mailbox.drain(view.id(), regions, threadId));
            }
        }
        return List.copyOf(messages);
    }

    /** @return 取得できたか */
    public boolean acquireRegion(RegionId id, long threadId, RegionExecutionState state) {
        return ownership.acquire(regions, id, threadId, state);
    }

    /** @param workerThread ワーカーからの書き込みなら true */
    public void checkWorldWrite(boolean workerThread) {
        threadGuard.checkWorldWrite(workerThread);
    }

    /**
     * @param owner 所有リージョン
     * @param chunkX チャンクX
     * @param chunkZ チャンクZ
     * @return アクセス判定
     */
    public AccessDecision evaluateChunk(RegionId owner, int chunkX, int chunkZ) {
        return accessGuard.evaluate(owner, chunkX, chunkZ);
    }

    /** @return メールボックス。テストと診断から使う */
    public RegionMailbox mailbox() {
        return mailbox;
    }

    /** @return リージョン管理 */
    public RegionManager regionManager() {
        return regions;
    }

    /** @return 現在の稼働状況 */
    public EngineStatus status() {
        return new EngineStatus(
                pool.workerCount(),
                pool.aliveWorkers(),
                regions.activeCount(),
                pool.queuedTasks(),
                metrics.averageExecutionMillis(),
                fallbacks.fallbackCount(),
                fallbacks.violationCount());
    }

    @Override
    public boolean isRunning() {
        return running.get();
    }

    @Override
    public void close() {
        if (!running.compareAndSet(true, false)) {
            return;
        }
        pool.close();
    }
}
