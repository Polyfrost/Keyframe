package org.polyfrost.keyframe.camera

//? if >1.8.9
import net.minecraft.client.Camera
import net.minecraft.client.Minecraft
//? if >1.8.9 {
import net.minecraft.client.player.LocalPlayer
import net.minecraft.util.Mth
//?}
import org.polyfrost.keyframe.editor.DEFAULT_FOV
import org.polyfrost.keyframe.playback.FreeCamera

object ViewCapture {
    private var fovScale = Float.NaN
    private var playbackFovScale = Float.NaN
    private var lastFov = DEFAULT_FOV

    //? if >1.8.9 {
    private var yawOffset = 0f
    private var pitchOffset = 0f
    private var playbackYawOffset = 0f
    private var playbackPitchOffset = 0f

    @JvmStatic
    fun capture(camera: Camera, partialTick: Float) {
        val minecraft = Minecraft.getInstance()
        val player = minecraft.player
        //? if >=1.21.11 {
        if (player == null || player != camera.entity()) {
        //?} else
        /*if (player == null || player != camera.getEntity()) {*/
            yawOffset = 0f
            pitchOffset = 0f
            return
        }
        //? if >=1.21.11 {
        var yaw = camera.yRot()
        var pitch = camera.xRot()
        //?} else {
        /*var yaw = camera.getYRot()
        var pitch = camera.getXRot()
        *///?}
        if (minecraft.options.cameraType.isMirrored) {
            yaw -= 180f
            pitch = -pitch
        }
        yawOffset = Mth.wrapDegrees(yaw - player.getViewYRot(partialTick))
        pitchOffset = pitch - player.getViewXRot(partialTick)
    }

    @JvmStatic
    fun yaw(player: LocalPlayer, partialTick: Float): Float = player.getViewYRot(partialTick) + yawOffset

    @JvmStatic
    fun pitch(player: LocalPlayer, partialTick: Float): Float = player.getViewXRot(partialTick) + pitchOffset

    @JvmStatic
    fun yawOffset(): Float = yawOffset

    @JvmStatic
    fun pitchOffset(): Float = pitchOffset

    @JvmStatic
    fun playOffset(yaw: Float, pitch: Float) {
        playbackYawOffset = yaw
        playbackPitchOffset = pitch
    }

    @JvmStatic
    fun playYaw(yaw: Float): Float = yaw + playbackYawOffset

    @JvmStatic
    fun playPitch(pitch: Float): Float = pitch + playbackPitchOffset
    //?}

    @JvmStatic
    fun fov(fov: Float): Float {
        val base = baseFov()
        fovScale = fov / base
        val free = FreeCamera.current
        lastFov = when {
            free != null -> free.fov
            playbackFovScale.isNaN() -> fov
            else -> playbackFovScale * base
        }
        return lastFov
    }

    @JvmStatic
    fun playerFov(): Float {
        val base = baseFov()
        return if (playbackFovScale.isNaN()) base else playbackFovScale * base
    }

    @JvmStatic
    fun lastFov(): Float = lastFov

    @JvmStatic
    fun fovScale(): Float = fovScale

    @JvmStatic
    fun playFov(scale: Float) {
        playbackFovScale = scale
    }

    //? if >1.8.9 {
    private fun baseFov(): Float = Minecraft.getInstance().options.fov().get().toFloat()
    //?} else
    //private fun baseFov(): Float = Minecraft.getInstance().options.fov
}
