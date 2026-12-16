package dev.coffin299.weave.api.industrial;

/**
 * 工業グラフ上のノード識別子。
 *
 * @param value 空でない識別子
 */
public record NodeId(String value) {
    public NodeId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("ノードIDは空にできません");
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
