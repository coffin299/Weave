package dev.coffin299.weave.threading;

import dev.coffin299.weave.api.error.BackpressureException;
import dev.coffin299.weave.api.region.RegionId;
import dev.coffin299.weave.api.task.TaskHandle;
import dev.coffin299.weave.api.task.TaskPriority;
import dev.coffin299.weave.api.task.WeaveTask;
import dev.coffin299.weave.metrics.EngineMetrics;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.ReentrantLock;

/**
 * 固定数の専用ワーカー。{@code ForkJoinPool.commonPool()} には依存しない。
 * リージョン付きタスクはハッシュでピン留めし、ワークスティーリングの対象にしない。
 */
public final class WorkerPool implements AutoCloseable {
    private static final int STATE_QUEUED = 0;
    private static final int STATE_RUNNING = 4;
    private static final int STATE_SUCCESS = 1;
    private static final int STATE_FAILED = 2;
    private static final int STATE_CANCELLED = 3;

    private final Worker[] workers;
    private final PriorityBlockingQueue<WorkItem> shared = new PriorityBlockingQueue<>();
    private final boolean workStealing;
    private final int capacity;
    private final EngineMetrics metrics;
    private final AtomicInteger waiting = new AtomicInteger();
    private final AtomicBoolean open = new AtomicBoolean(true);
    private final AtomicLong sequence = new AtomicLong();
    private final ReentrantLock submitLock = new ReentrantLock();

    /**
     * @param workerCount 起動するスレッド数
     * @param capacity 待機キューの上限
     * @param workStealing リージョン無しタスクを空きワーカーが取ってよいか
     * @param metrics 実行時間の記録先
     */
    public WorkerPool(int workerCount, int capacity, boolean workStealing, EngineMetrics metrics) {
        if (workerCount < 1) {
            throw new IllegalArgumentException("ワーカー数は 1 以上です");
        }
        if (capacity < 1) {
            throw new IllegalArgumentException("キュー容量は 1 以上です");
        }
        this.capacity = capacity;
        this.workStealing = workStealing;
        this.metrics = Objects.requireNonNull(metrics, "metrics");
        this.workers = new Worker[workerCount];
        for (int index = 0; index < workerCount; index++) {
            Worker worker = new Worker(index);
            workers[index] = worker;
            worker.thread.start();
        }
    }

    /**
     * タスクを積む。容量を超えたら実行せず {@link BackpressureException} を投げる。
     *
     * @param task 実行本体
     * @param priority 取り出し順
     * @param region ピン留め先。無いタスクだけがスティーリング対象
     * @return 完了とキャンセルのハンドル
     */
    public TaskHandle submit(WeaveTask task, TaskPriority priority, RegionId region) {
        Objects.requireNonNull(task, "task");
        Objects.requireNonNull(priority, "priority");
        submitLock.lock();
        try {
            if (!open.get()) {
                throw new RejectedExecutionException("ワーカープールは停止しています");
            }
            // 上限判定と加算を同じロック内で行い、超過分を実行キューへ載せない。
            if (waiting.get() >= capacity) {
                metrics.recordRejection();
                throw new BackpressureException("キュー容量を超えたため受け付けません");
            }
            waiting.incrementAndGet();
            WorkItem item = new WorkItem(task, priority, sequence.getAndIncrement());
            if (region != null) {
                workers[pin(region)].queue.offer(item);
            } else if (workStealing) {
                shared.offer(item);
            } else {
                int index = (int) Math.floorMod(item.sequence, workers.length);
                workers[index].queue.offer(item);
            }
            return item;
        } finally {
            submitLock.unlock();
        }
    }

    /** @return 設定上のワーカー数 */
    public int workerCount() {
        return workers.length;
    }

    /** @return まだ生存しているワーカー数 */
    public int aliveWorkers() {
        int alive = 0;
        for (Worker worker : workers) {
            if (worker.thread.isAlive()) {
                alive++;
            }
        }
        return alive;
    }

    /** @return 実行待ちのタスク数 */
    public int queuedTasks() {
        return Math.max(0, waiting.get());
    }

    /** @return 各ワーカーの名前と状態 */
    public List<WorkerSnapshot> snapshots() {
        List<WorkerSnapshot> copies = new ArrayList<>();
        for (Worker worker : workers) {
            copies.add(new WorkerSnapshot(worker.thread.getName(), worker.activity.get(), worker.thread.isAlive()));
        }
        return List.copyOf(copies);
    }

    /** 新規投入を止め、全ワーカーの終了を待つ。 */
    public void shutdown() {
        submitLock.lock();
        try {
            if (!open.compareAndSet(true, false)) {
                return;
            }
        } finally {
            submitLock.unlock();
        }
        for (Worker worker : workers) {
            worker.thread.interrupt();
        }
        for (Worker worker : workers) {
            try {
                worker.thread.join(10_000L);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("シャットダウンの待機が中断されました", interrupted);
            }
            if (worker.thread.isAlive()) {
                throw new IllegalStateException("ワーカーが停止しません: " + worker.thread.getName());
            }
        }
        // 停止後に残った共有キューは実行せずキャンセルする。
        discard(shared);
    }

    @Override
    public void close() {
        shutdown();
    }

    private int pin(RegionId region) {
        int hash = region.hashCode() & Integer.MAX_VALUE;
        return hash % workers.length;
    }

    private void discard(PriorityBlockingQueue<WorkItem> queue) {
        WorkItem item;
        while ((item = queue.poll()) != null) {
            waiting.decrementAndGet();
            item.finishCancelled();
        }
    }

    /** 診断用のワーカー状態。 */
    public record WorkerSnapshot(String name, WorkerActivity activity, boolean alive) {
    }

    private final class Worker implements Runnable {
        private final PriorityBlockingQueue<WorkItem> queue = new PriorityBlockingQueue<>();
        private final Thread thread;
        private final AtomicReference<WorkerActivity> activity = new AtomicReference<>(WorkerActivity.STARTING);

        private Worker(int index) {
            this.thread = new Thread(this, "weave-worker-" + index);
            this.thread.setDaemon(false);
            this.thread.setUncaughtExceptionHandler((failedThread, error) -> {
                System.err.println("Weaveワーカーが捕捉できない例外で終了しました: " + failedThread.getName());
                error.printStackTrace(System.err);
            });
        }

        @Override
        public void run() {
            activity.set(WorkerActivity.IDLE);
            try {
                while (open.get() || !queue.isEmpty()) {
                    WorkItem item;
                    try {
                        item = pollNext();
                    } catch (InterruptedException interrupted) {
                        if (!open.get()) {
                            break;
                        }
                        continue;
                    }
                    if (item == null) {
                        if (!open.get()) {
                            break;
                        }
                        continue;
                    }
                    waiting.decrementAndGet();
                    if (!open.get()) {
                        item.finishCancelled();
                        break;
                    }
                    if (!item.beginRun()) {
                        continue;
                    }
                    activity.set(WorkerActivity.RUNNING);
                    long startedAt = System.nanoTime();
                    try {
                        item.task.run();
                        item.finishSuccess();
                        metrics.recordSuccess(System.nanoTime() - startedAt);
                    } catch (Throwable failure) {
                        item.finishFailure(failure);
                        metrics.recordFailure(System.nanoTime() - startedAt);
                    } finally {
                        activity.set(WorkerActivity.IDLE);
                    }
                }
            } finally {
                discard(queue);
                activity.set(WorkerActivity.STOPPED);
            }
        }

        private WorkItem pollNext() throws InterruptedException {
            WorkItem local = queue.poll();
            if (local != null) {
                return local;
            }
            // 共有キューにあるのはリージョン無しタスクだけ。
            if (workStealing) {
                WorkItem stolen = shared.poll();
                if (stolen != null) {
                    return stolen;
                }
            }
            local = queue.poll(25L, TimeUnit.MILLISECONDS);
            if (local != null) {
                return local;
            }
            if (workStealing) {
                return shared.poll();
            }
            return null;
        }
    }

    private static final class WorkItem implements TaskHandle, Comparable<WorkItem> {
        private final WeaveTask task;
        private final TaskPriority priority;
        private final long sequence;
        private final AtomicInteger state = new AtomicInteger(STATE_QUEUED);
        private final CountDownLatch done = new CountDownLatch(1);
        private volatile Throwable error;

        private WorkItem(WeaveTask task, TaskPriority priority, long sequence) {
            this.task = task;
            this.priority = priority;
            this.sequence = sequence;
        }

        @Override
        public boolean cancel() {
            if (!state.compareAndSet(STATE_QUEUED, STATE_CANCELLED)) {
                return false;
            }
            done.countDown();
            return true;
        }

        @Override
        public boolean isCancelled() {
            return state.get() == STATE_CANCELLED;
        }

        @Override
        public boolean isDone() {
            int current = state.get();
            return current == STATE_SUCCESS || current == STATE_FAILED || current == STATE_CANCELLED;
        }

        @Override
        public void await(long timeout, TimeUnit unit) throws InterruptedException, ExecutionException, TimeoutException {
            if (!done.await(timeout, unit)) {
                throw new TimeoutException("タスクが時間内に終わりませんでした");
            }
            int current = state.get();
            if (current == STATE_FAILED) {
                throw new ExecutionException(error);
            }
            if (current == STATE_CANCELLED) {
                throw new CancellationException("タスクはキャンセルされました");
            }
            if (current != STATE_SUCCESS) {
                throw new IllegalStateException("タスクの完了状態が不正です: " + current);
            }
        }

        private boolean beginRun() {
            return state.compareAndSet(STATE_QUEUED, STATE_RUNNING);
        }

        private void finishSuccess() {
            if (state.compareAndSet(STATE_RUNNING, STATE_SUCCESS)) {
                done.countDown();
            }
        }

        private void finishFailure(Throwable failure) {
            if (state.compareAndSet(STATE_RUNNING, STATE_FAILED)) {
                this.error = failure;
                done.countDown();
            }
        }

        private void finishCancelled() {
            if (state.compareAndSet(STATE_QUEUED, STATE_CANCELLED)) {
                done.countDown();
            }
        }

        @Override
        public int compareTo(WorkItem other) {
            int byPriority = Integer.compare(other.priority.weight(), this.priority.weight());
            if (byPriority != 0) {
                return byPriority;
            }
            return Long.compare(this.sequence, other.sequence);
        }
    }
}
