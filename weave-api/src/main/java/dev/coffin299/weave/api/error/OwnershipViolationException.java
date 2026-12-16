package dev.coffin299.weave.api.error;

/**
 * スレッドまたはリージョンの所有権に反する操作。
 */
public class OwnershipViolationException extends RuntimeException {
    public OwnershipViolationException(String message) {
        super(message);
    }
}
