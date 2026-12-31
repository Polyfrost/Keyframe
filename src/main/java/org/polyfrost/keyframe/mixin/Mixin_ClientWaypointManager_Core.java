package org.polyfrost.keyframe.mixin;

//? if >=1.21.11 {
import com.mojang.datafixers.util.Either;
import net.minecraft.client.waypoints.ClientWaypointManager;
import net.minecraft.world.waypoints.TrackedWaypoint;
import org.polyfrost.keyframe.playback.Keyframe;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.UUID;

@Mixin(ClientWaypointManager.class)
abstract class Mixin_ClientWaypointManager_Core {
	@Shadow
	@Final
	private Map<Either<UUID, String>, TrackedWaypoint> waypoints;

	@Inject(method = "updateWaypoint", at = @At("HEAD"))
	private void keyframe$trackUnknown(TrackedWaypoint waypoint, CallbackInfo ci) {
		if (Keyframe.INSTANCE.getActive()) waypoints.putIfAbsent(waypoint.id(), waypoint);
	}
}
//?}
