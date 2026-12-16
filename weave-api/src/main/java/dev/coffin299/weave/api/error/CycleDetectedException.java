package dev.coffin299.weave.api.error;

/**
 * 工業グラフに循環が見つかった。並列実行はしない。
 */
public class CycleDetectedException extends RuntimeException {
    public CycleDetectedException(String message) {
        super(message);
    }
}
