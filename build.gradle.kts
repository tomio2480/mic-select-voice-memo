// AGP 9 は Kotlin を組み込みで扱う．使う Kotlin Gradle プラグインの版はここで指定する．
// 指定しない場合，AGP 9.5 までは AGP が依存する 2.2.10 が使われる．
buildscript {
    dependencies {
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.21")
    }
}

plugins {
    id("com.android.application") version "9.5.3" apply false
}
