package dev.coffin299.weave.industrial;

import dev.coffin299.weave.api.error.CycleDetectedException;
import dev.coffin299.weave.api.error.FatalIntegrityException;
import dev.coffin299.weave.api.industrial.IndustrialNode;
import dev.coffin299.weave.api.industrial.NodeId;
import dev.coffin299.weave.api.industrial.NodeResult;
import dev.coffin299.weave.api.industrial.NodeSnapshot;
import dev.coffin299.weave.api.task.TaskHandle;
import dev.coffin299.weave.api.task.TaskPriority;
import dev.coffin299.weave.threading.WorkerPool;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * 波面ごとにスナップショットを作り、独立ノードの計算をワーカーへ渡し、コミットは呼び出し元で行う。
 */
public final class GraphExecutor {
    /**
     * @param graph ノードの取得元
     * @param plan 循環チェック済みであるべき実行計画
     * @param pool 計算用ワーカー。リージョンにはピン留めしない
     * @param committer 呼び出し元スレッドで実行される
     * @param parallel false のとき計算も呼び出し元で行う
     * @param maxParallel 1波面で同時に走らせる計算の上限
     * @return コミットできたノードと隔離したノード
     */
    public ExecutionReport execute(
            GraphManager graph,
            GraphPlan plan,
            WorkerPool pool,
            ResultCommitter committer,
            boolean parallel,
            int maxParallel) {
        if (Thread.currentThread().getName().startsWith("weave-worker-")) {
            throw new IllegalStateException("グラフの待機をワーカー上で行うとデッドロックします");
        }
        if (plan.cyclic()) {
            throw new CycleDetectedException("循環依存のためグラフを実行しません: " + plan.cyclicNodes());
        }
        if (maxParallel < 1) {
            throw new IllegalArgumentException("max_parallel_nodes は 1 以上です");
        }
        Set<NodeId> isolated = new HashSet<>();
        List<NodeId> committed = new ArrayList<>();
        for (List<NodeId> wave : plan.waves()) {
            List<IndustrialNode> runnable = new ArrayList<>();
            for (NodeId id : wave) {
                if (blocked(id, isolated, plan)) {
                    isolated.add(id);
                    continue;
                }
                runnable.add(graph.node(id));
            }
            if (runnable.isEmpty()) {
                continue;
            }
            List<NodeSnapshot> snapshots = new ArrayList<>(runnable.size());
            for (IndustrialNode node : runnable) {
                // スナップショットは所有側のスレッドで作る。
                snapshots.add(node.createSnapshot());
            }
            NodeResult[] results = new NodeResult[runnable.size()];
            if (!parallel) {
                computeOnCaller(runnable, snapshots, results, isolated);
            } else {
                computeOnWorkers(runnable, snapshots, results, isolated, pool, maxParallel);
            }
            for (int index = 0; index < runnable.size(); index++) {
                IndustrialNode node = runnable.get(index);
                if (isolated.contains(node.getNodeId()) || results[index] == null) {
                    isolated.add(node.getNodeId());
                    continue;
                }
                try {
                    committer.commit(node, snapshots.get(index), results[index]);
                    committed.add(node.getNodeId());
                } catch (FatalIntegrityException fatal) {
                    throw fatal;
                } catch (RuntimeException failure) {
                    // 検証失敗は未反映なので、そのノードと後続だけを隔離する。
                    isolated.add(node.getNodeId());
                }
            }
        }
        return new ExecutionReport(false, List.copyOf(committed), List.copyOf(isolated));
    }

    private static void computeOnCaller(
            List<IndustrialNode> runnable,
            List<NodeSnapshot> snapshots,
            NodeResult[] results,
            Set<NodeId> isolated) {
        for (int index = 0; index < runnable.size(); index++) {
            try {
                results[index] = runnable.get(index).compute(snapshots.get(index));
            } catch (RuntimeException failure) {
                // 計算失敗はノード単位で隔離し、他の独立ノードは続ける。
                isolated.add(runnable.get(index).getNodeId());
            }
        }
    }

    private static void computeOnWorkers(
            List<IndustrialNode> runnable,
            List<NodeSnapshot> snapshots,
            NodeResult[] results,
            Set<NodeId> isolated,
            WorkerPool pool,
            int maxParallel) {
        for (int start = 0; start < runnable.size(); start += maxParallel) {
            int end = Math.min(runnable.size(), start + maxParallel);
            TaskHandle[] handles = new TaskHandle[end - start];
            for (int index = start; index < end; index++) {
                int captured = index;
                IndustrialNode node = runnable.get(index);
                NodeSnapshot snapshot = snapshots.get(index);
                // region を渡さないので、この計算はリージョン所有者を奪わない。
                handles[index - start] = pool.submit(() -> results[captured] = node.compute(snapshot), TaskPriority.NORMAL, null);
            }
            for (int index = start; index < end; index++) {
                try {
                    handles[index - start].await(2L, TimeUnit.MINUTES);
                } catch (ExecutionException | TimeoutException failure) {
                    isolated.add(runnable.get(index).getNodeId());
                    if (failure.getCause() instanceof Error error) {
                        throw error;
                    }
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    isolated.add(runnable.get(index).getNodeId());
                }
            }
        }
    }

    private static boolean blocked(NodeId id, Set<NodeId> isolated, GraphPlan plan) {
        ArrayDeque<NodeId> pending = new ArrayDeque<>(plan.incoming().getOrDefault(id, Set.of()));
        Set<NodeId> seen = new HashSet<>();
        while (!pending.isEmpty()) {
            NodeId prerequisite = pending.removeFirst();
            if (!seen.add(prerequisite)) {
                continue;
            }
            if (isolated.contains(prerequisite)) {
                return true;
            }
            pending.addAll(plan.incoming().getOrDefault(prerequisite, Set.of()));
        }
        return false;
    }
}
