/*
 * Copyright 2026 Nikan Radan
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.smushytaco.properties

import org.gradle.testkit.runner.GradleRunner
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertTrue

class PropertiesPluginFunctionalTest {
    @Test
    fun `reads property value from build script`() {
        val testProjectDir = createTestProject()

        testProjectDir.resolve("gradle.properties").writeText(
            """
            API_KEY=super-secret-key
            """.trimIndent()
        )

        writeProjectBuild(
            testProjectDir = testProjectDir,
            valueExpression = """props.fetch("API_KEY")""",
        )

        val result = runner(testProjectDir)
            .withArguments("--configuration-cache", "printProperty")
            .build()

        assertTrue(result.output.contains("PROPERTY_VALUE: super-secret-key"))
    }

    @Test
    fun `uses provider fallback when key is missing`() {
        val testProjectDir = createTestProject()

        testProjectDir.resolve("gradle.properties").writeText(
            """
            OTHER_VALUE=hello
            """.trimIndent()
        )

        writeProjectBuild(
            testProjectDir = testProjectDir,
            valueExpression = """props.fetch("MISSING_VALUE").orElse("fallback")""",
        )

        val result = runner(testProjectDir)
            .withArguments("--configuration-cache", "printProperty")
            .build()

        assertTrue(result.output.contains("PROPERTY_VALUE: fallback"))
    }

    @Test
    fun `uses provider fallback when properties file is missing`() {
        val testProjectDir = createTestProject()

        writeProjectBuild(
            testProjectDir = testProjectDir,
            valueExpression = """props.fetch("MISSING_VALUE", "missing.properties").orElse("fallback")""",
        )

        val result = runner(testProjectDir)
            .withArguments("--configuration-cache", "printProperty")
            .build()

        assertTrue(result.output.contains("PROPERTY_VALUE: fallback"))
    }

    @Test
    fun `reads property value from custom filename`() {
        val testProjectDir = createTestProject()

        testProjectDir.resolve("application.properties").writeText(
            """
            API_KEY=production-key
            """.trimIndent()
        )

        writeProjectBuild(
            testProjectDir = testProjectDir,
            valueExpression = """
                props.fetch(
                    name = "API_KEY",
                    filename = "application.properties",
                )
            """.trimIndent(),
        )

        val result = runner(testProjectDir)
            .withArguments("--configuration-cache", "printProperty")
            .build()

        assertTrue(result.output.contains("PROPERTY_VALUE: production-key"))
    }

    @Test
    fun `uses java properties duplicate key semantics`() {
        val testProjectDir = createTestProject()

        testProjectDir.resolve("gradle.properties").writeText(
            """
            MODE=development
            MODE=production
            """.trimIndent()
        )

        writeProjectBuild(
            testProjectDir = testProjectDir,
            valueExpression = """props.fetch("MODE")""",
        )

        val result = runner(testProjectDir)
            .withArguments("--configuration-cache", "printProperty")
            .build()

        assertTrue(result.output.contains("PROPERTY_VALUE: production"))
    }

    @Test
    fun `uses java properties escape semantics`() {
        val testProjectDir = createTestProject()

        testProjectDir.resolve("gradle.properties").writeText(
            """
            MESSAGE=hello\ world
            """.trimIndent()
        )

        writeProjectBuild(
            testProjectDir = testProjectDir,
            valueExpression = """props.fetch("MESSAGE")""",
        )

        val result = runner(testProjectDir)
            .withArguments("--configuration-cache", "printProperty")
            .build()

        assertTrue(result.output.contains("PROPERTY_VALUE: hello world"))
    }

    @Test
    fun `reads property value from settings script`() {
        val testProjectDir = Files
            .createTempDirectory("properties-settings-plugin-test")
            .toFile()

        testProjectDir.resolve("gradle.properties").writeText(
            """
            SETTINGS_VALUE=hello-from-settings
            """.trimIndent()
        )

        testProjectDir.resolve("settings.gradle.kts").writeText(
            $$"""
            plugins {
                id("com.smushytaco.properties.settings")
            }

            val value = props.fetch("SETTINGS_VALUE").get()

            println("SETTINGS_VALUE: $value")

            rootProject.name = "test-properties"
            """.trimIndent()
        )

        testProjectDir.resolve("build.gradle.kts").writeText("")

        val result = runner(testProjectDir)
            .withArguments("--configuration-cache", "help")
            .build()

        assertTrue(result.output.contains("SETTINGS_VALUE: hello-from-settings"))
    }

    @Test
    fun `reads custom properties file from settings script`() {
        val testProjectDir = Files
            .createTempDirectory("properties-settings-plugin-test")
            .toFile()

        testProjectDir.resolve("local.properties").writeText(
            """
            SETTINGS_VALUE=hello-from-local
            """.trimIndent()
        )

        testProjectDir.resolve("settings.gradle.kts").writeText(
            $$"""
            plugins {
                id("com.smushytaco.properties.settings")
            }

            val value = props.fetch(
                name = "SETTINGS_VALUE",
                filename = "local.properties",
            ).get()

            println("SETTINGS_VALUE: $value")

            rootProject.name = "test-properties"
            """.trimIndent()
        )

        testProjectDir.resolve("build.gradle.kts").writeText("")

        val result = runner(testProjectDir)
            .withArguments("--configuration-cache", "help")
            .build()

        assertTrue(result.output.contains("SETTINGS_VALUE: hello-from-local"))
    }

    @Test
    fun `properties change invalidates configuration cache`() {
        val testProjectDir = createTestProject()

        val propertiesFile = testProjectDir.resolve("cache.properties")
        propertiesFile.writeText(
            """
            CACHE_VALUE=first
            """.trimIndent()
        )

        writeProjectBuild(
            testProjectDir = testProjectDir,
            valueExpression = """props.fetch("CACHE_VALUE", "cache.properties")""",
        )

        val firstResult = runner(testProjectDir)
            .withArguments("--configuration-cache", "printProperty")
            .build()

        assertTrue(firstResult.output.contains("PROPERTY_VALUE: first"))

        propertiesFile.writeText(
            """
            CACHE_VALUE=second
            """.trimIndent()
        )

        val secondResult = runner(testProjectDir)
            .withArguments("--configuration-cache", "printProperty")
            .build()

        assertTrue(secondResult.output.contains("PROPERTY_VALUE: second"))
    }

    @Test
    fun `reuses configuration cache`() {
        val testProjectDir = createTestProject()

        testProjectDir.resolve("cache.properties").writeText(
            """
            CACHE_VALUE=hello-cache
            """.trimIndent()
        )

        writeProjectBuild(
            testProjectDir = testProjectDir,
            valueExpression = """props.fetch("CACHE_VALUE", "cache.properties")""",
        )

        runner(testProjectDir)
            .withArguments("--configuration-cache", "printProperty")
            .build()

        val result = runner(testProjectDir)
            .withArguments("--configuration-cache", "printProperty")
            .build()

        assertTrue(result.output.contains("PROPERTY_VALUE: hello-cache"))

        assertTrue(
            result.output.contains("Reusing configuration cache.") ||
                    result.output.contains("Configuration cache entry reused."),
            result.output,
        )
    }

    private fun createTestProject(): File {
        val testProjectDir = Files
            .createTempDirectory("properties-plugin-test")
            .toFile()

        testProjectDir.resolve("settings.gradle.kts").writeText(
            """
            rootProject.name = "test-properties"
            """.trimIndent()
        )

        return testProjectDir
    }

    private fun writeProjectBuild(
        testProjectDir: File,
        valueExpression: String,
    ) {
        testProjectDir.resolve("build.gradle.kts").writeText(
            $$"""
            import org.gradle.api.DefaultTask
            import org.gradle.api.provider.Property
            import org.gradle.api.tasks.Input
            import org.gradle.api.tasks.TaskAction

            plugins {
                id("com.smushytaco.properties")
            }

            abstract class PrintPropertyTask : DefaultTask() {
                @get:Input
                abstract val value: Property<String>

                @TaskAction
                fun printValue() {
                    println("PROPERTY_VALUE: ${value.get()}")
                }
            }

            tasks.register<PrintPropertyTask>("printProperty") {
                value.set(
                    $$valueExpression
                )
            }
            """.trimIndent()
        )
    }

    private fun runner(testProjectDir: File): GradleRunner {
        return GradleRunner.create()
            .withProjectDir(testProjectDir)
            .withPluginClasspath()
            .forwardOutput()
    }
}
