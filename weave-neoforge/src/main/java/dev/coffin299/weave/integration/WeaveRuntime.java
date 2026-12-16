package dev.coffin299.weave.integration;

import dev.coffin299.weave.WeaveMod;
import dev.coffin299.weave.api.error.FatalIntegrityException;
import dev.coffin299.weave.config.WeaveServerConfig;
import dev.coffin299.weave.profiling.ServerProfiler;
import dev.coffin299.weave.sandbox.WeaveEngine;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.MinecraftServer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforgespi.language.IModInfo;

/**
 * 論理サーバーに紐づくエンジンと計測。クライアントのタイトル画面では作らない。
 */
public final class WeaveRuntime {
    private static final Set<String> SKIPPED_MODS = Set.of("minecraft", "neoforge", "weave");
    private static final Map<String, String> NOTED_MODS = Map.of(
            "create", "Createの機械Tickは未調査のためメインスレッド",
            "mekanism", "Mekanismの機械Tickは未調査のためメインスレッド",
            "industrialforegoing", "Industrial Foregoingの機械Tickは未調査のためメインスレッド",
            "enderio", "Ender IOの機械Tickは未調査のためメインスレッド",
            "pipez", "Pipezの輸送Tickは未調査のためメインスレッド",
            "storagedrawers", "Storage Drawersは未調査のためメインスレッド",
            "sophisticatedbackpacks", "Sophisticated Backpacksは未調査のためメインスレッド",
            "sophisticatedcore", "Sophisticated Coreは未調査のためメインスレッド");

    private static volatile WeaveRuntime current;

    private final MinecraftServer server;
    private final WeaveServerConfig.Snapshot config;
    private final WeaveEngine engine;
    private final ServerProfiler profiler;
    private final TickPipeline pipeline = new TickPipeline();

    private WeaveRuntime(MinecraftServer server, WeaveServerConfig.Snapshot config) {
        this.server = server;
        this.config = config;
        this.profiler = new ServerProfiler(config.profilingEnabled(), config.sampleIntervalTicks());
        if (config.enabled()) {
            this.engine = new WeaveEngine(config.toEngine());
            classifyLoadedMods(this.engine);
            warnUnverifiedParallelFlags(config);
            WeaveMod.LOGGER.info(
                    "Weaveを初期化しました。workerCount={} regionEnabled={} graphEnabled={}",
                    this.engine.status().configuredWorkers(),
                    config.regionEnabled(),
                    config.graphEnabled());
        } else {
            this.engine = null;
            WeaveMod.LOGGER.info("Weaveは設定で無効です");
        }
    }

    /** @return 起動中のランタイム。サーバー開始前は null */
    public static WeaveRuntime get() {
        return current;
    }

    /** サーバー開始時にエンジンを作る。 */
    public static void start(MinecraftServer server, WeaveServerConfig.Snapshot config) {
        stop();
        current = new WeaveRuntime(server, config);
    }

    /** サーバー停止時にワーカーを終わらせる。 */
    public static void stop() {
        WeaveRuntime existing = current;
        current = null;
        if (existing != null && existing.engine != null) {
            existing.engine.close();
            WeaveMod.LOGGER.info("Weaveのワーカーを停止しました");
        }
    }

    /** @return 設定 */
    public WeaveServerConfig.Snapshot config() {
        return config;
    }

    /** @return エンジン。無効設定では null */
    public WeaveEngine engine() {
        return engine;
    }

    /** @return 計測 */
    public ServerProfiler profiler() {
        return profiler;
    }

    /** @return Tick経路 */
    public TickPipeline pipeline() {
        return pipeline;
    }

    /** @return レポートの出力先ディレクトリ */
    public Path reportDirectory() {
        return server.getServerDirectory();
    }

    /** 致命的不整合では、厳密検証が有効なときサーバーを止める。 */
    public void onFatal(FatalIntegrityException fatal) {
        if (config.strictValidation()) {
            WeaveMod.LOGGER.error("整合性を保証できないためサーバーを停止します", fatal);
            server.halt(false);
            return;
        }
        WeaveMod.LOGGER.error("整合性を保証できない処理を停止しました", fatal);
    }

    private static void classifyLoadedMods(WeaveEngine engine) {
        for (IModInfo info : ModList.get().getMods()) {
            String modId = info.getModId();
            if (SKIPPED_MODS.contains(modId)) {
                continue;
            }
            String reason = NOTED_MODS.getOrDefault(modId, "未知のMODのためメインスレッドで処理します");
            engine.classifyMod(modId, reason);
        }
    }

    private static void warnUnverifiedParallelFlags(WeaveServerConfig.Snapshot config) {
        if (config.parallelEntities()) {
            WeaveMod.LOGGER.warn("parallel_entities は未検証のため適用しません");
        }
        if (config.parallelBlockEntities()) {
            WeaveMod.LOGGER.warn("parallel_block_entities は未検証のため適用しません");
        }
        if (config.parallelRandomTicks()) {
            WeaveMod.LOGGER.warn("parallel_random_ticks は未検証のため適用しません");
        }
        if (config.parallelScheduledTicks()) {
            WeaveMod.LOGGER.warn("parallel_scheduled_ticks は未検証のため適用しません");
        }
    }
}
