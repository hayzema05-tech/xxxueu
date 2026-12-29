package org.telegram.plugin

import com.android.build.api.variant.AndroidComponentsExtension
import org.gradle.api.DefaultTask
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.io.File
import java.nio.charset.StandardCharsets

abstract class GenerateLocalizationUtilsJavaTask : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val localizationFiles: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val javaOutputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val tags = sortedSetOf("en")
        localizationFiles.files.forEach { file ->
            val dir = file.parentFile.name
            if (dir.startsWith("values-")) {
                val qualifier = dir.removePrefix("values-")
                tags.add(if (qualifier.startsWith("b+")) qualifier.substring(2).replace('+', '-') else qualifier.replace("-r", "-"))
            }
        }
        val packageDir = javaOutputDir.get().asFile.resolve("org/telegram/localization")
        packageDir.mkdirs()
        packageDir.resolve("LocalizationUtils.java").bufferedWriter(StandardCharsets.UTF_8).use { out ->
            out.appendLine("package org.telegram.localization;")
            out.appendLine("import java.util.Locale;")
            out.appendLine("public final class LocalizationUtils {")
            out.appendLine(" public static final String DEFAULT_LOCALIZATION = \"localization_en.bin\";")
            out.appendLine(" private LocalizationUtils() {}")
            out.appendLine(" public static String getLocalizationAsset(Locale locale) {")
            out.appendLine("  if (locale == null) return null;")
            out.appendLine("  String tag = locale.toLanguageTag();")
            out.appendLine("  switch (tag) {")
            tags.forEach { tag ->
                val asset = "localization_" + tag.lowercase().replace(Regex("[^a-z0-9_]"), "_") + ".bin"
                out.appendLine("   case \"$tag\": return \"$asset\";")
            }
            out.appendLine("  }")
            out.appendLine("  switch (locale.getLanguage()) {")
            tags.filter { !it.contains('-') }.forEach { tag ->
                val asset = "localization_" + tag.lowercase().replace(Regex("[^a-z0-9_]"), "_") + ".bin"
                out.appendLine("   case \"$tag\": return \"$asset\";")
            }
            out.appendLine("   default: return null;")
            out.appendLine("  }")
            out.appendLine(" }")
            out.appendLine("}")
        }
    }
}

class TelegramBuildPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        val androidComponents = project.extensions.findByType(AndroidComponentsExtension::class.java)
            ?: error("Apply com.android.application/library before org.telegram.build-plugin")
        androidComponents.onVariants { variant ->
            val suffix = variant.name.replaceFirstChar { it.uppercase() }
            val task = project.tasks.register(
                "generate${suffix}LocalizationUtilsJava",
                GenerateLocalizationUtilsJavaTask::class.java
            ) {
                localizationFiles.from(project.fileTree("src/main/res") { include("values-*/strings.xml") })
                javaOutputDir.set(project.layout.buildDirectory.dir("generated/generateLocalizationUtilsJava/${variant.name}"))
            }
            variant.sources.java?.addGeneratedSourceDirectory(task, GenerateLocalizationUtilsJavaTask::javaOutputDir)
        }
    }
}
