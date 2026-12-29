plugins {
    alias(libs.plugins.android.application) apply false
    // Never applied: AGP has Kotlin built in. This line only chooses the Kotlin version.
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room) apply false
}

val ktlint = configurations.create("ktlint") {
    attributes {
        attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling::class, Bundling.SHADOWED))
    }
}

dependencies {
    ktlint(libs.ktlint)
}

tasks.register<JavaExec>("ktlint") {
    description = "Checks the style of all Kotlin files. Add -Pfix to repair them."
    group = "verification"
    classpath = ktlint
    mainClass = "com.pinterest.ktlint.Main"
    jvmArgs("--add-opens=java.base/java.lang=ALL-UNNAMED")
    args("app/src/**/*.kt", "**/*.kts", "!**/build/**")
    if (providers.gradleProperty("fix").isPresent) args("-F")
}
