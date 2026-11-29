package io.github.jasonsimpart.mixin.ae2;

import appeng.menu.AEBaseMenu;
import appeng.menu.me.items.CraftingTermMenu;
import de.cadentem.quality_food.util.QualityUtils;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(CraftingTermMenu.class)
public abstract class CraftingTermMenuMixin extends AEBaseMenu {
    @Shadow(remap = false)
    private RecipeHolder<CraftingRecipe> currentRecipe;

    public CraftingTermMenuMixin(MenuType<?> menuType, int id, Inventory playerInventory, Object host) {
        super(menuType, id, playerInventory, host);
    }

    @ModifyArg(method = "updateCurrentRecipeAndOutput", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lappeng/menu/slot/CraftingTermSlot;set(Lnet/minecraft/world/item/ItemStack;)V"))
    public ItemStack updateCurrentRecipeAndOutput(ItemStack stack) {
        if (!stack.isEmpty() && currentRecipe != null) {
            // 1.21.1 的 AEBaseMenu 自己就有 public getPlayerInventory()，不再需要 accessor。
            Level level = getPlayerInventory().player.level();
            // 1.21.1 的 CraftingInput 只实现 RecipeInput，品质换算要的是 Container，这里按合成格重建一份。
            var matrix = ((CraftingTermMenu) (Object) this).getCraftingMatrix();
            SimpleContainer container = new SimpleContainer(matrix.size());
            for (int slot = 0; slot < matrix.size(); slot++) {
                container.setItem(slot, matrix.getStackInSlot(slot));
            }
            QualityUtils.handleConversion(stack, container, currentRecipe, level.registryAccess());
        }
        return stack;
    }
}
