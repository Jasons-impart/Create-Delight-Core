package io.github.jasonsimpart.createdelightcore.mixin.bracer.compat;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

// Run after Create Ultimine merges its private handler. See CombatMixinPlugin.postApply.
@Pseudo
@Mixin(targets = "dev.ftb.mods.ftbultimine.FTBUltimine", priority = 500, remap = false)
public abstract class UltimineGateMixin {}
