import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.nova.assistente"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.nova.assistente"
        minSdk = 26
        targetSdk = 34
        versionCode = 36
        versionName = "5.4"
    }

    signingConfigs {
        create("shared") {
            storeFile = rootProject.file("nova-debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("shared")
        }
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    // IA que roda dentro do celular (Gemini Nano, via ML Kit GenAI). Só funciona em celulares compatíveis.
    implementation("com.google.mlkit:genai-prompt:1.0.0-beta5")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    // Reconhece objetos em imagens, dentro do celular (usado em "o que é isso na tela")
    // IA de conversa que roda no celular com um modelo .task escolhido pelo usuário (sem internet e sem chave)
    implementation("com.google.mediapipe:tasks-genai:0.10.27")
    implementation("com.google.mlkit:image-labeling:17.0.9")
    implementation("com.google.mlkit:text-recognition:16.0.1")
}
