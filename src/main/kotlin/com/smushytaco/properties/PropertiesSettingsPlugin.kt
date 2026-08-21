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

import org.gradle.api.Plugin
import org.gradle.api.initialization.Settings

/**
 * Gradle settings plugin that exposes values from properties files through the `props` extension.
 */
@Suppress("unused")
class PropertiesSettingsPlugin : Plugin<Settings> {
    /**
     * Registers the `props` extension for the target settings instance.
     *
     * @param target the settings instance the plugin is applied to
     */
    override fun apply(target: Settings) {
        target.extensions.add(
            "props",
            PropsExtension(
                providers = target.providers,
                rootDirectory = target.rootDir,
            ),
        )
    }
}
