package dev.coffin299.weave.api.region;

/**
 * ディメンションとリージョン座標で領域を識別する不変値。
 *
 * @param dimension ディメンションID。例: {@code minecraft:overworld}
 * @param x リージョンX
 * @param z リージョンZ
 */
public record RegionId(String dimension, int x, int z) {
    public RegionId {
        if (dimension == null || dimension.isBlank()) {
            throw new IllegalArgumentException("ディメンションは空にできません");
        }
    }
}
