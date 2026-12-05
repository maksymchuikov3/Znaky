plugins {
    alias(libs.plugins.znaky.android.feature)
}

dependencies {
    // Asks for the notification permission when a reminder is switched on in the profile.
    implementation(libs.androidx.activity.compose)
}
