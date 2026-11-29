package io.github.jasonsimpart.mixin.vintageimprovements;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import io.github.jasonsimpart.content.util.StorageRecipeQuality;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 振动机"拆包"分支的品质传递。
 *
 * 1.21.1 的 process() 不再用 ItemStack#setCount 消耗输入，而是：
 *   inputInv.getStackInSlot(0) -> findUnpacking -> ItemStack#shrink -> CraftingRecipe#getResultItem(HolderLookup.Provider)
 * 所以快照锚点换成 shrink，产出锚点直接包住 getResultItem（顺带省掉对 Optional 局部变量的 ordinal 猜测）。
 */
@Pseudo
@Mixin(targets = "com.negodya1.vintageimprovements.content.kinetics.vibration.VibratingTableBlockEntity", remap = false)
public abstract class VibratingTableQualityMixin extends BlockEntity {
    protected VibratingTableQualityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @WrapOperation(method = "process", at = @At(value = "INVOKE", remap = false,
            target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V", ordinal = 0), require = 1)
    private void createdelightcore$snapshotSource(ItemStack source, int amount, Operation<Void> original,
            @Share("unpackingSource") LocalRef<ItemStack> snapshot) {
        snapshot.set(source.copyWithCount(1));
        original.call(source, amount);
    }

    @WrapOperation(method = "process", at = @At(value = "INVOKE", remap = false,
            target = "Lnet/minecraft/world/item/crafting/CraftingRecipe;getResultItem(Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;"),
            require = 1)
    private ItemStack createdelightcore$inheritUnpackingQuality(CraftingRecipe recipe, HolderLookup.Provider registries,
            Operation<ItemStack> original, @Share("unpackingSource") LocalRef<ItemStack> snapshot) {
        ItemStack output = original.call(recipe, registries);
        ItemStack source = snapshot.get();
        if (source == null || level == null) {
            return output;
        }
        return StorageRecipeQuality.convert(output, new SimpleContainer(source), recipe, level);
    }
}
