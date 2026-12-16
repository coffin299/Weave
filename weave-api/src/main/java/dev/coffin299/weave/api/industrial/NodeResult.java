package dev.coffin299.weave.api.industrial;

/**
 * {@code compute} の結果だけを持つ。ワールドへの適用は {@code commit} まで行わない。
 */
public interface NodeResult {
    /** @return 結果の対象ノード */
    NodeId nodeId();

    /** @return 計算に使った入力世代 */
    long sourceGeneration();

    /** @return 計算自体が成功したか */
    boolean successful();
}
