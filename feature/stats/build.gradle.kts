plugins {
    alias(libs.plugins.znaky.android.feature)
}

android {
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    // Asks for the notification permission when a reminder is switched on in the profile.
    implementation(libs.androidx.activity.compose)
    // Screenshots and accessibility checks: Compose UI on the JVM through Robolectric.
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.compose.ui.test.manifest)
}
