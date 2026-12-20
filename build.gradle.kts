import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import net.ornithemc.ploceus.api.PloceusGradleExtensionApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("dev.kikugie.loom-back-compat")
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.compose")
    id("ploceus") version "1.19.1" apply false
}

val isOrnithe = sc.current.version == "1.8.9"
val ploceus = if (isOrnithe) {
    pluginManager.apply("net.fabricmc.fabric-loom-remap")
    pluginManager.apply("ploceus")

    configurations.configureEach {
        exclude(group = "org.lwjgl.lwjgl")
    }

    extensions.getByType<PloceusGradleExtensionApi>().apply {
        setIntermediaryGeneration(2)
    }
} else {
    null
}

version = "${property("mod.version")}+${sc.current.project}"
base.archivesName = property("mod.id") as String

val requiredJava = if (isOrnithe || sc.current.parsed >= "26.1") JavaVersion.VERSION_25 else JavaVersion.VERSION_21

val pkg = "org/polyfrost/keyframe"
val modernOnly = listOf("compat/Compat", "export/AudioCapture", "recording/SimpleVoiceChat", "playback/Keyframe", "playback/WorldCapture", "export/PreviewFrame", "export/RunOnceTest").map { "$pkg/$it.kt" } + "$pkg/mixin/Mixin_*.java" + "$pkg/camera/ViewCapture.java"
sourceSets.configureEach {
    val excluded = buildList {
        if (isOrnithe) addAll(modernOnly) else add("**/ornithe/**")
    }
    java.exclude(excluded)
    kotlin.exclude(excluded)
}

repositories {
    exclusiveContent {
        forRepository { maven("https://api.modrinth.com/maven") { name = "Modrinth" } }
        filter { includeGroup("maven.modrinth") }
    }
    exclusiveContent {
        forRepository { maven("https://maven.terraformersmc.com/releases") { name = "TerraformersMC" } }
        filter { includeGroup("com.terraformersmc") }
    }
    exclusiveContent {
        forRepository { maven("https://maven.maxhenkel.de/repository/public") { name = "MaxHenkel" } }
        filter { includeGroup("de.maxhenkel.voicechat") }
    }
    exclusiveContent {
        forRepository { maven("https://maven.taumc.org/releases") { name = "TauMC" } }
        filter { includeGroup("org.embeddedt.celeritas") }
    }
    maven("https://repo.polyfrost.org/releases") { name = "Polyfrost" }
    maven("https://maven.cloverclient.com/releases") {
        content { includeGroup("pl.tomgirl") }
    }
    mavenLocal {
        content {
            includeGroup("org.polyfrost.oneconfig")
        }
    }
    maven("https://central.sonatype.com/repository/maven-snapshots") {
        content { includeGroup("net.kyori") }
    }
    maven("https://redirector.kotlinlang.org/maven/compose-dev")
    google()
}

dependencies {
    minecraft("com.mojang:minecraft:${sc.current.version}")
    if (isOrnithe) {
        mappings(ploceus!!.featherMappings(property("deps.feather") as String))
        listOf(
            "core:0.13.0+mc14w27a-mc1.14.4",
            "entrypoints:0.6.1+mc13w16a-mc1.14.4",
            "lifecycle-events:0.6.1+mc13w36a-mc19w07a",
            "executors:0.1.1+mc14w21a-mc1.13.2",
            "text-components:0.2.0+mc13w36a-mc1.14.4",
            "networking:0.12.0+mc13w41a-mc18w30b",
            "networking-impl:0.3.0+mc14w31a-mc1.13-pre2",
            "registries:0.4.0+mc14w27a-mc17w46a",
            "crash-reports:0.1.0+mc1.4.3-mc1.14.4",
            "resource-loader:0.10.0+mc1.8.2-pre5-mc1.12.2",
            "localization:0.2.1+mc13w26a-mc18w01a",
            "biomes:0.1.1+mc1.8.2-pre5-mc15w51b",
            "blockentities:0.1.1+mca1.0.1_01-mc1.10.2",
            "blockentities-rendering:0.1.0+mca1.0.1_01-mc1.14.4",
            "blockstates:0.3.0+mc14w32c-mc1.8.9",
            "blocks:0.3.1+mc14w27a-mc15w35a",
            "branding:0.4.4+mc14w30a-mc16w05a",
            "items:0.3.2+mc14w26a-mc17w46a",
            "entities:0.1.3+mc1.8.2-pre5-mc1.10.2",
            "commands:0.1.0+mc14w28a-mc1.12.2",
            "config:0.6.3+mc14w27a-mc15w39c",
            "entities-rendering:0.1.0+mc14w05a-mc1.14.4",
            "keybinds:0.3.0+mc13w36a-mc17w15a",
        ).forEach { modImplementation("net.ornithemc.osl-gen2:$it") }
        modLocalRuntime("pl.tomgirl:pylon:${property("deps.pylon")}")
        modCompileOnly("maven.modrinth:argentum:${property("deps.argentum")}")
        compileOnly("org.embeddedt.celeritas:celeritas-common:${property("deps.celeritas")}") { isTransitive = false }
    } else {
        loomx.applyMojangMappings()
        compileOnly("de.maxhenkel.voicechat:voicechat-api:2.6.20")
        modImplementation("net.fabricmc.fabric-api:fabric-api:${property("deps.fabric_api")}")
    }

    if (sc.current.version != "1.21.1") modCompileOnly("maven.modrinth:better-screens:${property("deps.better_screens")}")
    if (sc.current.parsed >= "1.21.11") modCompileOnly("maven.modrinth:yacl:${property("deps.yacl")}")

    implementation(include("io.github.jaredmdobson:concentus:1.0.2")!!)
    modImplementation("net.fabricmc:fabric-loader:${property("deps.fabric_loader")}")
    modImplementation("net.fabricmc:fabric-language-kotlin:${property("deps.fabric_kotlin")}")
    modImplementation("org.polyfrost.oneconfig:${sc.current.project}-${if (isOrnithe) "ornithe" else "fabric"}:${property("deps.oneconfig")}")
    compileOnly("org.jspecify:jspecify:1.0.0")

    testImplementation(kotlin("test"))
    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

loom {
    fabricModJsonPath = rootProject.file("src/main/resources/fabric.mod.json")
    if (!isOrnithe) {
        accessWidenerPath = sc.process(
            rootProject.file("src/main/resources/keyframe.accesswidener"),
            "build/processed.accesswidener"
        )
    }

    decompilerOptions.named("vineflower") {
        options.put("mark-corresponding-synthetics", "1")
    }

    runConfigs.all {
        preferGradleTask = true
        generateRunConfig = true
        runDirectory = rootProject.file(if (isOrnithe) "run/ornithe" else "run")
    }
}

java {
    withSourcesJar()
    targetCompatibility = requiredJava
    sourceCompatibility = requiredJava

    toolchain {
        vendor = JvmVendorSpec.ADOPTIUM
        languageVersion = JavaLanguageVersion.of(requiredJava.majorVersion)
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.fromTarget(requiredJava.majorVersion)
    }
}

val skippedMixinNames = buildList {
    if (sc.current.parsed >= "26.3") add("Mixin_KeyboardHandler_Core")
    else addAll(listOf("Mixin_SDLEventHandler_Core", "Mixin_SwingState_Puppet"))
    if (sc.current.parsed >= "26.1") add("Mixin_GameRenderer_Puppet")
    if (sc.current.parsed >= "26.2") add("Mixin_GlBuffer_Export")
    if (sc.current.parsed >= "26.4") add("Mixin_RenderSection_Export")
    if (sc.current.parsed >= "1.21.11") add("Mixin_DebugScreenOverlay_Export")
    else addAll(listOf("Mixin_ClientAvatarState_Puppet", "Mixin_LocalPlayer_Spinning"))
    if (sc.current.parsed >= "1.21.11") add("Mixin_MobEffectInstance_Puppet")
    else addAll(listOf(
        "Mixin_GlBuffer_Export",
        "Mixin_Graphics_Blit",
        "Mixin_Graphics_Editor",
        "Mixin_GuiRenderer_Editor",
        "Mixin_HudCapture_VanillaHud",
        "Mixin_LevelRenderer_Export",
        "Mixin_RenderSection_Export",
    ))
}

tasks {
    processResources {
        val props = mapOf(
            "id" to project.property("mod.id").toString(),
            "name" to project.property("mod.name").toString(),
            "version" to project.version.toString(),
            "minecraft" to project.property("mod.mc_compat").toString(),
            "loader" to project.property("deps.fabric_loader").toString(),
            "java_version" to requiredJava.majorVersion,
            "oneconfig" to project.property("deps.oneconfig").toString(),
            "java" to "JAVA_${requiredJava.majorVersion}",
        )
        inputs.properties(props)
        inputs.property("skippedMixinNames", skippedMixinNames)
        val ornithe = isOrnithe
        val skippedMixins = skippedMixinNames

        filesMatching(listOf("fabric.mod.json", "*.mixins.json")) { expand(props) }
        filesMatching("keyframe.mixins.json") {
            filter { line ->
                val skipped = skippedMixins.any { "\"$it\"" in line }
                val wrongPlatform = if (ornithe) "\"Mixin_" in line else "\"ornithe.Mixin_" in line
                if (skipped || wrongPlatform) "" else line
            }
        }
        if (isOrnithe) exclude("keyframe.accesswidener")

        val out = destinationDir
        doLast {
            out.resolve("keyframe.mixins.json").takeIf { it.exists() }?.let {
                it.writeText(it.readText().replace(Regex(",(\\s*])"), "$1"))
            }
            val modJson = out.resolve("fabric.mod.json")
            @Suppress("UNCHECKED_CAST")
            val mod = JsonSlurper().parse(modJson) as MutableMap<String, Any?>
            if (ornithe) {
                (mod["depends"] as MutableMap<*, *>).remove("fabric-api")
                (mod["entrypoints"] as MutableMap<*, *>).remove("voicechat")
                mod.remove("accessWidener")
            }
            modJson.writeText(JsonOutput.prettyPrint(JsonOutput.toJson(mod)))
        }
    }

    withType<JavaCompile>().configureEach {
        options.release = requiredJava.majorVersion.toInt()
    }

    withType<Jar> {
        val name = project.property("mod.id")
        inputs.property("mod_id", name)
        from("../../LICENSE") { rename { "${it}_$name" } }
    }

    test {
        useJUnitPlatform()
    }

    register<Copy>("buildAndCollect") {
        group = "build"
        description = "Builds mod jars and copies results to `build/libs/{mod version}/`"

        inputs.property("version", project.property("mod.version"))
        from(loomx.modJar.flatMap { it.archiveFile }, loomx.modSourcesJar.flatMap { it.archiveFile })
        into(rootProject.layout.buildDirectory.file("libs/${project.property("mod.version")}"))
    }
}
