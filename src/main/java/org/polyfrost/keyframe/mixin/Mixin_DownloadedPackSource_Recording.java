package org.polyfrost.keyframe.mixin;

//? if >1.8.9 {
import net.minecraft.client.resources.server.DownloadedPackSource;
import net.minecraft.client.resources.server.PackReloadConfig;
import net.minecraft.server.packs.repository.Pack;
import org.polyfrost.keyframe.recording.ServerPacks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Mixin(DownloadedPackSource.class)
abstract class Mixin_DownloadedPackSource_Recording {
    @Inject(method = "loadRequestedPacks", at = @At("HEAD"))
    private void keyframe$savePacks(List<PackReloadConfig.IdAndPath> packs, CallbackInfoReturnable<List<Pack>> cir) {
        Map<UUID, Path> saved = new LinkedHashMap<>();
        for (PackReloadConfig.IdAndPath pack : packs) saved.put(pack.id(), pack.path());
        ServerPacks.record(saved);
    }
}
//?}
