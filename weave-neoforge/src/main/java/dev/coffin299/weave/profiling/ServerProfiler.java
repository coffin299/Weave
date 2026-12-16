package dev.coffin299.weave.profiling;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;

/**
 * サーバーTickの所要時間を記録する。ワールドデータは変更しない。
 */
public final class ServerProfiler {
    private final boolean periodic;
    private final int sampleIntervalTicks;
    private final AtomicBoolean session = new AtomicBoolean();
    private final AtomicLong tickStart = new AtomicLong();
    private final AtomicLong tickCount = new AtomicLong();
    private final LongAdder tickNanos = new LongAdder();
    private final List<Long> samples = new ArrayList<>();

    public ServerProfiler(boolean periodic, int sampleIntervalTicks) {
        this.periodic = periodic;
        this.sampleIntervalTicks = sampleIntervalTicks;
    }

    /** Tick開始時刻を記録する。 */
    public void startTick() {
        tickStart.set(System.nanoTime());
    }

    /** Tick終了時刻から経過を加算し、必要なサンプルだけ残す。 */
    public void endTick() {
        long elapsed = Math.max(0L, System.nanoTime() - tickStart.get());
        tickNanos.add(elapsed);
        long count = tickCount.incrementAndGet();
        boolean intervalHit = periodic && sampleIntervalTicks > 0 && count % sampleIntervalTicks == 0L;
        if (session.get() || intervalHit) {
            addSample(elapsed);
        }
    }

    /** @return 起動後の平均MSPT。未計測なら 0 */
    public double averageMspt() {
        long count = tickCount.get();
        if (count == 0L) {
            return 0.0d;
        }
        return (tickNanos.sum() / (double) count) / 1_000_000.0d;
    }

    /** @return 開始メッセージ */
    public synchronized String startSession() {
        session.set(true);
        samples.clear();
        return "プロファイルを開始しました";
    }

    /** @return 停止時の要約 */
    public synchronized String stopSession() {
        session.set(false);
        if (samples.isEmpty()) {
            return "プロファイルを停止しました。サンプルはありません";
        }
        long total = 0L;
        long max = 0L;
        for (long sample : samples) {
            total += sample;
            if (sample > max) {
                max = sample;
            }
        }
        double average = (total / (double) samples.size()) / 1_000_000.0d;
        double maximum = max / 1_000_000.0d;
        return "プロファイルを停止しました。サンプル " + samples.size()
                + " 平均 " + String.format(Locale.ROOT, "%.3f", average) + " ms"
                + " 最大 " + String.format(Locale.ROOT, "%.3f", maximum) + " ms";
    }

    /** @return レポート用のサンプル数 */
    public synchronized int sampleCount() {
        return samples.size();
    }

    private synchronized void addSample(long elapsed) {
        samples.add(elapsed);
    }
}
