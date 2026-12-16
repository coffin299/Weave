package dev.coffin299.weave.bench;

import dev.coffin299.weave.api.task.TaskPriority;
import dev.coffin299.weave.metrics.EngineMetrics;
import dev.coffin299.weave.threading.WorkerPool;
import java.util.concurrent.TimeUnit;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.TearDown;
import org.openjdk.jmh.annotations.Warmup;

/** 空タスクを専用プールへ投入して完了を待つ。 */
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@State(Scope.Benchmark)
@Fork(1)
@Warmup(iterations = 1, time = 1)
@Measurement(iterations = 2, time = 1)
public class QueueSubmitBenchmark {
    private WorkerPool pool;

    /** 計測用の4ワーカーを起動する。 */
    @Setup(Level.Trial)
    public void setUp() {
        pool = new WorkerPool(4, 1024, true, new EngineMetrics());
    }

    /** ワーカーを止める。 */
    @TearDown(Level.Trial)
    public void tearDown() {
        pool.close();
    }

    /** 1件の投入と完了待ち。 */
    @Benchmark
    public void submitAndAwait() throws Exception {
        pool.submit(() -> {
        }, TaskPriority.NORMAL, null).await(5, TimeUnit.SECONDS);
    }
}
