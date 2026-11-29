package io.github.jasonsimpart.mixin.quality_food;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashMap;
import java.util.Map;
import de.cadentem.quality_food.core.attachments.LevelData;
import de.cadentem.quality_food.core.codecs.Quality;

/**
 * quality_food's LevelData iterates a plain {@link HashMap} during level save while other threads
 * can write to it; a concurrent resize makes {@code qualities.get(key)} return null for a live key
 * and crashes on {@code .ordinal()}. Serialization is guarded by copying the entry set first and
 * skipping transient null values, leaving every read/write path untouched.
 *
 * <p>1.21.1 fork dropped {@code storedItemStacks} and encodes each value through {@code Quality.CODEC},
 * so the safe copy keeps that exact tag layout.</p>
 */
@Mixin(value = LevelData.class, remap = false)
public abstract class LevelDataMixin {
    @Shadow
    private HashMap<Long, Quality> qualities;

    @Inject(method = "serializeNBT", at = @At("HEAD"), cancellable = true)
    private void create_Delight_Core$serializeNBT(CallbackInfoReturnable<CompoundTag> cir) {
        cir.setReturnValue(create_Delight_Core$serializeSafe());
    }

    @Unique
    private CompoundTag create_Delight_Core$serializeSafe() {
        CompoundTag tag = new CompoundTag();

        Map<Long, Quality> snapshot;
        try {
            snapshot = new HashMap<>(qualities);
        } catch (RuntimeException ignored) {
            snapshot = Map.of();
        }
        for (Map.Entry<Long, Quality> entry : snapshot.entrySet()) {
            Quality quality = entry.getValue();
            if (quality == null) {
                continue;
            }
            Quality.CODEC.encodeStart(NbtOps.INSTANCE, quality).result()
                    .ifPresent(encoded -> tag.put(String.valueOf(entry.getKey()), encoded));
        }

        return tag;
    }
}
