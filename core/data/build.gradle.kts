plugins {
    alias(libs.plugins.znaky.android.library)
    alias(libs.plugins.znaky.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    api(projects.core.domain)
    implementation(projects.core.model)
    implementation(projects.core.database)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    // Switching between courses is tested on a real database through Robolectric.
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.room.runtime)
}
