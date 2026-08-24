# Properties Gradle Plugin

[![Gradle Plugin Portal](https://img.shields.io/gradle-plugin-portal/v/com.smushytaco.properties?label=Gradle%20Plugin%20Portal)](https://plugins.gradle.org/plugin/com.smushytaco.properties)
[![Dokka Docs](https://img.shields.io/badge/docs-dokka-brightgreen.svg)](https://smushytaco.github.io/properties)

A small, configuration-cache-friendly Gradle plugin for reading Java `.properties` files from both `build.gradle.kts` and `settings.gradle.kts`.

---

## 🚀 TL;DR (Quick Start)

For `build.gradle.kts`:

```kotlin
plugins {
    id("com.smushytaco.properties") version "1.0.1"
}

val apiKey = props.fetch("API_KEY").get()
```

With `gradle.properties`:

```properties
API_KEY=super-secret-key
```

That’s it.

Need a fallback value? Use Gradle's `Provider` API:

```kotlin
val apiUrl = props.fetch("API_URL")
    .getOrElse("https://localhost")
```

Need a different properties file?

```kotlin
val apiKey = props.fetch(
    name = "API_KEY",
    filename = "application.properties",
).get()
```

Need values from `settings.gradle.kts` instead?

```kotlin
plugins {
    id("com.smushytaco.properties.settings") version "1.0.1"
}

val repoUsername = props.fetch("REPO_USERNAME").get()
```

---

## 💡 What this plugin solves

Gradle has first-class support for Gradle project properties through `providers.gradleProperty(...)`, but it does not provide a parsed, key-oriented `ValueSource` for arbitrary Java `.properties` files.

This plugin provides that missing piece with one deliberately small API:

- ✅ Works from **`build.gradle.kts`**
- ✅ Works from **`settings.gradle.kts`**
- ✅ Reads standard **Java `.properties` syntax**
- ✅ Uses **`java.util.Properties`**, with no third-party parser dependency
- ✅ Supports **custom properties filenames**
- ✅ Returns Gradle **`Provider<String>`** values
- ✅ Uses Gradle's Provider API for fallbacks and optional values
- ✅ Is **configuration-cache friendly**

There is only one API you need to remember:

```kotlin
props.fetch(
    name = "API_KEY",
    filename = "gradle.properties",
)
```

---

## ❌ Without this plugin

For a one-off properties file you can write the parsing yourself:

```kotlin
val properties = java.util.Properties().apply {
    rootDir.resolve("application.properties")
        .inputStream()
        .use(::load)
}

val apiKey = properties.getProperty("API_KEY")
```

But now the build script owns the file I/O, parser setup, missing-file handling, provider wiring, and configuration-cache input tracking.

---

## ✔ With this plugin

```kotlin
plugins {
    id("com.smushytaco.properties") version "1.0.1"
}

val apiKey = props.fetch("API_KEY", "application.properties")
```

The plugin handles the Gradle integration while Java's built-in `java.util.Properties` handles parsing.

---

## 🔌 Plugin IDs

The same plugin artifact provides two Gradle entry points:

| Where you need properties values | Plugin ID                            |
|----------------------------------|--------------------------------------|
| `build.gradle.kts`               | `com.smushytaco.properties`          |
| `settings.gradle.kts`            | `com.smushytaco.properties.settings` |

Both expose the same `props.fetch(...)` API.

---

## 🔎 Reading values

The extension exposes one function:

```kotlin
fun fetch(
    name: String,
    filename: String = "gradle.properties",
): Provider<String>
```

### Default file

```kotlin
val apiKey = props.fetch("API_KEY")
```

This reads `API_KEY` directly from:

```text
gradle.properties
```

### Custom filename

```kotlin
val apiKey = props.fetch(
    name = "API_KEY",
    filename = "application.properties",
)
```

Any Java properties file can be selected:

```kotlin
props.fetch("API_KEY", filename = "application.properties")
props.fetch("API_KEY", filename = "local.properties")
props.fetch("API_KEY", filename = "production.properties")
props.fetch("API_KEY", filename = "config/secrets.properties")
```

Relative filenames are resolved from the Gradle build root. Absolute paths are also accepted.

---

## 📦 Provider-based API

`fetch(...)` returns a Gradle `Provider<String>`:

```kotlin
val apiKey = props.fetch("API_KEY")
```

If the selected file or key is absent, the provider is absent.

Use Gradle's normal Provider API for the behavior you want:

```kotlin
val optionalValue = props.fetch("OPTIONAL_VALUE").orNull
val withFallback = props.fetch("API_URL").orElse("https://localhost")
val eagerFallback = props.fetch("API_URL").getOrElse("https://localhost")
```

When possible, keep the provider lazy and wire it directly into another Gradle property:

```kotlin
someTask {
    apiKey.set(props.fetch("API_KEY"))
}
```

---

## 🧱 Using the project plugin

Apply `com.smushytaco.properties` when you need file-backed properties from `build.gradle.kts`:

```kotlin
plugins {
    id("com.smushytaco.properties") version "1.0.1"
}

val apiKey = props.fetch("API_KEY").get()
val apiUrl = props.fetch("API_URL")
    .getOrElse("https://localhost")
```

Given:

```properties
API_KEY=development-key
API_URL=https://example.com
```

the values resolve to:

```text
API_KEY -> development-key
API_URL -> https://example.com
```

---

## ⚙️ Using the settings plugin

Apply `com.smushytaco.properties.settings` when you need values during settings evaluation:

```kotlin
plugins {
    id("com.smushytaco.properties.settings") version "1.0.1"
}

val repoUsername = props.fetch("REPO_USERNAME").get()
val repoPassword = props.fetch("REPO_PASSWORD").get()

dependencyResolutionManagement {
    repositories {
        mavenCentral()

        maven {
            url = uri("https://example.com/maven")

            credentials {
                username = repoUsername
                password = repoPassword
            }
        }
    }
}

rootProject.name = "my-project"
```

The settings plugin is useful for configuration that happens before project build scripts are evaluated, such as dependency repositories, dependency resolution configuration, and project inclusion logic.

> The plugin must itself be resolved before its `props` extension exists, so it cannot configure the `pluginManagement {}` block that resolves the plugin.

---

## 📁 File resolution

Relative filenames are resolved from the Gradle build root.

For example:

```text
my-project/
├── gradle.properties
├── application.properties
├── local.properties
├── settings.gradle.kts
├── build.gradle.kts
└── app/
    └── build.gradle.kts
```

This:

```kotlin
props.fetch("API_KEY")
```

reads:

```text
my-project/gradle.properties
```

and this:

```kotlin
props.fetch(
    name = "API_KEY",
    filename = "application.properties",
)
```

reads:

```text
my-project/application.properties
```

This remains consistent even when the project plugin is applied from a subproject.

---

## ☕ Java `.properties` semantics

Parsing is performed with Java's built-in:

```java
java.util.Properties.load(InputStream)
```

This is the same parser family Gradle itself uses when loading `gradle.properties`.

That means normal Java properties behavior applies, including:

- `=` / `:` / whitespace key-value separators
- `#` and `!` comments
- backslash escapes
- continued logical lines using a trailing `\`
- `\uXXXX` Unicode escapes
- later duplicate keys replacing earlier values
- the traditional `InputStream` encoding rules used by `Properties.load(InputStream)`

For example:

```properties
name=hello\ world
path=C:\\Users\\example
unicode=\u263A
mode=development
mode=production
```

Fetching `mode` returns:

```text
production
```

because `java.util.Properties` uses last-value-wins semantics for duplicate keys.

The plugin intentionally does **not** add interpolation, includes, list splitting, command substitution, or another extended properties dialect.

---

## 🆚 `props.fetch(...)` vs `providers.gradleProperty(...)`

These APIs solve different problems.

Use Gradle's built-in API when you want a **Gradle project property**:

```kotlin
providers.gradleProperty("API_KEY")
```

That participates in Gradle's normal project-property resolution and precedence rules.

Use this plugin when you want to read a key directly from a **specific properties file**:

```kotlin
props.fetch("API_KEY", "application.properties")
```

`props.fetch(...)` does not merge command-line project properties, environment-backed Gradle properties, user-home `gradle.properties`, or other Gradle property sources. It reads exactly the selected file.

---

## 🧱 Configuration cache friendliness

The plugin is designed around Gradle's configuration cache.

`props.fetch(...)` creates a `Provider<String>` backed by a Gradle `ValueSource`.

The selected properties file is read from inside that value source instead of directly while applying the plugin.

The implementation avoids:

- `afterEvaluate { ... }`
- task-graph listeners
- global mutable state
- storing a `Project` inside the extension
- direct properties-file reads from plugin application code

This lets Gradle account for the requested property value when storing and reusing configuration-cache entries.

You can safely run builds with:

```text
./gradlew build --configuration-cache
```

---

## 🧠 Why there are two plugins

Gradle has separate plugin targets for projects and settings:

```kotlin
Plugin<Project>
```

and:

```kotlin
Plugin<Settings>
```

Rather than mixing those Gradle lifecycles together, this project exposes two small entry points:

```text
com.smushytaco.properties
com.smushytaco.properties.settings
```

Both share the same `PropertiesValueSource` and the same `props.fetch(...)` API.

Use only the one you need, or apply each one in its appropriate script when you need file-backed properties in both places.

---

## 📚 Documentation

- **Dokka docs:** https://smushytaco.github.io/properties
- **Gradle Plugin Portal:** https://plugins.gradle.org/plugin/com.smushytaco.properties

If you encounter an issue with Gradle integration, file resolution, Java properties parsing, settings support, or configuration-cache behavior, please open an issue or PR.
