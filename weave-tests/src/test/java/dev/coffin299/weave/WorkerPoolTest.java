package dev.coffin299.weave;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.coffin299.weave.api.error.BackpressureException;
import dev.coffin299.weave.api.region.RegionId;
import dev.coffin299.weave.api.task.TaskHandle;
import dev.coffin299.weave.api.task.TaskPriority;
import dev.coffin299.weave.metrics.EngineMetrics;
import dev.coffin299.weave.threading.WorkerCountPolicy;
import dev.coffin299.weave.threading.WorkerPool;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** ワーカープールの並列実行、優先度、キャンセル、停止を検証する。 */
class WorkerPoolTest {
    @Test
    @DisplayName("ワーカーが並列にタスクを完了する")
    void ワーカーが並列にタスクを完了する() throws Exception {
        WorkerPool pool = new WorkerPool(4, 100, true, new EngineMetrics());
        try {
            AtomicInteger completed = new AtomicInteger();
            TaskHandle[] handles = new TaskHandle[40];
            for (int index = 0; index < handles.length; index++) {
                handles[index] = pool.submit(completed::incrementAndGet, TaskPriority.NORMAL, null);
            }
            for (TaskHandle handle : handles) {
                handle.await(5, TimeUnit.SECONDS);
            }
            assertEquals(40, completed.get());
        } finally {
            pool.close();
        }
    }

    @Test
    @DisplayName("優先度の高いタスクが先に実行される")
    void 優先度の高いタスクが先に実行される() throws Exception {
        WorkerPool pool = new WorkerPool(1, 10, false, new EngineMetrics());
        try {
            CountDownLatch started = new CountDownLatch(1);
            CountDownLatch release = new CountDownLatch(1);
            pool.submit(() -> {
                started.countDown();
                assertTrue(release.await(5, TimeUnit.SECONDS));
            }, TaskPriority.CRITICAL, null);
            assertTrue(started.await(5, TimeUnit.SECONDS));
            List<String> order = new ArrayList<>();
            TaskHandle low = pool.submit(() -> order.add("low"), TaskPriority.LOW, null);
            TaskHandle high = pool.submit(() -> order.add("high"), TaskPriority.HIGH, null);
            release.countDown();
            high.await(5, TimeUnit.SECONDS);
            low.await(5, TimeUnit.SECONDS);
            assertEquals(List.of("high", "low"), order);
        } finally {
            pool.close();
        }
    }

    @Test
    @DisplayName("キャンセルされたタスクは実行されない")
    void キャンセルされたタスクは実行されない() throws Exception {
        WorkerPool pool = new WorkerPool(1, 10, false, new EngineMetrics());
        try {
            CountDownLatch started = new CountDownLatch(1);
            CountDownLatch release = new CountDownLatch(1);
            pool.submit(() -> {
                started.countDown();
                assertTrue(release.await(5, TimeUnit.SECONDS));
            }, TaskPriority.CRITICAL, null);
            assertTrue(started.await(5, TimeUnit.SECONDS));
            AtomicInteger ran = new AtomicInteger();
            TaskHandle cancelled = pool.submit(ran::incrementAndGet, TaskPriority.NORMAL, null);
            assertTrue(cancelled.cancel());
            release.countDown();
            assertThrows(CancellationException.class, () -> cancelled.await(5, TimeUnit.SECONDS));
            assertEquals(0, ran.get());
        } finally {
            pool.close();
        }
    }

    @Test
    @DisplayName("キュー上限を超えるとバックプレッシャーになる")
    void キュー上限を超えるとバックプレッシャーになる() throws Exception {
        EngineMetrics metrics = new EngineMetrics();
        WorkerPool pool = new WorkerPool(1, 1, false, metrics);
        try {
            CountDownLatch started = new CountDownLatch(1);
            CountDownLatch release = new CountDownLatch(1);
            pool.submit(() -> {
                started.countDown();
                assertTrue(release.await(5, TimeUnit.SECONDS));
            }, TaskPriority.CRITICAL, null);
            assertTrue(started.await(5, TimeUnit.SECONDS));
            pool.submit(() -> {
            }, TaskPriority.NORMAL, null);
            assertThrows(BackpressureException.class, () -> pool.submit(() -> {
            }, TaskPriority.NORMAL, null));
            assertEquals(1, metrics.rejected());
            release.countDown();
        } finally {
            pool.close();
        }
    }

    @Test
    @DisplayName("シャットダウン後にワーカースレッドが残らない")
    void シャットダウン後にワーカースレッドが残らない() throws Exception {
        WorkerPool pool = new WorkerPool(3, 10, true, new EngineMetrics());
        TaskHandle handle = pool.submit(() -> {
        }, TaskPriority.NORMAL, null);
        handle.await(5, TimeUnit.SECONDS);
        pool.shutdown();
        pool.shutdown();
        for (WorkerPool.WorkerSnapshot snapshot : pool.snapshots()) {
            assertFalse(snapshot.alive(), snapshot.name());
            assertTrue(snapshot.name().startsWith("weave-worker-"));
        }
        assertEquals(0, pool.aliveWorkers());
    }

    @Test
    @DisplayName("タスク例外がプールを止めない")
    void タスク例外がプールを止めない() throws Exception {
        WorkerPool pool = new WorkerPool(1, 10, false, new EngineMetrics());
        try {
            TaskHandle failed = pool.submit(() -> {
                throw new IllegalStateException("想定した失敗");
            }, TaskPriority.NORMAL, null);
            ExecutionException error = assertThrows(ExecutionException.class, () -> failed.await(5, TimeUnit.SECONDS));
            assertEquals("想定した失敗", error.getCause().getMessage());
            AtomicInteger ran = new AtomicInteger();
            pool.submit(ran::incrementAndGet, TaskPriority.NORMAL, null).await(5, TimeUnit.SECONDS);
            assertEquals(1, ran.get());
        } finally {
            pool.close();
        }
    }

    @Test
    @DisplayName("リージョンタスクは空きワーカーに奪われない")
    void リージョンタスクは空きワーカーに奪われない() throws Exception {
        WorkerPool pool = new WorkerPool(2, 10, true, new EngineMetrics());
        try {
            RegionId region = new RegionId("minecraft:overworld", 3, 4);
            CountDownLatch started = new CountDownLatch(1);
            CountDownLatch release = new CountDownLatch(1);
            AtomicReference<String> firstThread = new AtomicReference<>();
            AtomicReference<String> secondThread = new AtomicReference<>();
            AtomicLong secondStarted = new AtomicLong();
            AtomicLong unscopedFinished = new AtomicLong();
            pool.submit(() -> {
                firstThread.set(Thread.currentThread().getName());
                started.countDown();
                assertTrue(release.await(5, TimeUnit.SECONDS));
            }, TaskPriority.CRITICAL, region);
            assertTrue(started.await(5, TimeUnit.SECONDS));
            TaskHandle second = pool.submit(() -> {
                secondStarted.set(System.nanoTime());
                secondThread.set(Thread.currentThread().getName());
            }, TaskPriority.NORMAL, region);
            pool.submit(() -> unscopedFinished.set(System.nanoTime()), TaskPriority.NORMAL, null);
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
            while (unscopedFinished.get() == 0L && System.nanoTime() < deadline) {
                Thread.sleep(10L);
            }
            assertTrue(unscopedFinished.get() > 0L);
            assertEquals(0L, secondStarted.get());
            release.countDown();
            second.await(5, TimeUnit.SECONDS);
            assertEquals(firstThread.get(), secondThread.get());
            assertTrue(secondStarted.get() >= unscopedFinished.get());
        } finally {
            pool.close();
        }
    }

    @Test
    @DisplayName("大量のタスクを取りこぼさない")
    void 大量のタスクを取りこぼさない() throws Exception {
        int count = 10_000;
        WorkerPool pool = new WorkerPool(4, count, true, new EngineMetrics());
        try {
            AtomicInteger completed = new AtomicInteger();
            TaskHandle[] handles = new TaskHandle[count];
            for (int index = 0; index < count; index++) {
                handles[index] = pool.submit(completed::incrementAndGet, TaskPriority.NORMAL, null);
            }
            for (TaskHandle handle : handles) {
                handle.await(30, TimeUnit.SECONDS);
            }
            assertEquals(count, completed.get());
        } finally {
            pool.close();
        }
    }

    @Test
    @DisplayName("自動ワーカー数は設定で固定できる")
    void 自動ワーカー数は設定で固定できる() {
        assertEquals(6, WorkerCountPolicy.resolve(false, 6, true, 16));
        assertEquals(15, WorkerCountPolicy.resolve(true, 6, true, 16));
        assertEquals(1, WorkerCountPolicy.resolve(true, 6, true, 1));
    }
}
