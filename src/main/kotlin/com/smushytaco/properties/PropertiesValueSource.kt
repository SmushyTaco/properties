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

import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.ValueSource
import org.gradle.api.provider.ValueSourceParameters
import java.util.Properties

/**
 * Provides values from properties files as a Gradle configuration-cache-aware value source.
 */
abstract class PropertiesValueSource :
    ValueSource<String, PropertiesValueSource.Parameters> {

    /**
     * Parameters used to locate and read a property value.
     */
    interface Parameters : ValueSourceParameters {
        /**
         * The properties file to read.
         */
        val file: RegularFileProperty

        /**
         * The name of the property to retrieve.
         */
        val name: Property<String>
    }

    /**
     * Reads and returns the requested value from the configured properties file.
     *
     * @return the value, or `null` if the file or key is absent
     */
    override fun obtain(): String? {
        val file = parameters.file.get().asFile

        if (!file.isFile) {
            return null
        }

        val properties = Properties()
        file.inputStream().use { properties.load(it) }

        return properties.getProperty(parameters.name.get())
    }
}
