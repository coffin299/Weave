package dev.coffin299.weave.sandbox.ownership;

import dev.coffin299.weave.api.region.RegionExecutionState;
import dev.coffin299.weave.api.region.RegionId;
import dev.coffin299.weave.region.RegionManager;
import dev.coffin299.weave.sandbox.fallback.FallbackRecorder;

/**
 * リージョン取得に失敗した処理をメインスレッド側の件数として残す。
 */
public final class OwnershipGuard {
    private final FallbackRecorder recorder;

    public OwnershipGuard(FallbackRecorder recorder) {
        this.recorder = recorder;
    }

    /**
     * @return 取得できた場合だけ true。失敗時はフォールバックを数える
     */
    public boolean acquire(RegionManager regions, RegionId id, long threadId, RegionExecutionState desired) {
        boolean acquired = regions.tryAcquire(id, threadId, desired);
        if (!acquired) {
            recorder.recordFallback();
        }
        return acquired;
    }
}
