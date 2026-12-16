plugins {
    `java-library`
}

dependencies {
    implementation(project(":weave-core"))
    implementation("org.openjdk.jmh:jmh-core:1.37")
    annotationProcessor("org.openjdk.jmh:jmh-generator-annprocess:1.37")
}

tasks.register<JavaExec>("jmh") {
    group = "verification"
    description = "コアのキューとトポロジカルソートをJMHで測る"
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("org.openjdk.jmh.Main")
    args(
        "dev.coffin299.weave.bench.*",
        "-wi", "1",
        "-i", "2",
        "-f", "1",
        "-w", "1s",
        "-r", "1s",
        "-bm", "avgt",
        "-tu", "us",
    )
    jvmArgs("-Dfile.encoding=UTF-8")
}
