package dev.coffin299.weave.api.region;

/**
 * リージョン間で受け渡す依頼。受け取った側が所有権を持つときだけ処理する。
 *
 * @param from 送信元
 * @param to 送信先
 * @param payload ワールドオブジェクトを含まない文字列ペイロード
 */
public record RegionMessage(RegionId from, RegionId to, String payload) {
    public RegionMessage {
        if (from == null || to == null) {
            throw new IllegalArgumentException("送信元と送信先は必須です");
        }
        if (payload == null) {
            throw new IllegalArgumentException("ペイロードはnullにできません");
        }
    }
}
