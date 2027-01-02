import java.io.File
import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// CameraX 의 ProcessCameraProvider 가 돌려주는 ListenableFuture 인터페이스가 컴파일 클래스패스에 필요하다.
// ('9999.0-empty-to-avoid-conflict-with-guava' 로 바꿔치기되지 않도록 컴파일 설정에서만 1.0 을 강제한다.
//  실행 시에는 guava 가 같은 클래스를 제공하므로 중복되지 않는다.)
configurations.matching { it.name == "compileOnly" || it.name.endsWith("CompileClasspath") }.configureEach {
    resolutionStrategy.force("com.google.guava:listenablefuture:1.0")
}

// 고정 업로드 서명 키 — 키 파일(.jks)과 비밀번호는 저장소에 커밋하지 않고
// 로컬 파일(RELEASE_SIGNING_PROPERTIES)이나 환경 변수로만 주입한다.
val releaseProps = Properties().apply {
    val path = System.getenv("RELEASE_SIGNING_PROPERTIES")
        ?: (project.findProperty("RELEASE_SIGNING_PROPERTIES") as String?)
    if (!path.isNullOrBlank()) {
        val f = File(path)
        if (f.isFile) f.inputStream().use { load(it) }
    }
}
fun signingValue(env: String, key: String): String =
    System.getenv(env)?.takeIf { it.isNotBlank() } ?: releaseProps.getProperty(key).orEmpty()

// 국립중앙도서관 ISBN 서지정보 OpenAPI 인증키 — 비밀 값이므로 저장소에 커밋하지 않는다.
// gitignore 된 local.properties 의 `nl.cert.key=...` 에서만 읽고, 없으면 빈 문자열이다.
val localProperties = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.isFile) f.inputStream().use { load(it) }
}
val nlCertKey = (localProperties.getProperty("nl.cert.key") ?: "").trim()
val nlCertKeyLiteral = nlCertKey.replace("\\", "\\\\").replace("\"", "\\\"")

val uploadKeystoreFile = File(signingValue("RELEASE_KEYSTORE_FILE", "KEYSTORE_FILE"))
val uploadStorePassword = signingValue("RELEASE_KEYSTORE_PASSWORD", "KEYSTORE_PASSWORD")
val uploadKeyAlias = signingValue("RELEASE_KEY_ALIAS", "KEY_ALIAS")
val uploadKeyPassword = signingValue("RELEASE_KEY_PASSWORD", "KEY_PASSWORD")
val hasUploadKey = uploadKeystoreFile.isFile && uploadStorePassword.isNotEmpty() &&
    uploadKeyAlias.isNotEmpty() && uploadKeyPassword.isNotEmpty()

android {
    namespace = "com.jootaanim.readinglog"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.jootaanim.readinglog"
        minSdk = 26
        targetSdk = 36
        versionCode = 6
        versionName = "1.0.5"
        buildConfigField("String", "NL_CERT_KEY", "\"$nlCertKeyLiteral\"")
        // Google AdMob 앱 ID (초간단독서기록 / Simple Reading Log, pub-4656291081553950).
        // AndroidManifest.xml 의 com.google.android.gms.ads.APPLICATION_ID 로 들어간다.
        // 디버그 빌드는 아래 debug 블록에서 Google 공식 테스트 앱 ID로 덮어쓴다.
        manifestPlaceholders["admobAppId"] = "ca-app-pub-4656291081553950~9545147943"
    }

    signingConfigs {
        if (hasUploadKey) {
            create("upload") {
                storeFile = uploadKeystoreFile
                storePassword = uploadStorePassword
                keyAlias = uploadKeyAlias
                keyPassword = uploadKeyPassword
                // v1(JAR) + v2 + v3 서명을 모두 켠다.
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        debug {
            if (hasUploadKey) signingConfig = signingConfigs.getByName("upload")
            // 디버그 빌드에서는 실제 광고를 요청하지 않고 Google 공식 테스트 앱 ID를 쓴다.
            // (테스트 배너 단위 ID는 app/src/debug/res/values/strings.xml)
            manifestPlaceholders["admobAppId"] = "ca-app-pub-3940256099942544~3347511713"
        }
        release {
            isMinifyEnabled = false
            if (hasUploadKey) signingConfig = signingConfigs.getByName("upload")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        viewBinding = false
        buildConfig = true
    }
    lint {
        // 빌드 메모리를 아끼고 서명 빌드를 안정적으로 끝내기 위해 릴리스 린트 바이탈 검사는 CI 밖에서 끈다.
        checkReleaseBuilds = false
        abortOnError = false
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all { test ->
                test.jvmArgs("-Xmx1280m", "-XX:MaxMetaspaceSize=512m")
                test.maxHeapSize = "1280m"
                test.forkEvery = 2
                // 이 작업 환경(오프라인 캐시)에서만 적용되는 설정 — GitHub Actions 등 일반 환경에서는 건너뛴다.
                val tmpDir = File("/workspace/tmp/jt")
                if (tmpDir.isDirectory) test.systemProperty("java.io.tmpdir", tmpDir.absolutePath)
                val offlineDir = listOf(
                    File("/workspace/.m2/repository/org/robolectric/android-all-instrumented/15-robolectric-14663667-2-i7"),
                    File("/workspace/.toolchain/robolectric-deps"),
                ).firstOrNull { dir -> dir.isDirectory && dir.listFiles()?.any { it.name.startsWith("android-all-instrumented") } == true }
                if (offlineDir != null) {
                    test.systemProperty("user.home", "/workspace")
                    test.systemProperty("robolectric.offline", "true")
                    test.systemProperty("robolectric.dependency.dir", offlineDir.absolutePath)
                }
            }
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("androidx.browser:browser:1.8.0")
    // Google AdMob (하단 배너 광고) — Kotlin 2.1.21 호환 검증된 24.9.0. 인앱 결제 라이브러리는 쓰지 않는다.
    implementation("com.google.android.gms:play-services-ads:24.9.0")
    // CameraX — 책 표지 촬영(카메라 인텐트는 별도)과 ISBN 바코드 실시간 스캔 화면
    compileOnly("com.google.guava:listenablefuture:1.0")
    implementation("androidx.camera:camera-core:1.4.2")
    implementation("androidx.camera:camera-camera2:1.4.2")
    implementation("androidx.camera:camera-lifecycle:1.4.2")
    implementation("androidx.camera:camera-view:1.4.2")
    // Google ML Kit 온디바이스 OCR(한국어+라틴 문자)과 바코드 스캔 — 번들 모델(네트워크·Play 서비스 없이 바로 동작)
    implementation("com.google.mlkit:text-recognition:16.0.1")
    implementation("com.google.mlkit:text-recognition-korean:16.0.1")
    implementation("com.google.mlkit:barcode-scanning:17.3.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation("androidx.test:core:1.6.1")
}
