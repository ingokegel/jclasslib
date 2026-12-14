import org.gradle.plugins.ide.idea.model.IdeaModel
import org.jetbrains.kotlin.gradle.targets.js.yarn.YarnPlugin
import org.jetbrains.kotlin.gradle.targets.js.yarn.YarnRootExtension

plugins {
    idea
}

version = "7.1"
val rootBuildDir = file("build/gradle")
layout.buildDirectory = rootBuildDir

subprojects {
    layout.buildDirectory = File(rootBuildDir, path.substring(1).replace(':', '/'))

    group = "org.jclasslib"
    version = rootProject.version

    repositories {
        flatDir {
            dirs = setOf(file("lib"), file("$rootDir/lib-compile"))
        }
        maven("https://jitpack.io") {
            content {
                includeGroup("com.github.ingokegel")
                // multi-module assertj-swing fork with JUnit jupiter support
                includeGroup("com.github.ingokegel.assertj-swing")
            }
        }
        mavenCentral()
    }

    pluginManager.withPlugin("kotlin") {
        configure<JavaPluginExtension> {
            toolchain {
                languageVersion = JavaLanguageVersion.of(JAVA_COMPILE_VERSION)
                vendor = JvmVendorSpec.ADOPTIUM
            }
        }

        dependencies {
            add("testImplementation", "org.testng:testng:6.8.8")
        }

        tasks.withType<Test>().configureEach {
            useTestNG()
        }
    }

    apply(plugin = "idea")
    configure<IdeaModel> {
        module {
            inheritOutputDirs = true
            isDownloadJavadoc = true
            isDownloadSources = true
        }
    }

}

// Keep the Kotlin/JS test tooling on patched npm dependency versions.
plugins.withType<YarnPlugin> {
    configure<YarnRootExtension> {
        nodeJsRoot.versions.mocha.version = "12.0.3"
        resolution("glob", "14.0.6")
        resolution("minimatch", "11.0.13")
    }
}

tasks {
    getByName<Wrapper>("wrapper") {
        gradleVersion = "9.9.1"
        distributionType = Wrapper.DistributionType.ALL
    }

    register("dist") {
        dependsOn(":data:dist", ":browser:dist", ":agent:dist")
    }

    updateDaemonJvm {
        languageVersion = JavaLanguageVersion.of(JAVA_COMPILE_VERSION)
    }
}

idea {
    module {
        name = "root"
        excludeDirs = files("build", "dist", "media").files + excludeDirs
    }
}
