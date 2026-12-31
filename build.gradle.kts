// 根构建脚本：仅声明插件版本，具体配置在 app 模块内完成
plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    // Kotlin 2.0 起 Compose 编译器随 Kotlin 版本发布，需单独声明该插件
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
}
