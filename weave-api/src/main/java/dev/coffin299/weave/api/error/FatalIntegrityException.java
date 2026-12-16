package dev.coffin299.weave.api.error;

/**
 * 反映の途中失敗など、再実行すると重複や欠落が起きる不整合。
 * 同じ処理を自動では再実行しない。
 */
public class FatalIntegrityException extends RuntimeException {
    public FatalIntegrityException(String message) {
        super(message);
    }

    public FatalIntegrityException(String message, Throwable cause) {
        super(message, cause);
    }
}
