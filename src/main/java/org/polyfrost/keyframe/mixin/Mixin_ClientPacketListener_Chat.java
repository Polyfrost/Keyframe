package org.polyfrost.keyframe.mixin;

//? if >1.8.9 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.chat.ChatListener;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.LastSeenMessages;
import net.minecraft.network.chat.MessageSignatureCache;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.network.chat.SignedMessageBody;
import net.minecraft.network.chat.SignedMessageValidator;
import net.minecraft.network.protocol.game.ClientboundDeleteChatPacket;
import org.polyfrost.keyframe.playback.Keyframe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;

@Mixin(ClientPacketListener.class)
abstract class Mixin_ClientPacketListener_Chat {
	@WrapOperation(method = "handleSystemChat", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/chat/ChatListener;handleSystemMessage(Lnet/minecraft/network/chat/Component;Z)V"))
	private void keyframe$muteSystemChat(ChatListener listener, Component message, boolean flag, Operation<Void> original) {
		if (Keyframe.INSTANCE.getMutesChatEvents()) Keyframe.INSTANCE.showSystemChat(message, flag);
		else original.call(listener, message, flag);
	}

	//? if >=26.1 {
	@WrapOperation(method = "handleSystemChat", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/chat/ChatListener;handleOverlay(Lnet/minecraft/network/chat/Component;)V"))
	private void keyframe$muteOverlay(ChatListener listener, Component message, Operation<Void> original) {
		if (Keyframe.INSTANCE.getMutesChatEvents()) Keyframe.INSTANCE.showOverlay(message);
		else original.call(listener, message);
	}
	//?}

	@WrapOperation(method = "handlePlayerChat", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/SignedMessageBody$Packed;unpack(Lnet/minecraft/network/chat/MessageSignatureCache;)Ljava/util/Optional;"))
	private Optional<SignedMessageBody> keyframe$unpackReplayedChat(SignedMessageBody.Packed body, MessageSignatureCache cache, Operation<Optional<SignedMessageBody>> original) {
		Optional<SignedMessageBody> unpacked = original.call(body, cache);
		if (unpacked.isPresent() || !Keyframe.INSTANCE.getActive()) return unpacked;
		return Optional.of(new SignedMessageBody(body.content(), body.timeStamp(), body.salt(), LastSeenMessages.EMPTY));
	}

	@WrapOperation(method = "handlePlayerChat", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/SignedMessageValidator;updateAndValidate(Lnet/minecraft/network/chat/PlayerChatMessage;)Lnet/minecraft/network/chat/PlayerChatMessage;"))
	private PlayerChatMessage keyframe$acceptReplayedChat(SignedMessageValidator validator, PlayerChatMessage message, Operation<PlayerChatMessage> original) {
		return Keyframe.INSTANCE.getActive() ? message : original.call(validator, message);
	}

	@Inject(method = "handleDeleteChat", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/Connection;disconnect(Lnet/minecraft/network/chat/Component;)V"), cancellable = true)
	private void keyframe$ignoreUnknownDeletion(ClientboundDeleteChatPacket packet, CallbackInfo ci) {
		if (Keyframe.INSTANCE.getActive()) ci.cancel();
	}

	@WrapOperation(method = "handlePlayerChat", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/chat/ChatListener;handlePlayerChatMessage(Lnet/minecraft/network/chat/PlayerChatMessage;Lcom/mojang/authlib/GameProfile;Lnet/minecraft/network/chat/ChatType$Bound;)V"))
	private void keyframe$mutePlayerChat(ChatListener listener, PlayerChatMessage message, GameProfile sender, ChatType.Bound bound, Operation<Void> original) {
		if (Keyframe.INSTANCE.getMutesChatEvents()) Keyframe.INSTANCE.showPlayerChat(listener, message, sender, bound);
		else original.call(listener, message, sender, bound);
	}

	@WrapOperation(method = "handleDisguisedChat", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/chat/ChatListener;handleDisguisedChatMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/ChatType$Bound;)V"))
	private void keyframe$muteDisguisedChat(ChatListener listener, Component message, ChatType.Bound bound, Operation<Void> original) {
		if (Keyframe.INSTANCE.getMutesChatEvents()) Keyframe.INSTANCE.showDisguisedChat(message, bound);
		else original.call(listener, message, bound);
	}
}
//?}
