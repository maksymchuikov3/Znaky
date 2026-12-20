plugins {
    alias(libs.plugins.znaky.android.feature)
}

android {
    // Robolectric screenshots of the situation screen parts (SituationShotsTest).
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    // BackHandler: the back gesture closes the guided tour of «Ситуації в 3D».
    implementation(libs.androidx.activity.compose)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.compose.ui.test.manifest)
}
