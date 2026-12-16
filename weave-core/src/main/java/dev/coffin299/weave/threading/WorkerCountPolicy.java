package dev.coffin299.weave.threading;

/**
 * 設定とプロセッサ数からワーカー数を決める。共通プールは使わない。
 */
public final class WorkerCountPolicy {
    private WorkerCountPolicy() {
    }

    /**
     * @param auto true のときプロセッサ数から決める
     * @param configured 固定値。auto が false のときに使う
     * @param reserveMain true のとき論理プロセッサを1つ残す
     * @param availableProcessors 実行環境の論理プロセッサ数
     * @return 1以上のワーカー数
     */
    public static int resolve(boolean auto, int configured, boolean reserveMain, int availableProcessors) {
        if (configured < 1) {
            throw new IllegalArgumentException("worker_count は 1 以上です");
        }
        if (availableProcessors < 1) {
            throw new IllegalArgumentException("プロセッサ数は 1 以上です");
        }
        // 自動調整を切っている間は、CPUごとの差を設定値へ持ち込まない。
        if (!auto) {
            return configured;
        }
        int resolved = availableProcessors;
        if (reserveMain) {
            resolved = Math.max(1, resolved - 1);
        }
        return Math.max(1, resolved);
    }
}
