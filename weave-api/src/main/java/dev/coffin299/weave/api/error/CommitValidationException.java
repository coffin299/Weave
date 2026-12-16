package dev.coffin299.weave.api.error;

/**
 * コミット前の検証に失敗した。この例外の時点ではワールドを変更していない。
 */
public class CommitValidationException extends RuntimeException {
    public CommitValidationException(String message) {
        super(message);
    }
}
