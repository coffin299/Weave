package dev.coffin299.weave.api.compatibility;

/**
 * 台帳に無いMODをどう扱うか。安全側は {@link #LEGACY}。
 */
public enum UnknownModPolicy {
    /** メインスレッドのまま実行する。 */
    LEGACY,
    /** 並列対象から外す。 */
    DISABLED
}
