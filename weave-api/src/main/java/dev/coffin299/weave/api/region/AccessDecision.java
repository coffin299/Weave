package dev.coffin299.weave.api.region;

/**
 * チャンクアクセスを並列のまま続けてよいかの判定。
 */
public enum AccessDecision {
    /** 所有リージョンの内側なのでワーカー継続を許す。 */
    ALLOW,
    /** 境界付近なのでメインスレッドへ戻す。 */
    FALLBACK,
    /** 別リージョンへのアクセス。メインスレッドへ戻し、違反として数える。 */
    VIOLATION
}
