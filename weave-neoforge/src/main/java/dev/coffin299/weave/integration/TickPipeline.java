package dev.coffin299.weave.integration;

import dev.coffin299.weave.WeaveMod;
import dev.coffin299.weave.api.error.FatalIntegrityException;

/**
 * 登録済みのWeave処理だけを、バニラTickの前に所有スレッドで走らせる。
 * エンティティ、ブロックエンティティ、ランダムTick、スケジュールTickは置換しない。
 */
public final class TickPipeline {
    /** フラグがオフのときはワールドの処理順を変えない。 */
    public void beforeVanillaTick(WeaveRuntime runtime) {
        if (runtime.engine() == null) {
            return;
        }
        if (runtime.engine().config().regionEnabled()) {
            // 届いたメールを所有者のスレッドで取り出す。中身はワールドへ自動適用しない。
            runtime.engine().drainForThread(Thread.currentThread().threadId());
        }
        if (!runtime.engine().config().graphEnabled()) {
            return;
        }
        try {
            runtime.engine().runRegisteredGraph();
        } catch (FatalIntegrityException fatal) {
            WeaveMod.LOGGER.error("グラフの反映で整合性を保証できなくなりました", fatal);
            runtime.onFatal(fatal);
        }
    }
}
