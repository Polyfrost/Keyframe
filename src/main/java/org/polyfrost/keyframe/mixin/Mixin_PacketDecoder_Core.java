package org.polyfrost.keyframe.mixin;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import java.util.List;
import net.minecraft.network.PacketDecoder;
//? if >1.8.9 {
import net.minecraft.network.ProtocolInfo;
import org.polyfrost.keyframe.recording.Recorder;
//?} else {
/*import net.minecraft.network.Connection;
import net.minecraft.network.NetworkProtocol;
import net.minecraft.network.PacketFlow;
import org.polyfrost.keyframe.playback.PacketTap;
*///?}
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PacketDecoder.class)
abstract class Mixin_PacketDecoder_Core {
    @Shadow
    @Final
    //? if >1.8.9 {
    private ProtocolInfo<?> protocolInfo;
    //?} else
    //private PacketFlow flow;

    @Inject(method = "decode", at = @At("HEAD"))
    private void keyframe$tap(ChannelHandlerContext ctx, ByteBuf in, List<Object> out, CallbackInfo ci) {
        //? if >1.8.9 {
        if (((Object) this).equals(ctx.handler())) {
            Recorder.INSTANCE.tap(protocolInfo, in);
        }
        //?} else {
        /*if (this.flow == PacketFlow.CLIENTBOUND && ctx.channel().attr(Connection.PROTOCOL).get() == NetworkProtocol.PLAY) {
            PacketTap.frame(in);
        }
        *///?}
    }
}
