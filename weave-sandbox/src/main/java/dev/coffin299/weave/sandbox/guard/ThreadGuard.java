package dev.coffin299.weave.sandbox.guard;

import dev.coffin299.weave.api.error.OwnershipViolationException;
import dev.coffin299.weave.sandbox.fallback.FallbackRecorder;

/**
 * ワーカースレッドからのワールド書き込みを拒否する。
 */
public final class ThreadGuard {
    private final FallbackRecorder recorder;

    public ThreadGuard(FallbackRecorder recorder) {
        this.recorder = recorder;
    }

    /**
     * @param workerThread ワーカー上の書き込みなら true
     */
    public void checkWorldWrite(boolean workerThread) {
        if (!workerThread) {
            return;
        }
        recorder.recordViolation();
        recorder.recordFallback();
        throw new OwnershipViolationException("ワーカースレッドからワールドの可変データへ書き込めません");
    }
}
