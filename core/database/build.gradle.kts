plugins {
    alias(libs.plugins.znaky.android.library)
    alias(libs.plugins.znaky.android.room)
    alias(libs.plugins.znaky.hilt)
}

android {
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    implementation(projects.core.model)

    // The migration and the queries run on a real SQLite through Robolectric.
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.robolectric)
}
