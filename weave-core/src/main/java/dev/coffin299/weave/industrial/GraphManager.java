package dev.coffin299.weave.industrial;

import dev.coffin299.weave.api.industrial.IndustrialNode;
import dev.coffin299.weave.api.industrial.NodeId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 依存関係の登録とトポロジカルソート。循環は実行計画に残し、黙って並列化しない。
 */
public final class GraphManager {
    private final Map<NodeId, IndustrialNode> nodes = new LinkedHashMap<>();
    private final Map<NodeId, Set<NodeId>> outgoing = new HashMap<>();
    private final Map<NodeId, Set<NodeId>> incoming = new HashMap<>();

    /**
     * @param node 登録するノード
     */
    public synchronized void addNode(IndustrialNode node) {
        Objects.requireNonNull(node, "node");
        NodeId id = node.getNodeId();
        if (nodes.containsKey(id)) {
            throw new IllegalArgumentException("ノードが重複しています: " + id);
        }
        nodes.put(id, node);
        outgoing.put(id, new LinkedHashSet<>());
        incoming.put(id, new LinkedHashSet<>());
    }

    /**
     * {@code prerequisite} の完了後にだけ {@code dependent} を実行する。
     *
     * @param prerequisite 先に終わらせるノード
     * @param dependent 後続ノード
     */
    public synchronized void addDependency(NodeId prerequisite, NodeId dependent) {
        Objects.requireNonNull(prerequisite, "prerequisite");
        Objects.requireNonNull(dependent, "dependent");
        if (!nodes.containsKey(prerequisite) || !nodes.containsKey(dependent)) {
            throw new IllegalArgumentException("未登録のノードは依存関係にできません");
        }
        outgoing.get(prerequisite).add(dependent);
        incoming.get(dependent).add(prerequisite);
    }

    /** @return ノードが無いか */
    public synchronized boolean isEmpty() {
        return nodes.isEmpty();
    }

    /** @return 登録数 */
    public synchronized int size() {
        return nodes.size();
    }

    /**
     * @param id ノードID
     * @return 登録済みノード
     */
    public synchronized IndustrialNode node(NodeId id) {
        IndustrialNode node = nodes.get(id);
        if (node == null) {
            throw new IllegalArgumentException("ノードがありません: " + id);
        }
        return node;
    }

    /** @return 登録順のID */
    public synchronized List<NodeId> nodeIds() {
        return List.copyOf(nodes.keySet());
    }

    /** @return 波面、または循環ノードを含む計画 */
    public synchronized GraphPlan compile() {
        Map<NodeId, Integer> degree = new HashMap<>();
        for (NodeId id : nodes.keySet()) {
            degree.put(id, incoming.get(id).size());
        }
        LinkedHashSet<NodeId> remaining = new LinkedHashSet<>(nodes.keySet());
        List<List<NodeId>> waves = new ArrayList<>();
        while (!remaining.isEmpty()) {
            List<NodeId> wave = new ArrayList<>();
            for (NodeId id : remaining) {
                if (degree.get(id) == 0) {
                    wave.add(id);
                }
            }
            if (wave.isEmpty()) {
                return GraphPlan.cycle(List.copyOf(remaining), copyIncoming());
            }
            waves.add(List.copyOf(wave));
            remaining.removeAll(new LinkedHashSet<>(wave));
            for (NodeId finished : wave) {
                for (NodeId next : outgoing.getOrDefault(finished, Set.of())) {
                    degree.merge(next, -1, Integer::sum);
                }
            }
        }
        return GraphPlan.acyclic(waves, copyIncoming());
    }

    private Map<NodeId, Set<NodeId>> copyIncoming() {
        Map<NodeId, Set<NodeId>> copy = new LinkedHashMap<>();
        for (var entry : incoming.entrySet()) {
            copy.put(entry.getKey(), Set.copyOf(entry.getValue()));
        }
        return Map.copyOf(copy);
    }
}
