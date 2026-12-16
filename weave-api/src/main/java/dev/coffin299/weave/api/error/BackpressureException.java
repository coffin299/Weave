package dev.coffin299.weave.api.error;

/**
 * キュー容量を超えたため、タスクを受け付けなかった。
 */
public class BackpressureException extends RuntimeException {
    public BackpressureException(String message) {
        super(message);
    }
}
