package dev.coffin299.weave.api.task;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * 投入済みタスクの完了とキャンセル。実行開始前のキャンセルだけを保証する。
 */
public interface TaskHandle {
    /**
     * まだ始まっていないタスクを取り消す。
     *
     * @return 今回の呼び出しで取り消せた場合は true
     */
    boolean cancel();

    /** @return 取り消されているか */
    boolean isCancelled();

    /** @return 成功、失敗、キャンセルのいずれかで終わったか */
    boolean isDone();

    /**
     * 完了まで待つ。
     *
     * @param timeout 待ち時間
     * @param unit 単位
     * @throws InterruptedException 待機が中断された
     * @throws ExecutionException タスクが例外で終わった
     * @throws TimeoutException 時間内に終わらなかった
     */
    void await(long timeout, TimeUnit unit) throws InterruptedException, ExecutionException, TimeoutException;
}
