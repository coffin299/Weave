package dev.coffin299.weave.metrics;

import java.util.concurrent.atomic.LongAdder;

/**
 * ワーカーの成功、失敗、拒否と実行時間。
 */
public final class EngineMetrics {
    private final LongAdder completed = new LongAdder();
    private final LongAdder failed = new LongAdder();
    private final LongAdder rejected = new LongAdder();
    private final LongAdder executionNanos = new LongAdder();

    /** 成功した実行時間を加算する。 */
    public void recordSuccess(long nanos) {
        completed.increment();
        executionNanos.add(Math.max(0L, nanos));
    }

    /** 失敗した実行時間を加算する。例外そのものは握りつぶさない。 */
    public void recordFailure(long nanos) {
        failed.increment();
        executionNanos.add(Math.max(0L, nanos));
    }

    /** 容量超過で受け付けなかった回数。 */
    public void recordRejection() {
        rejected.increment();
    }

    /** @return 成功数 */
    public long completed() {
        return completed.sum();
    }

    /** @return 失敗数 */
    public long failed() {
        return failed.sum();
    }

    /** @return 拒否数 */
    public long rejected() {
        return rejected.sum();
    }

    /** @return 成功と失敗を合わせた平均実行時間。件数が無ければ 0 */
    public double averageExecutionMillis() {
        long count = completed.sum() + failed.sum();
        if (count == 0L) {
            return 0.0d;
        }
        return (executionNanos.sum() / (double) count) / 1_000_000.0d;
    }
}
