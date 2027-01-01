package za.co.neroland.neronotes.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import za.co.neroland.neronotes.client.play.NoteKeys;

/**
 * While the player plays an instrument, the note keys (the hotbar keys, unless others are set) play notes instead of
 * changing the slot. Caught here because a note has to sound when the key goes down, not at the next game tick.
 */
@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin {

    @Inject(method = "set(Lcom/mojang/blaze3d/platform/InputConstants$Key;Z)V", at = @At("HEAD"), cancellable = true)
    private static void neronotes$noteKey(InputConstants.Key key, boolean down, CallbackInfo ci) {
        if (NoteKeys.onKey(key, down)) {
            ci.cancel();
        }
    }

    @Inject(method = "click(Lcom/mojang/blaze3d/platform/InputConstants$Key;)V", at = @At("HEAD"), cancellable = true)
    private static void neronotes$noteClick(InputConstants.Key key, CallbackInfo ci) {
        if (NoteKeys.takes(key)) {
            ci.cancel();
        }
    }
}
