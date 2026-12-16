package dev.coffin299.weave.sandbox.report;

import dev.coffin299.weave.sandbox.EngineStatus;

/**
 * サーバー状態の表示文。Minecraftのコンポーネント型には依存しない。
 */
public final class StatusFormatter {
    private StatusFormatter() {
    }

    /**
     * @param weaveVersion Weaveの版
     * @param minecraftVersion Minecraftの版
     * @param loaderName ローダー名
     * @param loaderVersion ローダーの版
     * @param status エンジンの計測
     * @param averageMspt 平均MSPT。未計測なら 0
     * @return 複数行の状態
     */
    public static String format(
            String weaveVersion,
            String minecraftVersion,
            String loaderName,
            String loaderVersion,
            EngineStatus status,
            double averageMspt) {
        return "Weave " + weaveVersion + "\n"
                + "Minecraft " + minecraftVersion + "\n"
                + "ローダー " + loaderName + " " + loaderVersion + "\n"
                + "ワーカー数 " + status.configuredWorkers() + "\n"
                + "稼働中のワーカー数 " + status.aliveWorkers() + "\n"
                + "アクティブなリージョン数 " + status.activeRegions() + "\n"
                + "キュー内のタスク数 " + status.queuedTasks() + "\n"
                + "平均MSPT " + formatMillis(averageMspt) + "\n"
                + "ワーカー平均実行時間 " + formatMillis(status.averageExecutionMillis()) + " ms\n"
                + "メインスレッドへのフォールバック数 " + status.fallbackCount() + "\n"
                + "安全性違反数 " + status.violationCount();
    }

    private static String formatMillis(double millis) {
        return String.format(java.util.Locale.ROOT, "%.3f", millis);
    }
}
