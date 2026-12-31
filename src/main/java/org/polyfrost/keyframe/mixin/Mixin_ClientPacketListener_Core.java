package org.polyfrost.keyframe.mixin;

//? if >1.8.9 {
//? if >=1.21.11 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.network.protocol.game.ClientboundPlayerChatPacket;
import org.polyfrost.keyframe.playback.Keyframe;
import org.objectweb.asm.Opcodes;
//?}
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import org.polyfrost.keyframe.playback.WorldCapture;
import org.polyfrost.keyframe.recording.Recorder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
abstract class Mixin_ClientPacketListener_Core {
    @Inject(method = "close", at = @At("HEAD"))
    private void keyframe$closeRecording(CallbackInfo ci) {
        Recorder.INSTANCE.close(((ClientPacketListener) (Object) this).getConnection());
    }

    @Inject(method = "handleAddEntity", at = @At("HEAD"))
    private void keyframe$rememberSpawnData(ClientboundAddEntityPacket packet, CallbackInfo ci) {
        WorldCapture.INSTANCE.onAddEntity(packet.getId(), packet.getData());
    }

    //? if >=1.21.11 {
    @ModifyExpressionValue(method = "handlePlayerChat", at = @At(value = "FIELD", target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;nextChatIndex:I", opcode = Opcodes.GETFIELD))
    private int keyframe$followReplayChatIndex(int expected, @Local(argsOnly = true) ClientboundPlayerChatPacket packet) {
        return Keyframe.INSTANCE.getActive() ? packet.globalIndex() : expected;
    }
    //?}
}
//?}
