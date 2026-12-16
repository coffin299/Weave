package dev.coffin299.weave.industrial;

import dev.coffin299.weave.api.industrial.IndustrialNode;
import dev.coffin299.weave.api.industrial.NodeSnapshot;
import dev.coffin299.weave.api.industrial.NodeResult;

/**
 * 所有スレッドで行うコミット。実装側が世代検証と再実行禁止を担う。
 */
@FunctionalInterface
public interface ResultCommitter {
    /**
     * @param node 対象ノード
     * @param snapshot 計算に使ったスナップショット
     * @param result ワーカーが返した結果
     */
    void commit(IndustrialNode node, NodeSnapshot snapshot, NodeResult result);
}
