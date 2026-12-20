package org.polyfrost.keyframe.mixin;

//? if 1.8.9 {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.packet.s2c.play.ChatMessageS2CPacket;
import org.polyfrost.keyframe.playback.Keyframe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClientPacketListener.class)
abstract class Mixin_ClientPlayNetworkHandler_Chat {
	@Unique
	private static final byte ACTION_BAR = 2;

	@WrapMethod(method = "handleChatMessage")
	private void keyframe$muteReplayedChat(ChatMessageS2CPacket packet, Operation<Void> original) {
		if (!Keyframe.INSTANCE.getMutesChatEvents()) {
			original.call(packet);
			return;
		}
		Minecraft minecraft = Minecraft.getInstance();
		if (packet.getType() == ACTION_BAR) minecraft.gui.setOverlayMessage(packet.getMessage(), false);
		else Keyframe.INSTANCE.addServerChat(() -> minecraft.gui.getChat().addMessage(packet.getMessage()));
	}

	@WrapOperation(method = "handleChatMessage", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent;addMessage(Lnet/minecraft/network/chat/Component;)V"))
	private void keyframe$markServerChat(ChatComponent chat, Component message, Operation<Void> original) {
		Keyframe.INSTANCE.addServerChat(() -> original.call(chat, message));
	}
}
*///?}
