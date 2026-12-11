plugins {
    `kotlin-dsl`
}

dependencies {
    testImplementation(libs.junit)
}

// The fixture tests run every guard against the real policy file.
tasks.test {
    systemProperty("distributionPolicy", rootDir.resolve("../distribution-policy").absolutePath)
}
