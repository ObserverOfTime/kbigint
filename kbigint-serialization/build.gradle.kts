import org.gradle.internal.os.OperatingSystem

val os: OperatingSystem = OperatingSystem.current()

plugins {
    `maven-publish`
    signing
    alias(libs.plugins.kotlin.mpp)
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.dokka)
}

kotlin {
    jvm()

    android {
        namespace = "$group.serialization"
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

    linuxX64 {}
    linuxArm64 {}
    mingwX64 {}
    macosArm64 {}
    iosArm64 {}
    iosX64 {}
    iosSimulatorArm64 {}

    applyDefaultHierarchyTemplate()

    jvmToolchain(17)

    sourceSets {
        commonMain {
            dependencies {
                implementation(project(":kbigint"))
                implementation(libs.kotlin.stdlib)
                implementation(libs.kotlin.serialization.core)
            }
        }

        commonTest {
            dependencies {
                implementation(libs.kotlin.test)
                implementation(libs.kotlin.serialization.json)
            }
        }

        jsTest {
            resources.srcDir(project(":kbigint").file("src/javascript"))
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
    moduleName.set("KBigInt Serialization")
    pluginsConfiguration.html {
        footerMessage.set("(c) 2024-2027 ObserverOfTime")
    }
    dokkaSourceSets.configureEach {
        jdkVersion.set(17)
        includes.from(file("README.md"))
        externalDocumentationLinks.register("kotlinx.serialization") {
            url("https://kotlinlang.org/api/kotlinx.serialization/")
        }
    }
    dokkaPublications.configureEach {
        suppressInheritedMembers.set(false)
    }
}

publishing {
    publications.withType(MavenPublication::class) {
        artifact(tasks["javadocJar"])
        pom {
            name.set("KBigInt Serialization")
            description.set("The serialization module of the KBigInt library")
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
