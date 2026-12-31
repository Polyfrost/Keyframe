package org.polyfrost.keyframe.mixin;

//? if 1.8.9 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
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
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
abstract class Mixin_ClientPlayNetworkHandler_Chat {
    @Unique
    private static final byte ACTION_BAR = 2;

    @Inject(method = "handleChatMessage", at = @At("HEAD"), cancellable = true, order = 1100)
    private void keyframe$muteReplayedChat(ChatMessageS2CPacket packet, CallbackInfo ci) {
        if (!Keyframe.INSTANCE.getMutesChatEvents()) return;
        ci.cancel();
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
