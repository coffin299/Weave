package dev.coffin299.weave.industrial;

import dev.coffin299.weave.api.industrial.NodeId;
import java.util.List;

/**
 * 1回のグラフ実行でコミットできたノードと、失敗で切り離したノード。
 *
 * @param cyclic 循環のため実行しなかったか
 * @param committed コミットできたノード
 * @param isolated 実行またはコミットをしなかったノード
 */
public record ExecutionReport(boolean cyclic, List<NodeId> committed, List<NodeId> isolated) {
}
