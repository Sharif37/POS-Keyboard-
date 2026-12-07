plugins {
    alias(libs.plugins.dokka)
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    explicitApi()
    jvmToolchain(17)
}

dependencies {
    testImplementation(libs.junit)
}

dokka {
    dokkaSourceSets.configureEach {
        reportUndocumented.set(true)
        suppressGeneratedFiles.set(true)
        perPackageOption {
            matchingRegex.set(".*\\.internal.*")
            suppress.set(true)
        }
    }
}
