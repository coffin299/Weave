package dev.coffin299.weave.region;

import dev.coffin299.weave.api.error.OwnershipViolationException;
import dev.coffin299.weave.api.region.RegionId;
import dev.coffin299.weave.api.region.RegionMessage;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ConcurrentMap;

/**
 * リージョン間の依頼を直接実行せず、宛先の所有者だけが取り出せるように積む。
 */
public final class RegionMailbox {
    private final ConcurrentMap<RegionId, Queue<RegionMessage>> boxes = new ConcurrentHashMap<>();

    /**
     * 依頼を積む。ここではワールドを変更しない。
     *
     * @param message 宛先付きの依頼
     */
    public void post(RegionMessage message) {
        Objects.requireNonNull(message, "message");
        boxes.computeIfAbsent(message.to(), key -> new ConcurrentLinkedQueue<>()).add(message);
    }

    /**
     * 所有者だけが依頼を取り出す。
     *
     * @param id 宛先リージョン
     * @param regions 所有権の確認先
     * @param threadId 取り出そうとしているスレッド
     * @return 積まれていた依頼。空の場合もある
     */
    public List<RegionMessage> drain(RegionId id, RegionManager regions, long threadId) {
        if (!regions.isOwner(id, threadId)) {
            throw new OwnershipViolationException("所有スレッドだけがメールボックスを取り出せます");
        }
        Queue<RegionMessage> box = boxes.get(id);
        if (box == null) {
            return List.of();
        }
        List<RegionMessage> drained = new ArrayList<>();
        RegionMessage message;
        while ((message = box.poll()) != null) {
            drained.add(message);
        }
        return List.copyOf(drained);
    }

    /** @return 未取得の依頼数 */
    public int size(RegionId id) {
        Queue<RegionMessage> box = boxes.get(id);
        if (box == null) {
            return 0;
        }
        return box.size();
    }
}
