package io.github.jasonsimpart.createdelightcore.mixin.jei;

import io.github.jasonsimpart.createdelightcore.compat.jei.anvil.ArcaneSource;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "io.redspace.ironsspellbooks.jei.ArcaneAnvilJeiRecipe", remap = false)
public abstract class ArcaneRecipeMixin implements ArcaneSource {
    @Unique private Data createdelightcore$arcane;

    @Override public Data createdelightcore$arcaneData() { return createdelightcore$arcane; }

    @Inject(method = "<init>(Lnet/minecraft/world/item/Item;Lnet/minecraft/world/item/Item;)V", at = @At("RETURN"))
    private void createdelightcore$orb(Item tool, Item orb, CallbackInfo ci) {
        createdelightcore$arcane = new Data(Kind.ORB, tool, orb, null, 0);
    }

    @Inject(method = "<init>(Lnet/minecraft/world/item/Item;Lio/redspace/ironsspellbooks/api/spells/AbstractSpell;)V",
            at = @At("RETURN"))
    private void createdelightcore$imbue(Item tool, AbstractSpell spell, CallbackInfo ci) {
        createdelightcore$arcane = new Data(Kind.IMBUE, tool, null, spell, 0);
    }

    @Inject(method = "<init>(Lio/redspace/ironsspellbooks/api/spells/AbstractSpell;I)V", at = @At("RETURN"))
    private void createdelightcore$scroll(AbstractSpell spell, int level, CallbackInfo ci) {
        createdelightcore$arcane = new Data(Kind.SCROLL, null, null, spell, level);
    }

    @Inject(method = "<init>(Lio/redspace/ironsspellbooks/api/spells/AbstractSpell;)V", at = @At("RETURN"))
    private void createdelightcore$ring(AbstractSpell spell, CallbackInfo ci) {
        createdelightcore$arcane = new Data(Kind.RING, null, null, spell, 0);
    }
}
