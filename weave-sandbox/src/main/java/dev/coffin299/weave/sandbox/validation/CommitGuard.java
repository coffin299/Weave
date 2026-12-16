package dev.coffin299.weave.sandbox.validation;

import dev.coffin299.weave.api.error.CommitValidationException;
import dev.coffin299.weave.api.error.FatalIntegrityException;
import dev.coffin299.weave.api.industrial.IndustrialNode;
import dev.coffin299.weave.api.industrial.NodeId;
import dev.coffin299.weave.api.industrial.NodeResult;
import dev.coffin299.weave.api.industrial.NodeSnapshot;
import dev.coffin299.weave.industrial.ResultCommitter;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 世代が変わったコミットを拒否し、反映途中の失敗は再実行しない。
 */
public final class CommitGuard implements ResultCommitter {
    private final Set<NodeId> poisoned = ConcurrentHashMap.newKeySet();
    private final boolean snapshotValidation;
    private final boolean commitValidation;
    private final SnapshotValidator validator;

    public CommitGuard(boolean snapshotValidation, boolean commitValidation, SnapshotValidator validator) {
        this.snapshotValidation = snapshotValidation;
        this.commitValidation = commitValidation;
        this.validator = validator;
    }

    @Override
    public void commit(IndustrialNode node, NodeSnapshot snapshot, NodeResult result) {
        NodeId id = node.getNodeId();
        if (poisoned.contains(id)) {
            throw new FatalIntegrityException("部分適用後の再実行を拒否しました: " + id);
        }
        if (snapshotValidation) {
            validator.ensureUnchanged(snapshot, node.createSnapshot());
        }
        if (commitValidation && result.sourceGeneration() != snapshot.generation()) {
            throw new CommitValidationException("結果の世代がスナップショットと一致しません");
        }
        try {
            node.commit(result);
        } catch (Throwable failure) {
            // どこまで反映されたか分からないので、同じ結果の再実行を禁止する。
            poisoned.add(id);
            if (failure instanceof FatalIntegrityException fatal) {
                throw fatal;
            }
            throw new FatalIntegrityException("コミットが失敗したため再実行を禁止します: " + id, failure);
        }
    }

    /** @return 再実行を禁止したノードか */
    public boolean isPoisoned(NodeId id) {
        return poisoned.contains(id);
    }
}
