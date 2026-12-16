package dev.coffin299.weave;

import com.mojang.logging.LogUtils;
import dev.coffin299.weave.config.WeaveServerConfig;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import dev.coffin299.weave.command.WeaveCommands;
import dev.coffin299.weave.event.WeaveServerEvents;
import org.slf4j.Logger;

/**
 * Weave本体。スケジューラは論理サーバーの起動時だけ動かす。
 */
@Mod(WeaveMod.MOD_ID)
public class WeaveMod {
    /** 設定とコマンドで共通のMOD ID。 */
    public static final String MOD_ID = "weave";
    /** 共通ログ。 */
    public static final Logger LOGGER = LogUtils.getLogger();

    public WeaveMod(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.SERVER, WeaveServerConfig.SPEC);
        modEventBus.addListener(this::onCommonSetup);
        NeoForge.EVENT_BUS.register(WeaveServerEvents.class);
        NeoForge.EVENT_BUS.register(WeaveCommands.class);
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        LOGGER.info("Weaveの共通セットアップが完了しました");
    }
}
