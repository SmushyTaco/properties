import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    `java-gradle-plugin`
    `kotlin-dsl`
    `maven-publish`
    embeddedKotlin("jvm")
    alias(libs.plugins.dokka)
    alias(libs.plugins.yumiGradleLicenser)
    alias(libs.plugins.gradlePluginPublish)
}

val projectName: Provider<String> = providers.gradleProperty("name")
val projectGroup: Provider<String> = providers.gradleProperty("group")
val projectVersion: Provider<String> = providers.gradleProperty("version")
val projectUrl: Provider<String> = providers.gradleProperty("url")

val javaVersion: Provider<Int> = libs.versions.java.map { it.toInt() }

base.archivesName = projectName
group = projectGroup.get()
version = projectVersion.get()
description = "Minimal Gradle plugin for reading .properties files in settings.gradle.kts and build.gradle.kts."

repositories {
    mavenCentral()
    gradlePluginPortal()
}
dependencies {
    implementation(platform(embeddedKotlin("bom")))
    implementation(embeddedKotlin("gradle-plugin"))
    implementation(embeddedKotlin("stdlib"))
    testImplementation(gradleTestKit())
    testImplementation(kotlin("test"))
}
gradlePlugin {
    website = projectUrl
    vcsUrl = projectUrl
    plugins {
        create("propertiesProject") {
            id = "com.smushytaco.properties"
            implementationClass = "com.smushytaco.properties.PropertiesPlugin"
            displayName = "Simple properties Gradle plugin"
            description = "Reads values from properties files in project build scripts."
            tags = listOf("properties", "java-properties", "properties-file", "key-value", "configuration-file", "property-reader", "file-properties")
        }

        create("propertiesSettings") {
            id = "com.smushytaco.properties.settings"
            implementationClass = "com.smushytaco.properties.PropertiesSettingsPlugin"
            displayName = "Simple properties Gradle settings plugin"
            description = "Reads values from properties files in settings scripts."
            tags = listOf("properties", "java-properties", "properties-file", "key-value", "configuration-file", "property-reader", "file-properties")
        }
    }
}
java {
    toolchain {
        languageVersion = javaVersion.map { JavaLanguageVersion.of(it) }
        vendor = JvmVendorSpec.ADOPTIUM
    }
    sourceCompatibility = JavaVersion.toVersion(javaVersion.get())
    targetCompatibility = JavaVersion.toVersion(javaVersion.get())
    withSourcesJar()
}
dokka {
    dokkaSourceSets.configureEach {
        reportUndocumented = true
    }
}
val licenseFile = run {
    val rootLicense = layout.projectDirectory.file("LICENSE")
    val parentLicense = layout.projectDirectory.file("../LICENSE")
    when {
        rootLicense.asFile.exists() -> {
            logger.lifecycle("Using LICENSE from project root: {}", rootLicense.asFile)
            rootLicense
        }
        parentLicense.asFile.exists() -> {
            logger.lifecycle("Using LICENSE from parent directory: {}", parentLicense.asFile)
            parentLicense
        }
        else -> {
            logger.warn("No LICENSE file found in project or parent directory.")
            null
        }
    }
}
tasks {
    withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        sourceCompatibility = javaVersion.get().toString()
        targetCompatibility = javaVersion.get().toString()
        if (javaVersion.get() > 8) options.release = javaVersion
    }
    withType<UpdateDaemonJvm>().configureEach {
        languageVersion = libs.versions.gradleJava.map { JavaLanguageVersion.of(it.toInt()) }
        vendor = JvmVendorSpec.ADOPTIUM
    }
    withType<JavaExec>().configureEach { defaultCharacterEncoding = "UTF-8" }
    withType<Javadoc>().configureEach { options.encoding = "UTF-8" }
    withType<Test>().configureEach { defaultCharacterEncoding = "UTF-8" }
    register<Jar>("dokkaJar") {
        description = "Generates a dokka jar."
        group = JavaBasePlugin.DOCUMENTATION_GROUP
        dependsOn(dokkaGenerateHtml)
        archiveClassifier = "javadoc"
        from(layout.buildDirectory.dir("dokka/html"))
    }
    named("build") { dependsOn(named("dokkaJar")) }
    withType<KotlinCompile>().configureEach {
        compilerOptions {
            moduleName = project.name
            extraWarnings = true
            jvmTarget = javaVersion.map { JvmTarget.valueOf("JVM_${if (it == 8) "1_8" else it}") }
        }
    }
    withType<Jar>().configureEach {
        licenseFile?.let {
            from(it) {
                rename { original -> "${original}_${archiveBaseName.get()}" }
            }
        }
    }
}
license {
    rule(file("HEADER"))
    include("**/*.kt")
    exclude("**/*.properties")
}