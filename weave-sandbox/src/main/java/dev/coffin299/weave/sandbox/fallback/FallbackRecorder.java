package dev.coffin299.weave.sandbox.fallback;

import java.util.concurrent.atomic.LongAdder;

/**
 * メインスレッドへ戻した回数と、安全性違反の回数。
 */
public final class FallbackRecorder {
    private final LongAdder fallbacks = new LongAdder();
    private final LongAdder violations = new LongAdder();

    /** 並列をやめてメインスレッドへ戻した。 */
    public void recordFallback() {
        fallbacks.increment();
    }

    /** 所有権や領域を外れたアクセス。 */
    public void recordViolation() {
        violations.increment();
    }

    /** @return フォールバック回数 */
    public long fallbackCount() {
        return fallbacks.sum();
    }

    /** @return 安全性違反回数 */
    public long violationCount() {
        return violations.sum();
    }
}
