plugins {
    alias(libs.plugins.znaky.android.feature)
}

dependencies {
    // BackHandler: confirm before leaving a running exam.
    implementation(libs.androidx.activity.compose)
}
