package io.github.jasonsimpart.mixin.ae2;

import appeng.api.inventories.InternalInventory;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import appeng.menu.slot.CraftingTermSlot;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import de.cadentem.quality_food.util.QualityUtils;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;


@Mixin(CraftingTermSlot.class)
public abstract class CraftingTermSlotMixin {

    @Shadow(remap = false)
    abstract InternalInventory getPattern();
    @Shadow(remap = false)
    abstract protected RecipeHolder<CraftingRecipe> findRecipe(CraftingInput input, Level level);

    @Inject(method = "craftItem", at = @At("HEAD"), remap = false, require = 1)
    public void storeContainer(Player p, MEStorage inv, KeyCounter all, CallbackInfoReturnable<ItemStack> cir, @Share("itemHandler") LocalRef<IItemHandler> itemHandlerLocalRef) {
        ItemStackHandler itemStackHandler = new ItemStackHandler(9);
        for (int i = 0; i < getPattern().size(); i++) {
            itemStackHandler.setStackInSlot(i, getPattern().getStackInSlot(i));
        }
        itemHandlerLocalRef.set(itemStackHandler);
    }

    // 1.21.1 的 craftItem 里 RETURN 数量/顺序都变了（ordinal=3 已经扫不到），
    // 改成包所有返回值：空结果原样返回，非空才做品质换算。
    @ModifyReturnValue(method = "craftItem", at = @At("RETURN"), remap = false, require = 1)
    public ItemStack craftItemMixin(ItemStack original, Player p, MEStorage inv, KeyCounter all,
                                    @Share("itemHandler") LocalRef<IItemHandler> itemHandlerLocalRef) {
        if (original.isEmpty() || itemHandlerLocalRef.get() == null) {
            return original;
        }
        ItemStack itemStack = original.copy();
        List<ItemStack> grid = new ArrayList<>(9);
        for (int x = 0; x < 9; ++x) {
            grid.add(itemHandlerLocalRef.get().getStackInSlot(x));
        }
        // 1.21.1 把合成格输入换成 CraftingInput，配方改由 RecipeHolder 承载；品质换算仍要 Container 视图。
        RecipeHolder<CraftingRecipe> holder = this.findRecipe(CraftingInput.of(3, 3, grid), p.level());
        if (holder != null) {
            SimpleContainer container = new SimpleContainer(grid.toArray(ItemStack[]::new));
            QualityUtils.handleConversion(itemStack, container, holder, p.level().registryAccess());
        }
        return itemStack;
    }

}
