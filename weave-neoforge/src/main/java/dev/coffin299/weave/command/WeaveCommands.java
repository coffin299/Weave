package dev.coffin299.weave.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import dev.coffin299.weave.integration.WeaveRuntime;
import dev.coffin299.weave.profiling.ServerProfiler;
import dev.coffin299.weave.region.RegionManager;
import dev.coffin299.weave.sandbox.WeaveEngine;
import dev.coffin299.weave.sandbox.compatibility.ModCompatibility;
import dev.coffin299.weave.sandbox.report.StatusFormatter;
import dev.coffin299.weave.threading.WorkerPool;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import net.minecraft.SharedConstants;
import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * 権限レベル2の診断コマンド。ワールドの内容は変更しない。
 */
public final class WeaveCommands {
    private WeaveCommands() {
    }

    /** コマンドをサーバーのディスパッチャへ登録する。 */
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("weave")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("status").executes(context -> reply(context.getSource(), statusText())))
                .then(Commands.literal("report").executes(context -> reply(context.getSource(), writeReport())))
                .then(Commands.literal("profile")
                        .executes(context -> reply(context.getSource(), profileStart()))
                        .then(Commands.literal("stop").executes(context -> reply(context.getSource(), profileStop()))))
                .then(Commands.literal("threads").executes(context -> reply(context.getSource(), threadsText())))
                .then(Commands.literal("regions").executes(context -> reply(context.getSource(), regionsText())))
                .then(Commands.literal("compatibility")
                        .executes(context -> reply(context.getSource(), compatibilitySummary()))
                        .then(Commands.literal("list").executes(context -> reply(context.getSource(), compatibilityList())))
                        .then(Commands.literal("inspect")
                                .then(Commands.argument("modid", StringArgumentType.word())
                                        .executes(context -> reply(
                                                context.getSource(),
                                                inspect(StringArgumentType.getString(context, "modid")))))))
                .then(Commands.literal("graph").executes(context -> reply(context.getSource(), graphText())))
                .then(Commands.literal("debug").executes(context -> reply(context.getSource(), toggleDebug()))));
    }

    private static int reply(CommandSourceStack source, String text) {
        source.sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static String statusText() {
        WeaveRuntime runtime = WeaveRuntime.get();
        if (runtime == null || runtime.engine() == null) {
            return "Weaveは起動していません";
        }
        return StatusFormatter.format(
                modVersion("weave"),
                SharedConstants.getCurrentVersion().getName(),
                "NeoForge",
                modVersion("neoforge"),
                runtime.engine().status(),
                runtime.profiler().averageMspt());
    }

    private static String writeReport() {
        WeaveRuntime runtime = WeaveRuntime.get();
        if (runtime == null) {
            return "サーバーが起動していないためレポートを書けません";
        }
        String body = statusText() + "\n\n" + compatibilityList() + "\n\n" + graphText() + "\n";
        try {
            Path file = runtime.reportDirectory().resolve("weave-report.txt");
            Files.writeString(file, body, StandardCharsets.UTF_8);
            return "診断レポートを書きました: " + file;
        } catch (IOException failure) {
            throw new IllegalStateException("診断レポートを書けませんでした", failure);
        }
    }

    private static String profileStart() {
        ServerProfiler profiler = profiler();
        if (profiler == null) {
            return "プロファイルはサーバー起動後に使えます";
        }
        return profiler.startSession();
    }

    private static String profileStop() {
        ServerProfiler profiler = profiler();
        if (profiler == null) {
            return "プロファイルはサーバー起動後に使えます";
        }
        return profiler.stopSession();
    }

    private static String threadsText() {
        WeaveEngine engine = engine();
        if (engine == null) {
            return "ワーカーは起動していません";
        }
        StringBuilder builder = new StringBuilder();
        for (WorkerPool.WorkerSnapshot snapshot : engine.threads()) {
            builder.append(snapshot.name())
                    .append(' ')
                    .append(snapshot.activity())
                    .append(' ')
                    .append(snapshot.alive() ? "稼働" : "停止")
                    .append('\n');
        }
        return builder.toString().strip();
    }

    private static String regionsText() {
        WeaveEngine engine = engine();
        if (engine == null) {
            return "リージョン管理は起動していません";
        }
        if (engine.regions().isEmpty()) {
            return "アクティブなリージョンはありません";
        }
        StringBuilder builder = new StringBuilder();
        for (RegionManager.RegionView view : engine.regions()) {
            builder.append(view.id().dimension())
                    .append(' ')
                    .append(view.id().x())
                    .append(',')
                    .append(view.id().z())
                    .append(' ')
                    .append(view.state())
                    .append('\n');
        }
        return builder.toString().strip();
    }

    private static String compatibilitySummary() {
        WeaveEngine engine = engine();
        if (engine == null) {
            return "互換性台帳は起動していません";
        }
        return "登録数 " + engine.compatibility().list().size()
                + " 未知MOD方針 " + engine.config().unknownModPolicy();
    }

    private static String compatibilityList() {
        WeaveEngine engine = engine();
        if (engine == null) {
            return "互換性台帳は起動していません";
        }
        if (engine.compatibility().list().isEmpty()) {
            return "互換性の記録はありません";
        }
        StringBuilder builder = new StringBuilder();
        for (ModCompatibility entry : engine.compatibility().list()) {
            builder.append(entry.modId())
                    .append(' ')
                    .append(entry.level())
                    .append(' ')
                    .append(entry.reason())
                    .append('\n');
        }
        return builder.toString().strip();
    }

    private static String inspect(String modId) {
        WeaveEngine engine = engine();
        if (engine == null) {
            return "互換性台帳は起動していません";
        }
        Optional<ModCompatibility> found = engine.compatibility().inspect(modId);
        if (found.isEmpty()) {
            return modId + " は未登録です。未知のMODは " + engine.config().unknownModPolicy() + " として扱います";
        }
        ModCompatibility entry = found.get();
        return entry.modId() + " " + entry.level() + " " + entry.reason();
    }

    private static String graphText() {
        WeaveEngine engine = engine();
        if (engine == null) {
            return "グラフは起動していません";
        }
        return "ノード数 " + engine.graph().size()
                + " 有効 " + engine.config().graphEnabled()
                + " 直近の循環 " + engine.lastGraphReport().cyclic()
                + " コミット " + engine.lastGraphReport().committed().size()
                + " 隔離 " + engine.lastGraphReport().isolated().size();
    }

    private static String toggleDebug() {
        WeaveEngine engine = engine();
        if (engine == null) {
            return "デバッグ切替はエンジン起動後に使えます";
        }
        boolean enabled = !engine.debug();
        engine.setDebug(enabled);
        return enabled ? "デバッグを有効にしました" : "デバッグを無効にしました";
    }

    private static WeaveEngine engine() {
        WeaveRuntime runtime = WeaveRuntime.get();
        if (runtime == null) {
            return null;
        }
        return runtime.engine();
    }

    private static ServerProfiler profiler() {
        WeaveRuntime runtime = WeaveRuntime.get();
        if (runtime == null) {
            return null;
        }
        return runtime.profiler();
    }

    private static String modVersion(String modId) {
        return ModList.get().getModContainerById(modId)
                .map(container -> container.getModInfo().getVersion().toString())
                .orElse("unknown");
    }
}
