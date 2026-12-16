package dev.coffin299.weave.gametest;

import dev.coffin299.weave.WeaveMod;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * 並列フラグが既定オフのとき、エンティティTickが続くことを見る。
 */
@GameTestHolder(WeaveMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class WeaveGameTests {
    private WeaveGameTests() {
    }

    /**
     * 空の構造に豚を出し、Tickが進むまで待つ。
     *
     * @param helper テストヘルパー
     */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void entityTickAdvancesWhileParallelFlagsOff(GameTestHelper helper) {
        var pig = helper.spawn(EntityType.PIG, 1, 1, 1);
        int start = pig.tickCount;
        helper.succeedWhen(() -> {
            if (pig.tickCount <= start) {
                throw new GameTestAssertException("Tickが進んでいません");
            }
        });
    }
}
