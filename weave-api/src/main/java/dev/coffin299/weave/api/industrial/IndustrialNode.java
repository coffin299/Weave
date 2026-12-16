package dev.coffin299.weave.api.industrial;

/**
 * 工場設備を依存関係のある計算ノードとして扱う。
 *
 * <p>{@code createSnapshot} と {@code commit} は所有権のあるスレッドで行う。
 * {@code compute} だけをワーカーで実行し、引数には不変スナップショットだけを渡す。
 */
public interface IndustrialNode {
    /** @return ノードID */
    NodeId getNodeId();

    /**
     * 所有権のあるコンテキストで入力をコピーする。
     *
     * @return 不変スナップショット
     */
    NodeSnapshot createSnapshot();

    /**
     * ワーカーで実行してよい純粋計算。
     *
     * @param snapshot {@link #createSnapshot()} が返した不変データ
     * @return 適用前の計算結果
     */
    NodeResult compute(NodeSnapshot snapshot);

    /**
     * 所有権のあるスレッドで結果を反映する。
     * 途中で失敗した場合、呼び出し側は同じ結果を再実行しない。
     *
     * @param result 検証済みの計算結果
     */
    void commit(NodeResult result);
}
