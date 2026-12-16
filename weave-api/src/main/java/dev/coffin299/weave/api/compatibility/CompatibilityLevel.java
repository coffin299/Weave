package dev.coffin299.weave.api.compatibility;

/**
 * MOD処理をどの程度Weaveの並列経路に載せるか。
 */
public enum CompatibilityLevel {
    /** 安全性を確認済みの処理。 */
    SAFE,
    /** Weaveのアダプターを通した処理。 */
    ADAPTED,
    /** 通常のメインスレッド処理。未知のMODの初期値。 */
    LEGACY,
    /** 既知の問題により実行対象から外す。 */
    DISABLED
}
