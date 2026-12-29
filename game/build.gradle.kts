plugins { id("org.jetbrains.kotlin.jvm") }

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
java { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }

dependencies {
  api("com.badlogicgames.gdx:gdx:1.14.2")
  api("com.badlogicgames.gdx:gdx-freetype:1.14.2")
  testImplementation("junit:junit:4.13.2")
}

// ./gradlew :game:balance : players made of rules live with the game for four weeks, and how far they come is printed (see core/Bots.kt).
tasks.register<JavaExec>("balance") {
  classpath = sourceSets["main"].runtimeClasspath
  mainClass.set("com.jeiel85.toegeun.core.BotsKt")
}
