package org.polyfrost.keyframe

import net.fabricmc.api.ClientModInitializer
import org.polyfrost.keyframe.editor.Editor
import org.polyfrost.keyframe.editor.EditorExport
import org.polyfrost.keyframe.recording.Highlights
import org.polyfrost.keyframe.recording.Recorder
import org.polyfrost.keyframe.recording.RecordingHud
//? if >=1.21.1 {
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback
import net.fabricmc.fabric.api.client.command.v2.ClientCommands
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents
import net.fabricmc.fabric.api.client.screen.v1.Screens
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.components.AbstractStringWidget
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.client.gui.screens.PauseScreen
import net.minecraft.client.gui.screens.TitleScreen
import net.minecraft.network.chat.Component
//? if <26.2 {
/*import org.polyfrost.keyframe.compat.toggle
*///?}
//? if >=1.21.1 <26.2 {
/*import org.polyfrost.keyframe.compat.screen
import org.polyfrost.keyframe.compat.setScreen
*///?}
//? if >=1.21.11 <26.2 {
/*import org.polyfrost.keyframe.compat.map
*///?}
//?} else {
/*import com.mojang.brigadier.builder.LiteralArgumentBuilder
import org.polyfrost.oneconfig.internal.legacy.command.ClientCommandRegistrationCallback
import org.polyfrost.oneconfig.internal.legacy.command.FabricClientCommandSource
*///?}

object KeyframeMod : ClientModInitializer {
	const val MOD_ID: String = "keyframe"

	override fun onInitializeClient() {
		KeyframeConfig.preload()
		RecordingHud.register(KeyframeConfig.id) { Recorder.recording }
		Channels.install()
		//? if >=1.21.1 {
		Highlights.register()
		ClientCommandRegistrationCallback.EVENT.register { dispatcher, _ ->
			dispatcher.register(ClientCommands.literal("keyframe-record").executes {
				Recorder.toggle()
				1
			})
		}
		ClientLifecycleEvents.CLIENT_STOPPING.register { Recorder.finish() }
		ClientTickEvents.END_CLIENT_TICK.register {
			Editor.tick()
			EditorExport.tick()
		}
		ScreenEvents.AFTER_INIT.register { _, screen, _, _ ->
			if (screen is TitleScreen && KeyframeConfig.enabled) {
				Screens.getWidgets(screen).add(Button.builder(Component.literal("Edit")) { Editor.open() }.bounds(4, 4, 60, 20).build())
			}
			if (screen is PauseScreen && screen.showsPauseMenu() && Recorder.writing) {
				val widgets = Screens.getWidgets(screen)
				val menu = widgets.filter { it !is AbstractStringWidget }
				val right = menu.maxOfOrNull { it.right } ?: return@register
				val rows = menu.filter { it.right == right }.map { it.y }.distinct().sorted()
				val recording = Recorder.recording
				widgets.add(Button.builder(Component.literal(if (recording) "■" else "§c●")) {
					Recorder.toggle()
					Minecraft.getInstance().gui.setScreen(null)
				}.bounds(right + 4, rows[if (rows.size >= 4) 1 else 0], 20, 20)
					.tooltip(Tooltip.create(Component.literal(if (recording) "Stop Recording" else "Start Recording")))
					.build())
			}
		}
		//?} else {
		/*ClientCommandRegistrationCallback.EVENT.register { dispatcher, _ ->
			dispatcher.register(LiteralArgumentBuilder.literal<FabricClientCommandSource>("keyframe-record").executes {
				Recorder.toggle()
				1
			})
		}
		*///?}
	}
}
