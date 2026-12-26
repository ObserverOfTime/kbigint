import java.io.OutputStream.nullOutputStream
import org.gradle.internal.os.OperatingSystem
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget
import org.jetbrains.kotlin.gradle.tasks.CInteropProcess
import org.jetbrains.kotlin.konan.target.HostManager
import org.jetbrains.kotlin.konan.target.PlatformManager

val os: OperatingSystem = OperatingSystem.current()
val libsDir = layout.buildDirectory.get().dir("tmp").dir("libs")
val libtommathDir = projectDir.resolve("src/nativeInterop/libtommath")

inline val File.unixPath: String
    get() = if (!os.isWindows) path else path.replace(File.separatorChar, '/')

fun KotlinNativeTarget.libtommath() {
    val suffix = name.replaceFirstChar(Char::uppercaseChar)
    val buildDir = layout.buildDirectory.dir("cmake/${konanTarget.name}")
    val libDir = libsDir.dir(konanTarget.name).asFile

    val configureLibtommath = tasks.register<Exec>("configureLibtommath$suffix") {
        group = "build"
        description = "Configure the static library for ${konanTarget.name}"
        executable = "cmake"
        standardOutput = nullOutputStream()

        onlyIf { HostManager().isEnabled(konanTarget) }

        dependsOn("downloadKotlinNativeDistribution")

        val konanHome = project.extra["konanHome"] as String
        inputs.property("konanHome", konanHome)
        inputs.file(libtommathDir.resolve("CMakeLists.txt"))
        outputs.file(buildDir.map { it.file("CMakeCache.txt") })

        doFirst {
            val platform = PlatformManager(konanHome).platform(konanTarget)
            val llvmDir = File(platform.absoluteLlvmHome, "bin")
            val cFlags = platform.clang.clangArgs + listOf("-DMP_NO_FILE", "-DMP_USE_ENUMS")
            val exe = if (os.isWindows) ".exe" else ""

            args("-S", libtommathDir.unixPath, "-B", buildDir.get().asFile.unixPath)
            args("-G", "Ninja", "-DCMAKE_BUILD_TYPE=RelWithDebInfo")
            args("-DCMAKE_C_COMPILER=" + llvmDir.resolve("clang$exe").unixPath)
            args("-DCMAKE_AR=" + llvmDir.resolve("llvm-ar$exe").unixPath)
            args("-DCMAKE_C_FLAGS=" + cFlags.joinToString(" "))
            args("-DBUILD_SHARED_LIBS=OFF")
            args("-DCMAKE_TRY_COMPILE_TARGET_TYPE=STATIC_LIBRARY")
            args("-DCMAKE_ARCHIVE_OUTPUT_DIRECTORY=" + libDir.unixPath)
            if (konanTarget.family.isAppleFamily) {
                args("-DCMAKE_OSX_SYSROOT=" + platform.absoluteTargetSysRoot)
                args("-DCMAKE_OSX_DEPLOYMENT_TARGET=")
            }
        }
    }

    val buildLibtommath = tasks.register<Exec>("buildLibtommath$suffix") {
        group = "build"
        description = "Build the static library for ${konanTarget.name}"
        executable = "cmake"
        standardOutput = nullOutputStream()

        onlyIf { HostManager().isEnabled(konanTarget) }

        args("--build", buildDir.get().asFile.unixPath)

        inputs.files(configureLibtommath)
        inputs.files(fileTree(libtommathDir) { include("*.c", "*.h") })
        outputs.file(libDir.resolve("libtommath.a"))
    }

    tasks.withType<CInteropProcess>().configureEach {
        if (konanTarget == this@libtommath.konanTarget)
            inputs.files(buildLibtommath)
    }

    compilations.named("main") {
        cinterops.register("tommath") {
            includeDirs.allHeaders(libtommathDir)
            extraOpts("-libraryPath", libsDir.dir(konanTarget.name))
        }
    }
}

plugins {
    `maven-publish`
    signing
    alias(libs.plugins.kotlin.mpp)
    alias(libs.plugins.android.library)
    alias(libs.plugins.dokka)
}

kotlin {
    jvm()

    android {
        namespace = group.toString()
        compileSdk = 36
        minSdk = 24
        withSourcesJar(true)
        withHostTest {}
    }

    js {
        outputModuleName.set(project.name)

        browser {
            webpackTask {
                esModules.set(true)
            }

            testTask {
                useKarma {
                    useChromeHeadlessNoSandbox()
                }
            }
        }

        nodejs {
            testTask {
                useMocha()
            }
        }

        useEsModules()

        compilerOptions {
            target.set("es2020")
        }
    }

    linuxX64 { libtommath() }
    linuxArm64 { libtommath() }
    mingwX64 { libtommath() }
    macosArm64 { libtommath() }
    iosArm64 { libtommath() }
    iosX64 { libtommath() }
    iosSimulatorArm64 { libtommath() }

    applyDefaultHierarchyTemplate()

    jvmToolchain(17)

    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    sourceSets {
        commonMain {
            dependencies {
                implementation(libs.kotlin.stdlib)
            }
        }

        commonTest {
            dependencies {
                implementation(libs.kotlin.test)
            }
        }

        jsMain {
            resources.srcDir(file("src/javascript"))
        }
    }
}

tasks.withType<AbstractPublishToMaven>().configureEach {
    mustRunAfter(tasks.withType<Sign>())
}

tasks.register<Jar>("javadocJar") {
    group = "documentation"
    description = "Create javadoc JAR"
    archiveClassifier.set("javadoc")
    from(files("README.md"))
}

dokka {
    moduleName.set("KBigInt")
    pluginsConfiguration.html {
        footerMessage.set("(c) 2024-2027 ObserverOfTime")
    }
    dokkaSourceSets.configureEach {
        jdkVersion.set(17)
        includes.from(file("README.md"))
    }
    dokkaPublications.configureEach {
        suppressInheritedMembers.set(false)
    }
}

publishing {
    publications.withType(MavenPublication::class) {
        artifact(tasks["javadocJar"])
        pom {
            name.set("KBigInt")
            description.set("Kotlin Multiplatform BigInteger library")
            url.set("https://observeroftime.github.io/kbigint/")
            inceptionYear.set("2024")
            licenses {
                license {
                    name.set("Apache License 2.0")
                    url.set("https://www.apache.org/licenses/LICENSE-2.0")
                }
            }
            developers {
                developer {
                    id.set("ObserverOfTime")
                    name.set("Ioannis Somos")
                    email.set("chronobserver@disroot.org")
                    url.set("https://github.com/ObserverOfTime")
                }
            }
            scm {
                url.set("https://github.com/ObserverOfTime/kbigint")
                connection.set("scm:git:git://github.com/ObserverOfTime/kbigint.git")
                developerConnection.set("scm:git:ssh://github.com/ObserverOfTime/kbigint.git")
            }
            ciManagement {
                system.set("GitHub Actions")
                url.set("https://github.com/ObserverOfTime/kbigint/actions")
            }
        }
    }

    repositories {
        maven {
            name = "GitHub"
            url = uri("https://maven.pkg.github.com/observeroftime/kbigint")
            credentials {
                username = System.getenv("GITHUB_ACTOR")
                password = System.getenv("GITHUB_TOKEN")
            }
        }

        maven {
            name = "local"
            url = uri(rootProject.layout.buildDirectory.dir("repo"))
        }
    }
}

signing {
    isRequired = System.getenv("CI") != null
    if (isRequired) {
        val key = System.getenv("SIGNING_KEY")
        val password = System.getenv("SIGNING_PASSWORD")
        useInMemoryPgpKeys(key, password)
    }
    sign(publishing.publications)
}
