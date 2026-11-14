plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "io.gitlab.coolreader_ng.project_s"
    compileSdk {
        version = release(37)
    }

    // Path to binary `crengine-ng` library:
    //  "${rootDir}/../build-android" - current/unstable crengine-ng (which are built externally)
    //  "${rootDir}/native-libs" - stable crengine-ng (which are built using scripts in ${topsrc}/tools/)
    val crengine_ng_bin_base_path = "${rootDir}/native-libs"
    val thirdparty_libs_base_path = "${rootDir}/native-libs/prefix"

    defaultConfig {
        applicationId = "io.gitlab.coolreader_ng.lxreader"
        minSdk = 23
        targetSdk = 37
        // 1.2.3   -> 01020300
        // 1.2.3.0 -> 01020300
        // 1.2.3.4 -> 01020304
        versionCode = 80700
        versionName = "0.8.7"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            externalNativeBuild {
                cmake {
                    val creCommonPath = file("${crengine_ng_bin_base_path}/image").canonicalPath
                    arguments += "-DCRENGINE_NG_COMMON_PREFIX_PATH=${creCommonPath}"
                    arguments += "-DTHIRDPARTY_LIBS_COMMON_PREFIX_PATH=${thirdparty_libs_base_path}"
                    arguments += "-DCMAKE_BUILD_TYPE=Release"
                    arguments += "-DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON"
                }
            }
        }
        debug {
            isMinifyEnabled = false
            isShrinkResources = false
            isJniDebuggable = true
            isDebuggable = true
            externalNativeBuild {
                cmake {
                    val creCommonPath =
                        file("${crengine_ng_bin_base_path}/image-debug").canonicalPath
                    arguments += "-DCRENGINE_NG_COMMON_PREFIX_PATH=${creCommonPath}"
                    arguments += "-DTHIRDPARTY_LIBS_COMMON_PREFIX_PATH=${thirdparty_libs_base_path}"
                    arguments += "-DCMAKE_BUILD_TYPE=Debug"
                    arguments += "-DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON"
                }
            }
            packaging {
                jniLibs.keepDebugSymbols.add("**/*.so")
            }
        }
        create("release_debinfo") {
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            externalNativeBuild {
                cmake {
                    val creCommonPath =
                        file("${crengine_ng_bin_base_path}/image-relwithdebinfo").canonicalPath
                    arguments += "-DCRENGINE_NG_COMMON_PREFIX_PATH=${creCommonPath}"
                    arguments += "-DTHIRDPARTY_LIBS_COMMON_PREFIX_PATH=${thirdparty_libs_base_path}"
                    arguments += "-DCMAKE_BUILD_TYPE=RelWithDebInfo"
                    arguments += "-DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON"
                }
            }
            packaging {
                jniLibs.keepDebugSymbols.add("**/*.so")
            }
        }
    }

    buildFeatures {
        buildConfig = true
    }

    flavorDimensions += "market"
    productFlavors {
        create("default") {
            dimension = "market"
            applicationIdSuffix = ".full"
            versionNameSuffix = ""
            buildConfigField("boolean", "ENABLE_INT_FM", "true")
        }
        create("gplay") {
            dimension = "market"
            applicationIdSuffix = ".gplay"
            versionNameSuffix = " (gplay)"
            buildConfigField("boolean", "ENABLE_INT_FM", "false")
        }
        create("fdroid") {
            dimension = "market"
            applicationIdSuffix = ".fdroid"
            versionNameSuffix = " (fdroid)"
            buildConfigField("boolean", "ENABLE_INT_FM", "true")
        }
    }

    externalNativeBuild {
        cmake {
            path("src/main/cpp/CMakeLists.txt")
            version = "4.1.2"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    ndkVersion = "29.0.14206865"
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.fragment.ktx)

    // documentfile
    implementation(libs.androidx.documentfile)
    // RecyclerView
    implementation(libs.androidx.recyclerview)
    // ViewPager2
    implementation(libs.androidx.viewpager2)
    // Material design
    implementation(libs.material)
    // Android Preferences
    implementation(libs.androidx.preference.ktx)
    // Flexbox Layout
    implementation(libs.flexbox)
    // SwipeRefreshLayout
    implementation(libs.androidx.swiperefreshlayout)

    implementation(project(":genrescollection"))
    implementation(project(":mygesturedetector"))
    implementation(project(":TextValidators"))
    implementation(project(":MyColorSelectorView"))
    implementation(project(":ViewPager2NestedScroll"))
    implementation(project(":MyFlexRowLayout"))
}
