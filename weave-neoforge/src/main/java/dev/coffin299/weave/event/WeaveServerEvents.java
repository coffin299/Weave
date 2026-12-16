package dev.coffin299.weave.event;

import dev.coffin299.weave.WeaveMod;
import dev.coffin299.weave.config.WeaveServerConfig;
import dev.coffin299.weave.integration.WeaveRuntime;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * サーバーの開始、停止、Tickの端点。バニラのTick本体はここでは置換しない。
 */
public final class WeaveServerEvents {
    private WeaveServerEvents() {
    }

    /** 設定を読み、エンジンを起動する。 */
    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        try {
            WeaveRuntime.start(event.getServer(), WeaveServerConfig.capture());
        } catch (RuntimeException failure) {
            WeaveMod.LOGGER.error("Weaveの初期化に失敗しました", failure);
            throw failure;
        }
    }

    /** ワーカーを残さない。 */
    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        WeaveRuntime.stop();
    }

    /** Tick先頭で計測を開始し、有効なWeave処理だけを待つ。 */
    @SubscribeEvent
    public static void onServerTickPre(ServerTickEvent.Pre event) {
        WeaveRuntime runtime = WeaveRuntime.get();
        if (runtime == null) {
            return;
        }
        runtime.profiler().startTick();
        runtime.pipeline().beforeVanillaTick(runtime);
    }

    /** Tick末尾で経過時間を記録する。 */
    @SubscribeEvent
    public static void onServerTickPost(ServerTickEvent.Post event) {
        WeaveRuntime runtime = WeaveRuntime.get();
        if (runtime == null) {
            return;
        }
        runtime.profiler().endTick();
    }
}
