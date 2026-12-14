import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    kotlin("multiplatform")
    id("org.jetbrains.dokka")
    id("com.vanniktech.maven.publish")
}

configurePublishing()

dependencies {
    commonTestImplementation(kotlin("test"))
    commonMainImplementation("org.jetbrains.kotlinx:kotlinx-io-core:0.9.3")
}

kotlin {
    jvmToolchain {
        languageVersion = JavaLanguageVersion.of(JAVA_COMPILE_VERSION)
        vendor = JvmVendorSpec.ADOPTIUM
    }

    jvm {
    }

    sourceSets {
        getByName("jvmTest") {
            dependencies {
                implementation("org.ow2.asm:asm:9.11.1")
            }
        }
    }

    js {
        nodejs()
    }
}


dokka {
    moduleName = "jclasslib data"
    dokkaSourceSets.named("jvmMain") {
        includes.from("packages.md")
    }
}

tasks {
    val copyDist = register<Copy>("copyDist") {
        from(kotlin.jvm().compilations["main"].compileDependencyFiles)
        from("jvmJar")
        into(externalLibsDir)
    }

    val doc = register("doc") {
        dependsOn(dokkaGenerate)
    }

    register("dist") {
        dependsOn(doc, copyDist)
    }

    named<Test>("jvmTest") {
        javaLauncher.set(
            project.javaToolchains.launcherFor {
                languageVersion.set(JavaLanguageVersion.of(JAVA_RUN_VERSION))
            }
        )
        useJUnitPlatform()
        val majorVersions = listOf(8, 11, 17)
        for (majorVersion in majorVersions) {
            setJreSystemProperty(majorVersion)
        }
        systemProperty("majorVersions", majorVersions.joinToString(separator = ","))

        propertyOrNull("profilingJvmArg")?.let {
            jvmArgs(it)
        }
    }

    val compileTestJavaJvm = register<JavaCompile>("compileTestJavaJvm") {
        javaCompiler.set(
            project.javaToolchains.compilerFor {
                languageVersion.set(JavaLanguageVersion.of(JAVA_RUN_VERSION))
            }
        )
        source(kotlin.sourceSets["jvmTest"].kotlin.sourceDirectories.map {
            fileTree(it) {
                include("**/*.java")
            }
        })

        val compileTestKotlinJvm = getByName<KotlinCompile>("compileTestKotlinJvm")
        destinationDirectory = compileTestKotlinJvm.destinationDirectory.get().asFile.parentFile.resolve("java")
        classpath = compileTestKotlinJvm.classpathSnapshotProperties.classpathSnapshot
    }

    named("jvmTestClasses") {
        dependsOn(compileTestJavaJvm)
    }
}

fun Test.setJreSystemProperty(majorVersion: Int) {
    val javaHome = project.javaToolchains.launcherFor {
        languageVersion = JavaLanguageVersion.of(majorVersion)
    }.get().metadata.installationPath.asFile.path

    systemProperty("javaHome.$majorVersion", javaHome)
}
