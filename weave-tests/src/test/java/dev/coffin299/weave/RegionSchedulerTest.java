package dev.coffin299.weave;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.coffin299.weave.api.error.OwnershipViolationException;
import dev.coffin299.weave.api.region.RegionExecutionState;
import dev.coffin299.weave.api.region.RegionId;
import dev.coffin299.weave.api.region.RegionMessage;
import dev.coffin299.weave.region.RegionLayout;
import dev.coffin299.weave.region.RegionMailbox;
import dev.coffin299.weave.region.RegionManager;
import dev.coffin299.weave.region.TickBarrier;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** リージョン所有権、メールボックス、バリアを検証する。 */
class RegionSchedulerTest {
    @Test
    @DisplayName("同一リージョンを二つのスレッドが同時に所有できない")
    void 同一リージョンを二つのスレッドが同時に所有できない() throws Exception {
        RegionManager manager = new RegionManager();
        RegionId id = new RegionId("minecraft:overworld", 0, 0);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger wins = new AtomicInteger();
        Thread first = contender(manager, id, 11L, ready, start, wins);
        Thread second = contender(manager, id, 12L, ready, start, wins);
        first.start();
        second.start();
        assertTrue(ready.await(5, TimeUnit.SECONDS));
        start.countDown();
        first.join(5_000L);
        second.join(5_000L);
        assertEquals(1, wins.get());
    }

    @Test
    @DisplayName("移動中のリージョンは新規実行を拒否する")
    void 移動中のリージョンは新規実行を拒否する() {
        RegionManager manager = new RegionManager();
        RegionId id = new RegionId("minecraft:overworld", 1, 2);
        assertTrue(manager.tryAcquire(id, 1L, RegionExecutionState.MAIN_THREAD));
        manager.beginTransfer(id, 1L);
        assertEquals(RegionExecutionState.TRANSFERRING, manager.state(id));
        assertFalse(manager.tryAcquire(id, 2L, RegionExecutionState.WORKER_THREAD));
        manager.completeTransfer(id, 2L, RegionExecutionState.WORKER_THREAD);
        assertTrue(manager.isOwner(id, 2L));
        assertFalse(manager.isOwner(id, 1L));
    }

    @Test
    @DisplayName("アンロード中は新規取得できない")
    void アンロード中は新規取得できない() {
        RegionManager manager = new RegionManager();
        RegionId id = new RegionId("minecraft:the_nether", 0, 0);
        manager.pauseForUnload(id);
        assertFalse(manager.tryAcquire(id, 1L, RegionExecutionState.MAIN_THREAD));
    }

    @Test
    @DisplayName("負のチャンク座標でもリージョンが分かれる")
    void 負のチャンク座標でもリージョンが分かれる() {
        RegionLayout layout = new RegionLayout(8, 2);
        RegionId region = layout.regionOf("minecraft:overworld", -1, -1);
        assertEquals(new RegionId("minecraft:overworld", -1, -1), region);
        assertFalse(layout.isInterior(region, -1, -1));
        assertTrue(layout.isInterior(region, -5, -5));
        assertEquals(new RegionId("minecraft:overworld", 0, 0), layout.regionOf("minecraft:overworld", 0, 0));
    }

    @Test
    @DisplayName("メールボックスは所有スレッドだけが取り出せる")
    void メールボックスは所有スレッドだけが取り出せる() {
        RegionManager manager = new RegionManager();
        RegionMailbox mailbox = new RegionMailbox();
        RegionId id = new RegionId("minecraft:overworld", 2, 2);
        assertTrue(manager.tryAcquire(id, 7L, RegionExecutionState.WORKER_THREAD));
        boolean[] executed = {false};
        mailbox.post(new RegionMessage(id, id, "move"));
        assertFalse(executed[0]);
        assertThrows(OwnershipViolationException.class, () -> mailbox.drain(id, manager, 8L));
        List<RegionMessage> drained = mailbox.drain(id, manager, 7L);
        assertEquals(1, drained.size());
        assertEquals("move", drained.getFirst().payload());
        assertEquals(0, mailbox.size(id));
    }

    @Test
    @DisplayName("バリアは全参加者の到着まで待つ")
    void バリアは全参加者の到着まで待つ() throws Exception {
        TickBarrier barrier = new TickBarrier(3, Duration.ofSeconds(2));
        CountDownLatch done = new CountDownLatch(3);
        AtomicReference<Throwable> error = new AtomicReference<>();
        for (int index = 0; index < 3; index++) {
            Thread participant = new Thread(() -> {
                try {
                    barrier.arriveAndAwait();
                } catch (Throwable throwable) {
                    error.set(throwable);
                } finally {
                    done.countDown();
                }
            });
            participant.start();
        }
        assertTrue(done.await(3, TimeUnit.SECONDS));
        assertEquals(null, error.get());
    }

    private static Thread contender(
            RegionManager manager,
            RegionId id,
            long threadId,
            CountDownLatch ready,
            CountDownLatch start,
            AtomicInteger wins) {
        return new Thread(() -> {
            ready.countDown();
            try {
                assertTrue(start.await(5, TimeUnit.SECONDS));
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return;
            }
            if (manager.tryAcquire(id, threadId, RegionExecutionState.WORKER_THREAD)) {
                wins.incrementAndGet();
            }
        });
    }
}
