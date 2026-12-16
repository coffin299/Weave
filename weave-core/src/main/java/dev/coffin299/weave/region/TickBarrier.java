package dev.coffin299.weave.region;

import java.time.Duration;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * 並列処理の完了を揃える同期点。時間内に揃わなければ壊れたまま進めない。
 */
public final class TickBarrier {
    private final CyclicBarrier barrier;
    private final Duration timeout;

    /**
     * @param parties 揃える参加者数
     * @param timeout 最大待機
     */
    public TickBarrier(int parties, Duration timeout) {
        if (parties < 1) {
            throw new IllegalArgumentException("バリアの参加者は 1 以上です");
        }
        if (timeout == null || timeout.isNegative() || timeout.isZero()) {
            throw new IllegalArgumentException("バリアの待機時間は正の値が必要です");
        }
        this.barrier = new CyclicBarrier(parties);
        this.timeout = timeout;
    }

    /** 参加者全員が到着するまで待つ。 */
    public void arriveAndAwait() {
        try {
            barrier.await(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException timeoutFailure) {
            barrier.reset();
            throw new IllegalStateException("Tickバリアが時間内に揃いませんでした", timeoutFailure);
        } catch (BrokenBarrierException broken) {
            throw new IllegalStateException("Tickバリアが壊れました", broken);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Tickバリアの待機が中断されました", interrupted);
        }
    }
}
