package dev.coffin299.weave.api.region;

/**
 * リージョンをどの実行コンテキストが所有しているか。
 * 移動中は処理を止める。
 */
public enum RegionExecutionState {
    /** メインスレッドが所有者。 */
    MAIN_THREAD,
    /** 単一のワーカースレッドが所有者。 */
    WORKER_THREAD,
    /** 所有権の受け渡し中。この間は新規処理を受け付けない。 */
    TRANSFERRING
}
