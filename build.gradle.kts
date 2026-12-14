plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.detekt)
}

detekt {
    buildUponDefaultConfig.set(true)
    allRules.set(false)
    config.setFrom(files("$rootDir/config/detekt/detekt.yml"))
    source.setFrom(files("$rootDir/app/src/main/java", "$rootDir/app/src/test/java"))
}
