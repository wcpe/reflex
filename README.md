# Reflex
[![GitHub Release](https://img.shields.io/github/v/release/wcpe/reflex.svg)](https://github.com/wcpe/reflex/releases/latest)

以下以 `1.2.6` 为例，三个模块使用相同版本。

```kotlin
repositories {
    maven { url = uri("https://maven.wcpe.top/repository/maven-tabooproject-release/") }
    mavenCentral()
}

dependencies {
    // 本体
    implementation("org.tabooproject.reflex:analyser:1.2.6")
    implementation("org.tabooproject.reflex:fast-instance-getter:1.2.6")
    implementation("org.tabooproject.reflex:reflex:1.2.6") // 需要 analyser 模块
    // 本体依赖
    implementation("org.ow2.asm:asm:9.6")
    implementation("org.ow2.asm:asm-util:9.6")
    implementation("org.ow2.asm:asm-commons:9.6")
    implementation(kotlin("stdlib"))
}
```

## analyser & reflex
Reflex 为基于 Kotlin 语言开发的反射工具，其与 Java 原生反射 API 及 `kotlin-reflect` 间最大区别在于其可**无视软兼容**反射目标类中的字段或方法。 

如下方代码所示，此类现象在 Bukkit 插件开发中较为常见：

```java
public class AnyPlugin extends JavaPlugin {
    
    private PlayerPointsAPI api; // PlayerPoints
    private AnyField target;
}
```

习惯于将其他插件内的接口缓存于主类的 Bukkit 开发者不在少数，因即便此时 `PlayerPoints` 并未安装，类的运行和插件的启动也不会受到影响。但此做法造成的结果是开发者无法通过反射获取该类中的任何字段：

```java
Field field = Main.class.getDeclaredField("target"); // NoClassDefFoundError: PlayerPointsAPI
```

同类问题也存在于 Bukkit 监听器的注册之上。若插件运行于 1.12 版本以下的环境时，下述 `PlayerJoinEvent` 监听器将无法正常注册。

```java
public class AnyListener extends Listener {
    
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        // 全版本
    }
    
    @EventHandler
    public void onSwap(PlayerSwapItemEvent event) {
        // 1.12 新增
    }
}
```

因此， Reflex 脱身于 [TabooLib](https://github.com/taboolib/taboolib) 并发展为独立类库。通过此类库，下述操作将成为可能：

+ 在 [AnalyserTestAsm.kt](https://github.com/TabooLib/Reflex/blob/master/analyser/src/test/kotlin/org/tabooproject/reflex/AnalyserTestAsm.kt) 中获取 `analyser` 的用法。
+ 在 [ReflexTest.kt](https://github.com/TabooLib/Reflex/blob/master/reflex/src/test/kotlin/org/tabooproject/reflex/ReflexTest.kt) 中获取 `reflex` 的用法。

## fast-instance-getter
基于 Java 且不依赖反射的高性能 Kotlin 单例/伴生类实例获取工具，此工具同样解决了上述问题。

```kotlin
val getter = FastInstGetter(ObjectTarget::class.java.name) // 初始化损耗较高，复用时需手动缓存该实例
getter.instance // 获取单例实例
getter.companion // 获取伴生类实例
```

## 变更日志

### 1.2.6（2026-12-22）

**新增**

+ `ReflexClassMap.deserializeFromFile(file, classFinder)` 支持按需从缓存文件读取类结构，无需将整份文件常驻内存。
+ `ReflexClassMap.clearCaches()` 可清空延迟加载的类结构缓存，`Reflex.clearCaches()` 也会一并清理。

**变更**

+ 复用字段访问句柄，减少反射调用、元数据初始化和注解解析时的对象分配。
+ 将 Kotlin 的 JVM 编译目标固定为 1.8，与 Java 8 保持一致。

**修复**

+ 在压缩 JAR 后生成 Gradle 模块元数据，使文件大小和校验值与发布制品一致。

## 版本与发布

从 `1.2.6` 起，`wcpe/reflex` 独立遵循语义化版本（SemVer），不再沿用上游版本号加 `-wcpe.N` 修订后缀的方式。发布版本由 Git 标签推导，无需手工修改 `gradle.properties`。

+ 发布：推送 `v` 前缀的标签（如 `v1.2.6`）后，CI 先运行测试，通过后以去掉 `v` 的版本号发布到 Maven 仓库，成功后再创建 GitHub Release。
+ 普通提交：只运行构建与测试，不发布；此时的版本号为开发版本（`git describe` 形式，如 `1.2.6-3-gabc1234`）。
