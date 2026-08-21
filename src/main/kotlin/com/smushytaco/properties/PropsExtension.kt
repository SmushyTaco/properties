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

import org.gradle.api.provider.Provider
import org.gradle.api.provider.ProviderFactory
import java.io.File

/**
 * Gradle extension for retrieving values from properties files.
 */
class PropsExtension internal constructor(
    private val providers: ProviderFactory,
    private val rootDirectory: File,
) {
    /**
     * Returns a provider for the requested property value.
     *
     * @param name the property name to retrieve
     * @param filename the properties filename to read, relative to the build root
     * @return a provider containing the value, or an absent provider if the value is not found
     */
    @Suppress("unused")
    @JvmOverloads
    fun fetch(
        name: String,
        filename: String = "gradle.properties",
    ): Provider<String> {
        require(name.isNotBlank()) {
            "Property name must not be blank"
        }

        require(filename.isNotBlank()) {
            "Properties filename must not be blank"
        }

        return providers.of(PropertiesValueSource::class.java) {
            parameters.name.set(name)
            parameters.file.fileValue(resolveFile(filename))
        }
    }

    private fun resolveFile(filename: String): File {
        val candidate = File(filename)
        return if (candidate.isAbsolute) {
            candidate
        } else {
            rootDirectory.resolve(filename)
        }
    }
}
