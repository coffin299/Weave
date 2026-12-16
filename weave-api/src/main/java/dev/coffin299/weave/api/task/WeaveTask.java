package dev.coffin299.weave.api.task;

/**
 * ワーカープールへ渡す処理。Minecraftの可変オブジェクトをキャプチャしないこと。
 */
@FunctionalInterface
public interface WeaveTask {
    /**
     * タスク本体。
     *
     * @throws Exception 呼び出し元へ伝播させる失敗
     */
    void run() throws Exception;

    /** @return 診断用の名前 */
    default String name() {
        return "task";
    }
}
