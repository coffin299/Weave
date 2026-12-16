package dev.coffin299.weave.sandbox.compatibility;

import dev.coffin299.weave.api.compatibility.CompatibilityLevel;
import dev.coffin299.weave.api.compatibility.UnknownModPolicy;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * MODごとの互換性台帳。未登録は設定された未知MOD方針になり、初期値は LEGACY。
 */
public final class CompatibilityRegistry {
    private final Map<String, ModCompatibility> entries = new ConcurrentHashMap<>();
    private final UnknownModPolicy unknownModPolicy;
    private final boolean autoDowngrade;

    public CompatibilityRegistry(UnknownModPolicy unknownModPolicy, boolean autoDowngrade) {
        this.unknownModPolicy = unknownModPolicy;
        this.autoDowngrade = autoDowngrade;
    }

    /**
     * @param modId MOD ID
     * @return 登録済みレベル。無ければ未知MOD方針
     */
    public CompatibilityLevel resolve(String modId) {
        ModCompatibility existing = entries.get(modId);
        if (existing != null) {
            return existing.level();
        }
        CompatibilityLevel level = switch (unknownModPolicy) {
            case LEGACY -> CompatibilityLevel.LEGACY;
            case DISABLED -> CompatibilityLevel.DISABLED;
        };
        if (autoDowngrade) {
            entries.putIfAbsent(modId, new ModCompatibility(modId, level, "未知のMODのため安全側で扱います"));
        }
        return level;
    }

    /**
     * @param modId MOD ID
     * @param level レベル
     * @param reason 判断理由
     */
    public void note(String modId, CompatibilityLevel level, String reason) {
        entries.put(modId, new ModCompatibility(modId, level, reason));
    }

    /** @return 記録があればその内容 */
    public Optional<ModCompatibility> inspect(String modId) {
        return Optional.ofNullable(entries.get(modId));
    }

    /** @return MOD ID順の一覧 */
    public List<ModCompatibility> list() {
        return entries.values().stream()
                .sorted(Comparator.comparing(ModCompatibility::modId))
                .toList();
    }
}
