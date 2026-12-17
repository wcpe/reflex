import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    java
    `maven-publish`
    id("org.jetbrains.kotlin.jvm") version "1.8.22" apply false
    id("org.tabooproject.shrinkingkt") version "1.0.6" apply false
}

subprojects {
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
                // 发布坐标直接使用 gradle.properties 的 version（如 1.2.5-wcpe.1），与 GitHub Release tag 保持一致；
                // 发布动作由 CI 在推送匹配 tag 时触发并校验版本一致性
                version = project.version.toString()
                from(components.findByName("java"))
                println("> Apply \"$groupId:$artifactId:$version\"")
            }
        }
    }
}