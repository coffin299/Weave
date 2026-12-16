package dev.coffin299.weave.region;

import dev.coffin299.weave.api.error.OwnershipViolationException;
import dev.coffin299.weave.api.region.RegionExecutionState;
import dev.coffin299.weave.api.region.RegionId;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * リージョンごとに単一所有者を保証する。移動中は新規取得を拒否する。
 */
public final class RegionManager {
    static final long NO_OWNER = -1L;

    private final ConcurrentMap<RegionId, Slot> slots = new ConcurrentHashMap<>();

    /**
     * 空いているリージョン、または同じスレッドが既に持つリージョンを取得する。
     *
     * @param id リージョン
     * @param threadId 取得するスレッド
     * @param desired 取得後の状態。{@link RegionExecutionState#TRANSFERRING} は不可
     * @return 取得できた場合だけ true
     */
    public boolean tryAcquire(RegionId id, long threadId, RegionExecutionState desired) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(desired, "desired");
        if (desired == RegionExecutionState.TRANSFERRING) {
            throw new IllegalArgumentException("取得先に TRANSFERRING は指定できません");
        }
        return slot(id).tryAcquire(threadId, desired);
    }

    /**
     * 所有者が実行を終えたときに呼ぶ。
     *
     * @param id リージョン
     * @param threadId 現在の所有者
     */
    public void release(RegionId id, long threadId) {
        slot(id).release(threadId);
    }

    /**
     * 所有者だけが移動を開始できる。開始後は所有者が消え、処理を止める。
     *
     * @param id リージョン
     * @param threadId 現在の所有者
     */
    public void beginTransfer(RegionId id, long threadId) {
        slot(id).beginTransfer(threadId);
    }

    /**
     * 移動を完了し、新しい所有者を決める。
     *
     * @param id リージョン
     * @param newOwner 移動先スレッド
     * @param newState 移動後の状態
     */
    public void completeTransfer(RegionId id, long newOwner, RegionExecutionState newState) {
        Objects.requireNonNull(newState, "newState");
        if (newState == RegionExecutionState.TRANSFERRING) {
            throw new IllegalArgumentException("移動完了先に TRANSFERRING は指定できません");
        }
        slot(id).completeTransfer(newOwner, newState);
    }

    /** チャンクのアンロード中は新規タスクを止める。 */
    public void pauseForUnload(RegionId id) {
        slot(id).pause();
    }

    /** @return 指定スレッドが現在の所有者か */
    public boolean isOwner(RegionId id, long threadId) {
        return slot(id).isOwner(threadId);
    }

    /** @return 現在の実行状態 */
    public RegionExecutionState state(RegionId id) {
        return slot(id).state();
    }

    /** @return 使用中のリージョン数 */
    public int activeCount() {
        int active = 0;
        for (Slot slot : slots.values()) {
            if (slot.isActive()) {
                active++;
            }
        }
        return active;
    }

    /** @return 診断用の一覧 */
    public List<RegionView> list() {
        List<RegionView> views = new ArrayList<>();
        for (var entry : slots.entrySet()) {
            views.add(entry.getValue().view(entry.getKey()));
        }
        return List.copyOf(views);
    }

    private Slot slot(RegionId id) {
        return slots.computeIfAbsent(id, key -> new Slot());
    }

    /** 診断用のリージョン状態。 */
    public record RegionView(
            RegionId id,
            RegionExecutionState state,
            long ownerThreadId,
            boolean accepting,
            boolean active) {
    }

    private static final class Slot {
        private final ReentrantLock lock = new ReentrantLock();
        private RegionExecutionState state = RegionExecutionState.MAIN_THREAD;
        private long ownerThreadId = NO_OWNER;
        private boolean accepting = true;

        private boolean tryAcquire(long threadId, RegionExecutionState desired) {
            lock.lock();
            try {
                if (!accepting) {
                    return false;
                }
                if (state == RegionExecutionState.TRANSFERRING) {
                    return false;
                }
                if (ownerThreadId != NO_OWNER && ownerThreadId != threadId) {
                    return false;
                }
                ownerThreadId = threadId;
                state = desired;
                return true;
            } finally {
                lock.unlock();
            }
        }

        private void release(long threadId) {
            lock.lock();
            try {
                if (ownerThreadId != threadId) {
                    throw new OwnershipViolationException("所有していないリージョンは解放できません");
                }
                ownerThreadId = NO_OWNER;
                state = RegionExecutionState.MAIN_THREAD;
            } finally {
                lock.unlock();
            }
        }

        private void beginTransfer(long threadId) {
            lock.lock();
            try {
                if (ownerThreadId != threadId) {
                    throw new OwnershipViolationException("所有者だけがリージョン移動を開始できます");
                }
                // 所有者を外してから TRANSFERRING にすることで、移動中の処理を止める。
                ownerThreadId = NO_OWNER;
                state = RegionExecutionState.TRANSFERRING;
            } finally {
                lock.unlock();
            }
        }

        private void completeTransfer(long newOwner, RegionExecutionState newState) {
            lock.lock();
            try {
                if (state != RegionExecutionState.TRANSFERRING) {
                    throw new OwnershipViolationException("移動中ではないリージョンは完了できません");
                }
                state = newState;
                ownerThreadId = newOwner;
            } finally {
                lock.unlock();
            }
        }

        private void pause() {
            lock.lock();
            try {
                accepting = false;
            } finally {
                lock.unlock();
            }
        }

        private boolean isOwner(long threadId) {
            lock.lock();
            try {
                return ownerThreadId == threadId && state != RegionExecutionState.TRANSFERRING;
            } finally {
                lock.unlock();
            }
        }

        private RegionExecutionState state() {
            lock.lock();
            try {
                return state;
            } finally {
                lock.unlock();
            }
        }

        private boolean isActive() {
            lock.lock();
            try {
                return ownerThreadId != NO_OWNER || state == RegionExecutionState.TRANSFERRING;
            } finally {
                lock.unlock();
            }
        }

        private RegionView view(RegionId id) {
            lock.lock();
            try {
                boolean active = ownerThreadId != NO_OWNER || state == RegionExecutionState.TRANSFERRING;
                return new RegionView(id, state, ownerThreadId, accepting, active);
            } finally {
                lock.unlock();
            }
        }
    }
}
