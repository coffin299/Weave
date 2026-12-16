package dev.coffin299.weave.bench;

import dev.coffin299.weave.api.industrial.ImmutableResult;
import dev.coffin299.weave.api.industrial.ImmutableSnapshot;
import dev.coffin299.weave.api.industrial.IndustrialNode;
import dev.coffin299.weave.api.industrial.NodeId;
import dev.coffin299.weave.api.industrial.NodeResult;
import dev.coffin299.weave.api.industrial.NodeSnapshot;
import dev.coffin299.weave.industrial.GraphManager;
import dev.coffin299.weave.industrial.GraphPlan;
import java.util.concurrent.TimeUnit;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;

/** 64ノードの直列依存をトポロジカルソートする。 */
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@State(Scope.Benchmark)
@Fork(1)
@Warmup(iterations = 1, time = 1)
@Measurement(iterations = 2, time = 1)
public class GraphCompileBenchmark {
    private GraphManager graph;

    /** 直列の64ノードを作る。 */
    @Setup
    public void setUp() {
        graph = new GraphManager();
        NodeId previous = null;
        for (int index = 0; index < 64; index++) {
            NodeId id = new NodeId("n" + index);
            graph.addNode(new NoopNode(id));
            if (previous != null) {
                graph.addDependency(previous, id);
            }
            previous = id;
        }
    }

    /** @return ソート結果。最適化で消えないように返す */
    @Benchmark
    public GraphPlan compile() {
        return graph.compile();
    }

    private static final class NoopNode implements IndustrialNode {
        private final NodeId id;

        private NoopNode(NodeId id) {
            this.id = id;
        }

        @Override
        public NodeId getNodeId() {
            return id;
        }

        @Override
        public NodeSnapshot createSnapshot() {
            return new ImmutableSnapshot(id, 1L, "noop");
        }

        @Override
        public NodeResult compute(NodeSnapshot snapshot) {
            return new ImmutableResult(id, snapshot.generation(), true);
        }

        @Override
        public void commit(NodeResult result) {
            // 計測対象はソートだけなので反映しない。
        }
    }
}
