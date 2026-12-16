import org.gradle.api.tasks.bundling.Jar
import org.gradle.language.jvm.tasks.ProcessResources

plugins {
    id("net.neoforged.moddev")
}

base {
    archivesName.set(providers.gradleProperty("mod_id").get())
}

val generateModMetadata = tasks.register<ProcessResources>("generateModMetadata") {
    val replaceProperties = mapOf(
        "minecraft_version" to providers.gradleProperty("minecraft_version").get(),
        "minecraft_version_range" to providers.gradleProperty("minecraft_version_range").get(),
        "neo_version" to providers.gradleProperty("neo_version").get(),
        "loader_version_range" to providers.gradleProperty("loader_version_range").get(),
        "mod_id" to providers.gradleProperty("mod_id").get(),
        "mod_name" to providers.gradleProperty("mod_name").get(),
        "mod_license" to providers.gradleProperty("mod_license").get(),
        "mod_version" to providers.gradleProperty("mod_version").get(),
        "neo_version_range" to providers.gradleProperty("neo_version_range").get(),
    )
    inputs.properties(replaceProperties)
    expand(replaceProperties)
    from("src/main/templates")
    into(layout.buildDirectory.dir("generated/sources/modMetadata"))
}

sourceSets.main.get().resources.srcDir(generateModMetadata)

neoForge {
    version = providers.gradleProperty("neo_version").get()

    parchment {
        minecraftVersion = providers.gradleProperty("parchment_minecraft_version").get()
        mappingsVersion = providers.gradleProperty("parchment_mappings_version").get()
    }

    runs {
        register("client") {
            client()
            systemProperty("neoforge.enabledGameTestNamespaces", providers.gradleProperty("mod_id").get())
        }
        register("server") {
            server()
            programArgument("--nogui")
            systemProperty("neoforge.enabledGameTestNamespaces", providers.gradleProperty("mod_id").get())
        }
        register("gameTestServer") {
            type = "gameTestServer"
            systemProperty("neoforge.enabledGameTestNamespaces", providers.gradleProperty("mod_id").get())
        }
    }

    mods {
        register(providers.gradleProperty("mod_id").get()) {
            sourceSet(sourceSets.main.get())
            // 開発起動は配布JARではなく各モジュールのクラス出力を読む。
            // ライブラリを同じMODのソースセットにしないと、実行時にクラスが見つからない。
            listOf(":weave-api", ":weave-core", ":weave-sandbox").forEach { modulePath ->
                sourceSet(project(modulePath).extensions.getByType<SourceSetContainer>().named("main").get())
            }
        }
    }
}

dependencies {
    implementation(project(":weave-sandbox"))
}

tasks.named<Jar>("jar") {
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from(project(":weave-api").extensions.getByType<SourceSetContainer>().named("main").get().output)
    from(project(":weave-core").extensions.getByType<SourceSetContainer>().named("main").get().output)
    from(project(":weave-sandbox").extensions.getByType<SourceSetContainer>().named("main").get().output)
}

neoForge.ideSyncTask(generateModMetadata)
