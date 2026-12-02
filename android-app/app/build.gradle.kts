plugins {
        alias(libs.plugins.android.application)
        alias(libs.plugins.kotlin.compose)
        alias(libs.plugins.google.services)
}

android {
        namespace = "com.example.campusfaceattendance"

        compileSdk {
                version = release(37)
        }

        defaultConfig {
                applicationId = "com.example.campusfaceattendance"
                minSdk = 24
                targetSdk = 37
                versionCode = 1
                versionName = "1.0"

                testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }

        buildTypes {
                debug {
                        buildConfigField("String", "BASE_URL", "\"http://10.0.2.2:8000\"")
                }

                release {
                        buildConfigField("String", "BASE_URL", "\"https://api.example.com\"")

                        optimization {
                                enable = true
                                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
                        }
                }
        }

        compileOptions {
                sourceCompatibility = JavaVersion.VERSION_11
                targetCompatibility = JavaVersion.VERSION_11
        }

        buildFeatures {
                compose = true
                buildConfig = true
        }
}

dependencies {
        implementation(platform(libs.androidx.compose.bom))

        implementation(libs.androidx.activity.compose)
        implementation(libs.androidx.compose.material3)
        implementation("androidx.compose.foundation:foundation")
        implementation(libs.androidx.compose.ui)
        implementation(libs.androidx.compose.ui.graphics)
        implementation(libs.androidx.compose.ui.tooling.preview)
        implementation("androidx.compose.material:material-icons-extended")

        implementation(libs.androidx.core.ktx)
        implementation(libs.androidx.lifecycle.runtime.ktx)
        implementation(libs.androidx.lifecycle.viewmodel.compose)
        implementation(libs.androidx.camera.core)
        implementation(libs.androidx.camera.camera2)
        implementation(libs.androidx.camera.lifecycle)
        implementation(libs.androidx.camera.view)

        implementation(platform(libs.firebase.bom))
        implementation(libs.firebase.auth)
        implementation(libs.firebase.firestore)

        testImplementation(libs.junit)

        androidTestImplementation(platform(libs.androidx.compose.bom))
        androidTestImplementation(libs.androidx.compose.ui.test.junit4)
        androidTestImplementation(libs.androidx.espresso.core)
        androidTestImplementation(libs.androidx.junit)

        debugImplementation(libs.androidx.compose.ui.test.manifest)
        debugImplementation(libs.androidx.compose.ui.tooling)
}
