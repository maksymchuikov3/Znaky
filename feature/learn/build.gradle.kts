plugins {
    alias(libs.plugins.znaky.android.feature)
}

android {
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    // Reader swipe test: Compose UI on the JVM through Robolectric.
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.compose.ui.test.manifest)
    implementation(libs.androidx.core.ktx)
}
