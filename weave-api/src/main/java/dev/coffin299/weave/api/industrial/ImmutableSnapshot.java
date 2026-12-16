package dev.coffin299.weave.api.industrial;

/**
 * 追加の可変フィールドを持たないスナップショット。
 *
 * @param nodeId ノード
 * @param generation 入力世代
 * @param fingerprint 内容の指紋
 */
public record ImmutableSnapshot(NodeId nodeId, long generation, String fingerprint) implements NodeSnapshot {
    public ImmutableSnapshot {
        if (nodeId == null) {
            throw new IllegalArgumentException("ノードIDは必須です");
        }
        if (fingerprint == null) {
            throw new IllegalArgumentException("指紋はnullにできません");
        }
    }
}
