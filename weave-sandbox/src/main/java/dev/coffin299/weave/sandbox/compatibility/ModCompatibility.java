package dev.coffin299.weave.sandbox.compatibility;

import dev.coffin299.weave.api.compatibility.CompatibilityLevel;

/**
 * 1つのMODに対する互換性の記録。
 *
 * @param modId MOD ID
 * @param level 適用レベル
 * @param reason そのレベルにした理由
 */
public record ModCompatibility(String modId, CompatibilityLevel level, String reason) {
}
