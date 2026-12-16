package dev.coffin299.weave.region;

import dev.coffin299.weave.api.region.RegionId;

/**
 * チャンク座標とリージョンの対応。寸法は設定値であり、確定仕様ではない。
 */
public final class RegionLayout {
    private final int size;
    private final int margin;

    /**
     * @param size 1リージョンの一辺のチャンク数
     * @param margin 境界としてメインスレッドへ戻すチャンク幅
     */
    public RegionLayout(int size, int margin) {
        if (size < 1) {
            throw new IllegalArgumentException("リージョンサイズは 1 以上です");
        }
        if (margin < 0) {
            throw new IllegalArgumentException("安全マージンは 0 以上です");
        }
        this.size = size;
        this.margin = margin;
    }

    /** @return 一辺のチャンク数 */
    public int size() {
        return size;
    }

    /** @return 安全マージン */
    public int margin() {
        return margin;
    }

    /**
     * 負のチャンク座標でも境界がずれないよう、床除算でリージョンを決める。
     *
     * @param dimension ディメンションID
     * @param chunkX チャンクX
     * @param chunkZ チャンクZ
     * @return そのチャンクが属するリージョン
     */
    public RegionId regionOf(String dimension, int chunkX, int chunkZ) {
        int regionX = Math.floorDiv(chunkX, size);
        int regionZ = Math.floorDiv(chunkZ, size);
        return new RegionId(dimension, regionX, regionZ);
    }

    /**
     * @param region 所有リージョン
     * @param chunkX チャンクX
     * @param chunkZ チャンクZ
     * @return マージンを除いた内側なら true
     */
    public boolean isInterior(RegionId region, int chunkX, int chunkZ) {
        if (!contains(region, chunkX, chunkZ)) {
            return false;
        }
        int originX = region.x() * size;
        int originZ = region.z() * size;
        int localX = chunkX - originX;
        int localZ = chunkZ - originZ;
        // 端から margin チャンクは隣接リージョンと干渉し得るので内側に数えない。
        return localX >= margin && localX < size - margin && localZ >= margin && localZ < size - margin;
    }

    /**
     * @param region リージョン
     * @param chunkX チャンクX
     * @param chunkZ チャンクZ
     * @return そのチャンクがリージョンの矩形に入るか
     */
    public boolean contains(RegionId region, int chunkX, int chunkZ) {
        return regionOf(region.dimension(), chunkX, chunkZ).equals(region);
    }
}
