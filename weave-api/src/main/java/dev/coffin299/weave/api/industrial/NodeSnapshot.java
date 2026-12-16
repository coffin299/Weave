package dev.coffin299.weave.api.industrial;

/**
 * ワーカーへ渡してよい不変の入力。Minecraftの可変オブジェクトを持たない。
 */
public interface NodeSnapshot {
    /** @return スナップショット元のノード */
    NodeId nodeId();

    /** @return 入力世代。コミット前に変化していないことを確かめる */
    long generation();

    /** @return 内容の指紋。世代が同じでも中身の変化を検出する */
    String fingerprint();
}
