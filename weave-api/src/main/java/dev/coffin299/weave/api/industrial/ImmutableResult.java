package dev.coffin299.weave.api.industrial;

/**
 * 計算結果だけを運ぶ不変値。
 *
 * @param nodeId ノード
 * @param sourceGeneration 計算に使った世代
 * @param successful 計算が成功したか
 */
public record ImmutableResult(NodeId nodeId, long sourceGeneration, boolean successful) implements NodeResult {
    public ImmutableResult {
        if (nodeId == null) {
            throw new IllegalArgumentException("ノードIDは必須です");
        }
    }
}
