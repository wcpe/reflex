import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    java
    `maven-publish`
    id("org.jetbrains.kotlin.jvm") version "1.8.22" apply false
    id("org.tabooproject.shrinkingkt") version "1.0.6" apply false
}

// ---------------------------------------------------------------------------
// 版本号推导：以 git tag 为唯一来源（不再手工维护 gradle.properties 中的 version）
//   1. 外部显式注入 -Pversion=xxx（CI 发布时把 tag 推导出的版本号传进来）优先级最高
//   2. 当前提交正好位于 v* tag 上 → tag 去掉前缀 v，如 v1.2.6 → 1.2.6
//   3. 否则由最近的 v* tag 生成开发版本，如 v1.2.6 之后 3 个提交 → 1.2.6-3-gabc1234
//   4. 取不到 git 信息（源码压缩包等）→ 0.0.0-dev
// ---------------------------------------------------------------------------

// 执行 git 命令并返回标准输出；命令失败或无输出时返回 null
fun runGit(dir: java.io.File, vararg args: String): String? = try {
    val process = ProcessBuilder(listOf("git") + args)
        .directory(dir)
        .redirectErrorStream(true)
        .start()
    val output = process.inputStream.bufferedReader().use { it.readText() }.trim()
    if (process.waitFor() == 0) output.takeIf { it.isNotEmpty() } else null
} catch (e: Exception) {
    null
}

val resolvedVersion: String =
    // Gradle 未指定版本时 findProperty("version") 会返回 "unspecified"，需视为未指定
    (findProperty("version") as? String)?.trim()?.takeIf { it.isNotEmpty() && it != "unspecified" }
        ?: runGit(rootDir, "describe", "--tags", "--exact-match", "--match", "v*")?.removePrefix("v")
        ?: runGit(rootDir, "describe", "--tags", "--long", "--abbrev=7", "--match", "v*")?.removePrefix("v")
        ?: "0.0.0-dev"

version = resolvedVersion
println("> Reflex 版本号：$resolvedVersion")

subprojects {
    // 脚本里设置的 version 不会被 subprojects 继承（只有 gradle.properties 里的才会），需要显式同步
    version = resolvedVersion

    apply(plugin = "java-library")
    apply(plugin = "maven-publish")
    apply(plugin = "org.jetbrains.kotlin.jvm")
    apply(plugin = "org.tabooproject.shrinkingkt")

    repositories {
        mavenLocal()
        mavenCentral()
    }

    dependencies {
        "implementation"(kotlin("stdlib"))
        "testRuntimeOnly"("org.junit.jupiter:junit-jupiter-engine:5.8.1")
        "testImplementation"("org.junit.jupiter:junit-jupiter-api:5.8.1")
    }

    java {
        withSourcesJar()
    }

    configure<JavaPluginExtension> {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }

    tasks.withType<Test> {
        useJUnitPlatform()
    }

    tasks.withType<JavaCompile> {
        options.encoding = "UTF-8"
        options.compilerArgs.addAll(listOf("-XDenableSunApiLintControl"))
    }

    tasks.withType<KotlinCompile> {
        kotlinOptions.freeCompilerArgs += listOf("-module-name", "${project.group}.${project.name}")
        // 与 Java 侧 targetCompatibility 保持一致（1.8）；否则在 Gradle 8.x 下默认 jvmTarget 会跟随 JDK（17），
        // 消费方（target 1.8）将无法内联本库的 inline 字节码
        kotlinOptions.jvmTarget = "1.8"
    }

    // 压缩任务会改写主包，发布元数据必须记录最终文件的大小和摘要。
    tasks.withType<org.gradle.api.publish.tasks.GenerateModuleMetadata>().configureEach {
        dependsOn("shrinkingJar")
    }

    publishing {
        repositories {
            maven("https://maven.wcpe.top/repository/maven-tabooproject-release/") {
                credentials {
                    username = project.findProperty("tabooprojectUsername").toString()
                    password = project.findProperty("tabooprojectPassword").toString()
                }
                authentication {
                    create<BasicAuthentication>("basic")
                }
            }
            mavenLocal()
        }
        publications {
            create<MavenPublication>("maven") {
                // 发布坐标使用顶部推导出的版本（tag 去掉前缀 v，如 v1.2.6 → 1.2.6），与 GitHub Release tag 一致；
                // 发布动作由 CI 在推送 v* tag 时触发（见 .github/workflows/release.yml）
                version = project.version.toString()
                from(components.findByName("java"))
                println("> Apply \"$groupId:$artifactId:$version\"")
            }
        }
    }
}