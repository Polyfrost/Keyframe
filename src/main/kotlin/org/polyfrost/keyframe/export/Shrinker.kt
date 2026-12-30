package org.polyfrost.keyframe.export

//? if >=1.21.1
import com.mojang.blaze3d.systems.RenderSystem
//? if >=1.21.11 {
import com.mojang.renderpearl.api.textures.FilterMode
import com.mojang.renderpearl.api.textures.GpuTexture
import com.mojang.renderpearl.api.textures.GpuTextureView
//?}
//? if >=26.4 {
import net.minecraft.client.renderer.pipeline.RenderPipelines
//?} elif >=1.21.11 {
/*import net.minecraft.client.renderer.RenderPipelines
*///?}
//? if <1.21.11 {
/*import org.polyfrost.keyframe.compat.GlDevice
import org.polyfrost.keyframe.compat.GpuTexture
*///?}

/** Scales a texture down on the GPU, so that only the small copy has to be read back. */
internal class Shrinker {
	private var target: GpuTexture? = null
	//? if >=1.21.11 {
	private var targetView: GpuTextureView? = null
	private var source: GpuTexture? = null
	private var sourceView: GpuTextureView? = null
	//?}

	fun shrink(texture: GpuTexture, width: Int, height: Int): GpuTexture {
		val device = RenderSystem.getDevice()
		val small = target?.takeIf { it.getWidth(0) == width && it.getHeight(0) == height } ?: run {
			target?.close()
			val usage = GpuTexture.USAGE_RENDER_ATTACHMENT or GpuTexture.USAGE_COPY_SRC
			device.createTexture({ "Keyframe small picture" }, usage, texture.format, width, height, 1, 1).also {
				target = it
				//? if >=1.21.11 {
				targetView?.close()
				targetView = device.createTextureView(it)
				//?}
			}
		}
		//? if >=1.21.11 {
		val input = sourceView?.takeIf { source === texture } ?: device.createTextureView(texture).also {
			sourceView?.close()
			sourceView = it
			source = texture
		}
		device.createCommandEncoder().drawOver(targetView!!, RenderPipelines.TRACY_BLIT, input, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR))
		//?} else
		/*device.createCommandEncoder().shrinkTexture(texture, small)*/
		return small
	}

	fun close() {
		//? if >=1.21.11 {
		sourceView?.close()
		targetView?.close()
		source = null
		sourceView = null
		targetView = null
		//?}
		target?.close()
		target = null
	}
}
