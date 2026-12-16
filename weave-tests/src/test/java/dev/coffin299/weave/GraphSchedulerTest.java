package dev.coffin299.weave;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.coffin299.weave.api.error.CommitValidationException;
import dev.coffin299.weave.api.error.FatalIntegrityException;
import dev.coffin299.weave.api.industrial.ImmutableResult;
import dev.coffin299.weave.api.industrial.ImmutableSnapshot;
import dev.coffin299.weave.api.industrial.IndustrialNode;
import dev.coffin299.weave.api.industrial.NodeId;
import dev.coffin299.weave.api.industrial.NodeResult;
import dev.coffin299.weave.api.industrial.NodeSnapshot;
import dev.coffin299.weave.industrial.ExecutionReport;
import dev.coffin299.weave.industrial.GraphExecutor;
import dev.coffin299.weave.industrial.GraphManager;
import dev.coffin299.weave.industrial.GraphPlan;
import dev.coffin299.weave.metrics.EngineMetrics;
import dev.coffin299.weave.sandbox.validation.CommitGuard;
import dev.coffin299.weave.sandbox.validation.SnapshotValidator;
import dev.coffin299.weave.threading.WorkerPool;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 依存グラフ、循環、コミット順、ノード隔離を検証する。 */
class GraphSchedulerTest {
    @Test
    @DisplayName("独立ノードが同一波面になる")
    void 独立ノードが同一波面になる() {
        GraphManager graph = new GraphManager();
        List<String> log = new ArrayList<>();
        RecordingNode first = node("a", log, false, false);
        RecordingNode second = node("b", log, false, false);
        RecordingNode joined = node("c", log, false, false);
        graph.addNode(first);
        graph.addNode(second);
        graph.addNode(joined);
        graph.addDependency(first.getNodeId(), joined.getNodeId());
        graph.addDependency(second.getNodeId(), joined.getNodeId());
        GraphPlan plan = graph.compile();
        assertFalse(plan.cyclic());
        assertEquals(2, plan.waves().size());
        assertTrue(plan.waves().getFirst().contains(first.getNodeId()));
        assertTrue(plan.waves().getFirst().contains(second.getNodeId()));
        assertEquals(List.of(joined.getNodeId()), plan.waves().get(1));
    }

    @Test
    @DisplayName("循環依存を検出する")
    void 循環依存を検出する() {
        GraphManager graph = new GraphManager();
        List<String> log = new ArrayList<>();
        RecordingNode first = node("a", log, false, false);
        RecordingNode second = node("b", log, false, false);
        graph.addNode(first);
        graph.addNode(second);
        graph.addDependency(first.getNodeId(), second.getNodeId());
        graph.addDependency(second.getNodeId(), first.getNodeId());
        GraphPlan plan = graph.compile();
        assertTrue(plan.cyclic());
        assertTrue(plan.cyclicNodes().contains(first.getNodeId()));
        assertTrue(plan.cyclicNodes().contains(second.getNodeId()));
    }

    @Test
    @DisplayName("失敗したノードの後続は実行しない")
    void 失敗したノードの後続は実行しない() {
        GraphManager graph = new GraphManager();
        List<String> log = new ArrayList<>();
        RecordingNode failed = node("a", log, true, false);
        RecordingNode independent = node("b", log, false, false);
        RecordingNode dependent = node("c", log, false, false);
        graph.addNode(failed);
        graph.addNode(independent);
        graph.addNode(dependent);
        graph.addDependency(failed.getNodeId(), dependent.getNodeId());
        WorkerPool pool = new WorkerPool(2, 16, true, new EngineMetrics());
        try {
            ExecutionReport report = new GraphExecutor().execute(
                    graph,
                    graph.compile(),
                    pool,
                    new CommitGuard(true, true, new SnapshotValidator()),
                    true,
                    2);
            assertEquals(0, failed.commits.get());
            assertEquals(1, independent.commits.get());
            assertEquals(0, dependent.commits.get());
            assertTrue(report.isolated().contains(failed.getNodeId()));
            assertTrue(report.isolated().contains(dependent.getNodeId()));
            assertTrue(report.committed().contains(independent.getNodeId()));
        } finally {
            pool.close();
        }
    }

    @Test
    @DisplayName("依存順にコミットする")
    void 依存順にコミットする() {
        GraphManager graph = new GraphManager();
        List<String> log = new ArrayList<>();
        RecordingNode first = node("a", log, false, false);
        RecordingNode second = node("b", log, false, false);
        RecordingNode joined = node("c", log, false, false);
        graph.addNode(first);
        graph.addNode(second);
        graph.addNode(joined);
        graph.addDependency(first.getNodeId(), joined.getNodeId());
        graph.addDependency(second.getNodeId(), joined.getNodeId());
        WorkerPool pool = new WorkerPool(2, 16, true, new EngineMetrics());
        try {
            new GraphExecutor().execute(
                    graph,
                    graph.compile(),
                    pool,
                    new CommitGuard(true, true, new SnapshotValidator()),
                    true,
                    2);
            assertTrue(log.indexOf("c") > log.indexOf("a"));
            assertTrue(log.indexOf("c") > log.indexOf("b"));
            assertEquals(Thread.currentThread(), first.snapshotThread.get());
            assertTrue(first.computeThread.get().getName().startsWith("weave-worker-"));
            assertEquals(Thread.currentThread(), first.commitThread.get());
        } finally {
            pool.close();
        }
    }

    @Test
    @DisplayName("スナップショットが変化したらコミットしない")
    void スナップショットが変化したらコミットしない() {
        List<String> log = new ArrayList<>();
        RecordingNode node = node("a", log, false, false);
        CommitGuard guard = new CommitGuard(true, true, new SnapshotValidator());
        NodeSnapshot snapshot = node.createSnapshot();
        NodeResult result = node.compute(snapshot);
        node.generation.incrementAndGet();
        assertThrows(CommitValidationException.class, () -> guard.commit(node, snapshot, result));
        assertEquals(0, node.commits.get());
    }

    @Test
    @DisplayName("部分適用後の再実行を拒否する")
    void 部分適用後の再実行を拒否する() {
        List<String> log = new ArrayList<>();
        RecordingNode node = node("a", log, false, true);
        CommitGuard guard = new CommitGuard(true, true, new SnapshotValidator());
        NodeSnapshot snapshot = node.createSnapshot();
        NodeResult result = node.compute(snapshot);
        assertThrows(FatalIntegrityException.class, () -> guard.commit(node, snapshot, result));
        assertThrows(FatalIntegrityException.class, () -> guard.commit(node, snapshot, result));
        assertEquals(1, node.attempts.get());
        assertTrue(guard.isPoisoned(node.getNodeId()));
    }

    private static RecordingNode node(String id, List<String> log, boolean failCompute, boolean failCommit) {
        return new RecordingNode(id, log, failCompute, failCommit);
    }

    /** テスト用の純粋ノード。ワールドオブジェクトは持たない。 */
    private static final class RecordingNode implements IndustrialNode {
        private final NodeId id;
        private final List<String> log;
        private final boolean failCompute;
        private final boolean failCommit;
        private final AtomicLong generation = new AtomicLong(1);
        private final AtomicInteger commits = new AtomicInteger();
        private final AtomicInteger attempts = new AtomicInteger();
        private final AtomicReference<Thread> snapshotThread = new AtomicReference<>();
        private final AtomicReference<Thread> computeThread = new AtomicReference<>();
        private final AtomicReference<Thread> commitThread = new AtomicReference<>();

        private RecordingNode(String id, List<String> log, boolean failCompute, boolean failCommit) {
            this.id = new NodeId(id);
            this.log = log;
            this.failCompute = failCompute;
            this.failCommit = failCommit;
        }

        @Override
        public NodeId getNodeId() {
            return id;
        }

        @Override
        public NodeSnapshot createSnapshot() {
            snapshotThread.set(Thread.currentThread());
            long current = generation.get();
            return new ImmutableSnapshot(id, current, "g" + current);
        }

        @Override
        public NodeResult compute(NodeSnapshot snapshot) {
            computeThread.set(Thread.currentThread());
            if (failCompute) {
                throw new IllegalStateException("計算失敗");
            }
            return new ImmutableResult(id, snapshot.generation(), true);
        }

        @Override
        public void commit(NodeResult result) {
            attempts.incrementAndGet();
            commitThread.set(Thread.currentThread());
            if (failCommit) {
                throw new IllegalStateException("コミット失敗");
            }
            commits.incrementAndGet();
            synchronized (log) {
                log.add(id.value());
            }
        }
    }
}
