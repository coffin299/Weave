package dev.coffin299.weave.sandbox.guard;

import dev.coffin299.weave.api.region.AccessDecision;
import dev.coffin299.weave.api.region.RegionId;
import dev.coffin299.weave.region.RegionLayout;
import dev.coffin299.weave.sandbox.fallback.FallbackRecorder;

/**
 * 所有リージョンの外と、境界マージンへのアクセスをメインスレッドへ戻す。
 */
public final class AccessGuard {
    private final RegionLayout layout;
    private final FallbackRecorder recorder;

    public AccessGuard(RegionLayout layout, FallbackRecorder recorder) {
        this.layout = layout;
        this.recorder = recorder;
    }

    /**
     * @param owner 現在の処理が所有するリージョン
     * @param chunkX アクセス先チャンクX
     * @param chunkZ アクセス先チャンクZ
     * @return 継続、フォールバック、違反のいずれか
     */
    public AccessDecision evaluate(RegionId owner, int chunkX, int chunkZ) {
        RegionId actual = layout.regionOf(owner.dimension(), chunkX, chunkZ);
        if (!actual.equals(owner)) {
            recorder.recordViolation();
            recorder.recordFallback();
            return AccessDecision.VIOLATION;
        }
        if (!layout.isInterior(owner, chunkX, chunkZ)) {
            recorder.recordFallback();
            return AccessDecision.FALLBACK;
        }
        return AccessDecision.ALLOW;
    }
}
