package io.github.jasonsimpart.createdelightcore.mixin.kaleidoscopeworldliquor;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "com.bmt.kaleidoscope_world_liquor.effect.LevelBoostEffect", remap = false)
public abstract class LevelBoostExperienceMixin {
    @Redirect(method = "addExperienceLevels(Lnet/minecraft/world/entity/LivingEntity;I)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;giveExperienceLevels(I)V", remap = true),
            require = 1, allow = 1)
    private void createdelightcore$giveExperiencePoints(Player player, int levels, LivingEntity entity, int amplifier) {
        player.giveExperiencePoints(120 * (amplifier + 1));
    }
}
