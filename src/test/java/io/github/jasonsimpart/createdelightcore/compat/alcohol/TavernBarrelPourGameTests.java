package io.github.jasonsimpart.createdelightcore.compat.alcohol;

import com.github.ysbbbbbb.kaleidoscopetavern.block.brew.BarrelBlock;
import com.github.ysbbbbbb.kaleidoscopetavern.crafting.recipe.BarrelRecipe;
import com.github.ysbbbbbb.kaleidoscopetavern.init.ModBlocks;
import com.github.ysbbbbbb.kaleidoscopetavern.util.FluidUtils;
import com.simibubi.create.content.fluids.transfer.EmptyingRecipe;
import com.simibubi.create.content.fluids.transfer.GenericItemEmptying;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeBuilder;
import de.cadentem.quality_food.core.Quality;
import de.cadentem.quality_food.util.QualityUtils;
import io.github.jasonsimpart.createdelightcore.CreateDelightCore;
import io.github.jasonsimpart.createdelightcore.compat.kaleidoscopetavern.TavernBarrelPour;
import io.github.jasonsimpart.createdelightcore.registry.CDFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

@GameTestHolder(CreateDelightCore.MODID)
@PrefixGameTestTemplate(false)
public class TavernBarrelPourGameTests {
    @GameTest(template = "humidity_regulator_empty")
    public static void barrelLidPoursAnEntireRecipeContainerOnlyWhenAccepted(GameTestHelper helper) {
        var level = helper.getLevel();
        var fluid = CDFluids.GENETIC_CULTURE.get().getSource();
        var bottle = new ItemStack(Items.APPLE, 2);
        QualityUtils.applyQuality(bottle, Quality.GOLD);
        helper.assertTrue(fluid.getBucket() == Items.AIR && !FluidUtils.isFluidContainer(bottle),
                "The regression fixture has no bucket or Forge item fluid handler");

        var emptying = new ProcessingRecipeBuilder<EmptyingRecipe>(EmptyingRecipe::new,
                new ResourceLocation(CreateDelightCore.MODID, "test/barrel_pour_emptying"))
                .require(Items.APPLE).output(fluid, 250).output(Items.GLASS_BOTTLE).build();
        var brewing = new BarrelRecipe(new ResourceLocation(CreateDelightCore.MODID, "test/barrel_pour"),
                NonNullList.of(Ingredient.EMPTY, Ingredient.of(Items.SUGAR), Ingredient.EMPTY, Ingredient.EMPTY, Ingredient.EMPTY),
                fluid, Ingredient.of(Items.GLASS_BOTTLE), new ItemStack(Items.HONEY_BOTTLE), 20);

        var base = new BlockPos(3, 1, 3);
        var lid = base.above(2);
        var state = ModBlocks.BARREL.get().defaultBlockState().setValue(BarrelBlock.FACING, Direction.NORTH)
                .setValue(BarrelBlock.INDEX, 4);
        helper.setBlock(base, state.setValue(BarrelBlock.LAYER, AttachFace.FLOOR));
        helper.setBlock(lid, state.setValue(BarrelBlock.LAYER, AttachFace.CEILING));
        var lidPos = helper.absolutePos(lid);
        var barrel = BarrelBlock.getBarrelEntity(level, lidPos, level.getBlockState(lidPos));
        helper.assertTrue(barrel != null, "The lid resolves to the barrel controller");
        barrel.setOpen(true);

        var player = FakePlayerFactory.getMinecraft(level);
        boolean creative = player.getAbilities().instabuild;
        player.getAbilities().instabuild = false;
        player.getInventory().clearContent();
        var manager = level.getRecipeManager();
        var original = new ArrayList<Recipe<?>>(manager.getRecipes());
        try {
            manager.replaceRecipes(List.of(emptying));
            helper.assertTrue(TavernBarrelPour.findRecipe(level, bottle) == null,
                    "A fluid with only a Create emptying recipe is not a barrel base liquid");
            manager.replaceRecipes(List.of(emptying, brewing));

            var drained = GenericItemEmptying.emptyItem(level, bottle.copyWithCount(1), true).getFirst();
            player.setItemInHand(InteractionHand.MAIN_HAND, bottle);
            var tank = barrel.getFluid();
            var result = useLid(helper, lidPos, player);
            helper.assertTrue(result.consumesAction() && tank.getFluidAmount() == 250
                            && tank.getFluid().isFluidEqual(drained)
                            && bottle.getCount() == 1 && player.getInventory().countItem(Items.GLASS_BOTTLE) == 1,
                    "The lid pours one serving with the same NBT as Create emptying and returns one bottle. Result " + result
                            + ", tank " + tank.getFluid().writeToNBT(new CompoundTag()) + ", held " + bottle
                            + ", quality " + QualityUtils.getQuality(bottle) + ", empty bottles "
                            + player.getInventory().countItem(Items.GLASS_BOTTLE));

            var originalFluid = tank.getFluid().copy();
            var nearlyFull = originalFluid.copy();
            nearlyFull.setAmount(3800);
            tank.setFluid(nearlyFull);
            helper.assertTrue(useLid(helper, lidPos, player) == InteractionResult.FAIL
                            && tank.getFluidAmount() == 3800 && bottle.getCount() == 1,
                    "A whole serving must fit before the held item is consumed");

            tank.setFluid(new FluidStack(Fluids.WATER, 1000));
            helper.assertTrue(useLid(helper, lidPos, player) == InteractionResult.FAIL
                            && tank.getFluidAmount() == 1000 && tank.getFluid().getFluid() == Fluids.WATER && bottle.getCount() == 1,
                    "A different liquid keeps both the barrel and the held stack intact");

            tank.setFluid(FluidStack.EMPTY);
            barrel.getIngredient().setStackInSlot(0, new ItemStack(Items.SUGAR));
            helper.assertTrue(useLid(helper, lidPos, player) == InteractionResult.FAIL
                            && tank.isEmpty() && bottle.getCount() == 1,
                    "The native solid ingredient guard also applies to bottled inputs");
            barrel.getIngredient().setStackInSlot(0, ItemStack.EMPTY);

            var saved = barrel.saveWithoutMetadata();
            saved.putInt("brew_level", 1);
            saved.putBoolean("open", false);
            barrel.load(saved);
            helper.assertTrue(barrel.isBrewing() && !useLid(helper, lidPos, player).consumesAction()
                            && tank.isEmpty() && bottle.getCount() == 1
                            && player.getInventory().countItem(Items.GLASS_BOTTLE) == 1,
                    "A brewing barrel leaves the held container and the input tank intact");
        } finally {
            manager.replaceRecipes(original);
            player.getInventory().clearContent();
            player.getAbilities().instabuild = creative;
        }
        helper.succeed();
    }

    private static InteractionResult useLid(GameTestHelper helper, BlockPos pos, ServerPlayer player) {
        var level = helper.getLevel();
        return level.getBlockState(pos).use(level, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }
}
