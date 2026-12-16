package dev.coffin299.weave.industrial;

import dev.coffin299.weave.api.industrial.NodeId;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * トポロジカルソートの結果。循環がある計画は実行しない。
 */
public final class GraphPlan {
    private final List<List<NodeId>> waves;
    private final List<NodeId> cyclicNodes;
    private final Map<NodeId, Set<NodeId>> incoming;

    private GraphPlan(List<List<NodeId>> waves, List<NodeId> cyclicNodes, Map<NodeId, Set<NodeId>> incoming) {
        this.waves = waves;
        this.cyclicNodes = cyclicNodes;
        this.incoming = incoming;
    }

    static GraphPlan acyclic(List<List<NodeId>> waves, Map<NodeId, Set<NodeId>> incoming) {
        return new GraphPlan(List.copyOf(waves), List.of(), incoming);
    }

    static GraphPlan cycle(List<NodeId> cyclicNodes, Map<NodeId, Set<NodeId>> incoming) {
        return new GraphPlan(List.of(), List.copyOf(cyclicNodes), incoming);
    }

    /** @return 循環があるか */
    public boolean cyclic() {
        return !cyclicNodes.isEmpty();
    }

    /** @return 同時に実行してよいノードの列。前の波面が終わってから次へ進む */
    public List<List<NodeId>> waves() {
        return waves;
    }

    /** @return 循環に含まれたノード。無ければ空 */
    public List<NodeId> cyclicNodes() {
        return cyclicNodes;
    }

    /** @return 各ノードの前提 */
    public Map<NodeId, Set<NodeId>> incoming() {
        return incoming;
    }
}
