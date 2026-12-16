package dev.coffin299.weave.sandbox.validation;

import dev.coffin299.weave.api.error.CommitValidationException;
import dev.coffin299.weave.api.industrial.NodeSnapshot;

/**
 * スケジュール時とコミット時で入力が同じかを見る。
 */
public final class SnapshotValidator {
    /**
     * @param scheduled 計算前に取ったスナップショット
     * @param current コミット直前に取り直したスナップショット
     */
    public void ensureUnchanged(NodeSnapshot scheduled, NodeSnapshot current) {
        if (scheduled.generation() != current.generation()) {
            throw new CommitValidationException("世代が変化したためコミットしません");
        }
        if (!scheduled.fingerprint().equals(current.fingerprint())) {
            throw new CommitValidationException("スナップショットの内容が変化したためコミットしません");
        }
    }
}
