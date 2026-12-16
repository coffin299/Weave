package dev.coffin299.weave;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.coffin299.weave.api.compatibility.CompatibilityLevel;
import dev.coffin299.weave.api.compatibility.UnknownModPolicy;
import dev.coffin299.weave.api.error.OwnershipViolationException;
import dev.coffin299.weave.api.region.AccessDecision;
import dev.coffin299.weave.api.region.RegionId;
import dev.coffin299.weave.region.RegionLayout;
import dev.coffin299.weave.sandbox.EngineConfig;
import dev.coffin299.weave.sandbox.EngineStatus;
import dev.coffin299.weave.sandbox.WeaveEngine;
import dev.coffin299.weave.sandbox.compatibility.CompatibilityRegistry;
import dev.coffin299.weave.sandbox.fallback.FallbackRecorder;
import dev.coffin299.weave.sandbox.guard.AccessGuard;
import dev.coffin299.weave.sandbox.guard.ThreadGuard;
import dev.coffin299.weave.sandbox.report.StatusFormatter;
import dev.coffin299.weave.threading.WorkerPool;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** 互換性、境界アクセス、モジュール境界を検証する。 */
class SandboxSafetyTest {
    @Test
    @DisplayName("未知のMODはLEGACYになる")
    void 未知のMODはLEGACYになる() {
        CompatibilityRegistry registry = new CompatibilityRegistry(UnknownModPolicy.LEGACY, true);
        assertEquals(CompatibilityLevel.LEGACY, registry.resolve("create"));
        assertEquals(CompatibilityLevel.LEGACY, registry.resolve("mekanism"));
        assertEquals(CompatibilityLevel.LEGACY, registry.inspect("create").orElseThrow().level());
    }

    @Test
    @DisplayName("ワーカースレッドのワールド書き込みを拒否する")
    void ワーカースレッドのワールド書き込みを拒否する() {
        FallbackRecorder recorder = new FallbackRecorder();
        ThreadGuard guard = new ThreadGuard(recorder);
        assertThrows(OwnershipViolationException.class, () -> guard.checkWorldWrite(true));
        guard.checkWorldWrite(false);
        assertEquals(1, recorder.violationCount());
        assertEquals(1, recorder.fallbackCount());
    }

    @Test
    @DisplayName("クロスリージョンアクセスを検出する")
    void クロスリージョンアクセスを検出する() {
        RegionLayout layout = new RegionLayout(8, 2);
        FallbackRecorder recorder = new FallbackRecorder();
        AccessGuard guard = new AccessGuard(layout, recorder);
        RegionId owner = layout.regionOf("minecraft:overworld", 0, 0);
        assertEquals(AccessDecision.VIOLATION, guard.evaluate(owner, 8, 0));
        assertEquals(AccessDecision.FALLBACK, guard.evaluate(owner, 0, 0));
        assertEquals(AccessDecision.ALLOW, guard.evaluate(owner, 3, 3));
        assertTrue(recorder.violationCount() >= 1);
        assertTrue(recorder.fallbackCount() >= 2);
    }

    @Test
    @DisplayName("状態表示に必要な項目が含まれる")
    void 状態表示に必要な項目が含まれる() {
        EngineStatus status = new EngineStatus(6, 6, 0, 0, 1.5d, 2L, 3L);
        String text = StatusFormatter.format("0.1.0", "1.21.1", "NeoForge", "21.1.268", status, 12.0d);
        assertTrue(text.contains("Weave 0.1.0"));
        assertTrue(text.contains("Minecraft 1.21.1"));
        assertTrue(text.contains("ローダー NeoForge 21.1.268"));
        assertTrue(text.contains("ワーカー数 6"));
        assertTrue(text.contains("稼働中のワーカー数 6"));
        assertTrue(text.contains("アクティブなリージョン数 0"));
        assertTrue(text.contains("キュー内のタスク数 0"));
        assertTrue(text.contains("平均MSPT 12.000"));
        assertTrue(text.contains("ワーカー平均実行時間 1.500 ms"));
        assertTrue(text.contains("メインスレッドへのフォールバック数 2"));
        assertTrue(text.contains("安全性違反数 3"));
    }

    @Test
    @DisplayName("エンジン停止後にワーカーが残らない")
    void エンジン停止後にワーカーが残らない() {
        WeaveEngine engine = new WeaveEngine(EngineConfig.defaults());
        try {
            assertTrue(engine.isRunning());
            assertEquals(6, engine.status().configuredWorkers());
            assertFalse(engine.config().regionEnabled());
            assertFalse(engine.config().graphEnabled());
        } finally {
            engine.close();
            engine.close();
        }
        for (WorkerPool.WorkerSnapshot snapshot : engine.threads()) {
            assertFalse(snapshot.alive());
        }
    }

    @Test
    @DisplayName("コアとサンドボックスはMinecraftクラスに依存しない")
    void コアとサンドボックスはMinecraftクラスに依存しない() throws Exception {
        assertClean(dev.coffin299.weave.api.region.RegionId.class);
        assertClean(WorkerPool.class);
        assertClean(WeaveEngine.class);
    }

    private static void assertClean(Class<?> type) throws Exception {
        Path root = Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI());
        if (Files.isDirectory(root)) {
            try (Stream<Path> walk = Files.walk(root)) {
                for (Path classFile : walk.filter(path -> path.toString().endsWith(".class")).toList()) {
                    assertBytesClean(classFile.toString(), Files.readAllBytes(classFile));
                }
            }
            return;
        }
        try (JarFile jar = new JarFile(root.toFile())) {
            var entries = jar.entries();
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                if (!entry.getName().endsWith(".class")) {
                    continue;
                }
                try (var input = jar.getInputStream(entry)) {
                    assertBytesClean(entry.getName(), input.readAllBytes());
                }
            }
        }
    }

    private static void assertBytesClean(String name, byte[] classBytes) {
        String bytes = new String(classBytes, StandardCharsets.ISO_8859_1);
        assertFalse(bytes.contains("net/minecraft/"), name);
        assertFalse(bytes.contains("net/neoforged/"), name);
        assertFalse(bytes.contains("net/minecraftforge/"), name);
        assertFalse(bytes.contains("java/util/concurrent/ForkJoinPool"), name);
    }
}
