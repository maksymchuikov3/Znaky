plugins {
    alias(libs.plugins.znaky.android.feature)
}

dependencies {
    // BackHandler: the back gesture closes the guided tour of «Ситуації в 3D».
    implementation(libs.androidx.activity.compose)
}
