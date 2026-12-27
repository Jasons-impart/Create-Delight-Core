package io.github.jasonsimpart.createdelightcore.data.lang;

import com.tterrag.registrate.providers.RegistrateLangProvider;
import com.tterrag.registrate.util.entry.FluidEntry;
import io.github.jasonsimpart.createdelightcore.CreateDelightCore;
import io.github.jasonsimpart.createdelightcore.registry.CDCreativeTabs;
import io.github.jasonsimpart.createdelightcore.registry.CDFluids;
import io.github.jasonsimpart.createdelightcore.registry.CDItems;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.data.LanguageProvider;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.function.Supplier;

public class EnglishLangHandler {
    private static void coin(RegistrateLangProvider provider, Supplier<Item> item, String name, String initial) {
        var id = item.get().getDescriptionId();
        // provider.add(id, name);
        provider.add(id + ".initial", initial);
        provider.add(id + ".plural", name);
    }
    private static void addVirtualFluid(RegistrateLangProvider provider, FluidEntry<?> fluid, String name) {
        var namespace = fluid.getId().getNamespace();
        var id = fluid.getId().getPath();
        if (id.startsWith("flowing_"))
            id = id.substring("flowing_".length());
        provider.add("fluid." + namespace + "." + id, name);
    }

    private static void addManualOverrides(RegistrateLangProvider provider) {
        replace(provider, "quality_type.quality_food.none", "Normal");
        replace(provider, "quality_type.quality_food.iron", "Iron");
        replace(provider, "quality_type.quality_food.gold", "Gold");
        replace(provider, "quality_type.quality_food.diamond", "Diamond");
        replace(provider, "tooltip.createdelightcore.tavern.quality", "Quality: %s");
        replace(provider, "tooltip.createdelightcore.tavern.brewing", "Brewing: %s remaining");
        replace(provider, "tooltip.createdelightcore.tavern.brewed", "Brewing complete");
        replace(provider, "tooltip.createdelightcore.tavern.aging", "Aging to %s: %s remaining");
        replace(provider, "tooltip.createdelightcore.tavern.aged", "Aging complete");
        replace(provider, "tooltip.createdelightcore.tavern.shaker_requires_iron", "Mixing requires an iron-quality or better base spirit");

        replace(provider, "block.createdelightcore.snowman_cooler", "Snow Golem Cooler");
        replace(provider, "block.createdelightcore.empty_snowman_cooler", "Empty Snow Golem Cooler");
        replace(provider, "item.createdelightcore.frozen_cake", "Frozen Cake");
        replace(provider, "item.createdelightcore.tool_ability_charm", "Shifting Bracer");
        replace(provider, "item.createdelightcore.frozen_cake_base", "Frozen Cake Base");
        replace(provider, "jei.createdelightcore.SnowmanCoolerFluid", "Snow Golem Cooler Fluid Coolants");
        replace(provider, "createdelightcore.cooler.idle", "Idle");
        replace(provider, "createdelightcore.cooler.fading", "Cooling");
        replace(provider, "createdelightcore.cooler.cooling", "Cooling");
        replace(provider, "createdelightcore.cooler.freezing", "Freezing");
        replace(provider, "createdelightcore.cooler.creative", "Unlimited cooling");
        replace(provider, "createdelightcore.cooler.remaining", "Remaining: %s s");
        replace(provider, "create.recipe.heat_requirement.cooled", "Needs cooling");
        replace(provider, "create.recipe.heat_requirement.frozen", "Needs freezing");

        replace(provider, "createdelightcore.config.disableDropReport", "Disable Dropped-item Reports");
        replace(provider, "createdelightcore.config.disableDropReport.tooltip", "Disable the dropped-item count report sent every 5 minutes. Does not remove or clear dropped items.");
        replace(provider, "createdelightcore.config.itemThreshold", "Dropped-item Report Threshold");
        replace(provider, "createdelightcore.config.itemThreshold.tooltip", "Report a dimension or chunk only when its dropped-item count exceeds this value. The counting mode is controlled by Count Dropped-item Entities.");
        replace(provider, "createdelightcore.config.ignoreStackCount", "Count Dropped-item Entities");
        replace(provider, "createdelightcore.config.ignoreStackCount.tooltip", "Count each dropped-item entity as 1 when enabled. Otherwise, count the number of items in its stack.");
        replace(provider, "createdelightcore.config.moneyChain", "Currency Chain");
        replace(provider, "createdelightcore.config.moneyChain.tooltip", "Lightman's Currency chain identifier used for amount conversion and teleport charges. Defaults to main.");
        replace(provider, "createdelightcore.config.useMoneyTeleport", "Pay for Teleportation with Currency");
        replace(provider, "createdelightcore.config.useMoneyTeleport.tooltip", "Replace Waystones experience-level costs with currency. Disable to use its original payment method.");
        replace(provider, "createdelightcore.config.teleportCost", "Base Coins per Teleport XP Level");
        replace(provider, "createdelightcore.config.teleportCost.tooltip", "Multiply this value by the original Waystones experience-level cost. Pay the result in base coins from the selected currency chain.");
        replace(provider, "createdelightcore.config.lunaSoilBoostChance", "Lunar Soil Growth Boost Chance");
        replace(provider, "createdelightcore.config.lunaSoilBoostChance.tooltip", "Chance for lunar soil or lunar farmland to boost crops when fully hydrated. Ranges from 0 to 1; set to 0 to disable.");
        replace(provider, "createdelightcore.config.logMoreModTetraIndependentDamageMultipliers", "Log MMT Independent Damage Multipliers");
        replace(provider, "createdelightcore.config.logMoreModTetraIndependentDamageMultipliers.tooltip", "Log independent damage multipliers for debugging when More Mod Tetra reports at least one.");
        replace(provider, "createdelightcore.config.enableAdditiveMulticrit", "Use Additive Multicrit");
        replace(provider, "createdelightcore.config.enableAdditiveMulticrit.tooltip", "Use the additive multicrit damage formula when Apothic Attributes is installed. Disable to keep its original formula.");
        replace(provider, "createdelightcore.config.echoingStrikesUseOriginalDamage", "Echoing Strikes Uses Initial Damage");
        replace(provider, "createdelightcore.config.echoingStrikesUseOriginalDamage.tooltip", "Calculate Echoing Strikes from the initial damage of the hit to avoid applying damage multipliers more than once.");
        replace(provider, "createdelightcore.config.surfaceDepthLimit", "Cave Generation Depth below Surface");
        replace(provider, "createdelightcore.config.surfaceDepthLimit.tooltip", "Restrict noise caves and carving within this many blocks below the Overworld surface. Set to 0 to remove the limit. Only affects newly generated chunks.");
        replace(provider, "createdelightcore.config.beltGrinderBlockedSandpaperRecipes", "Blocked Belt Grinder Polishing Recipes");
        replace(provider, "createdelightcore.config.beltGrinderBlockedSandpaperRecipes.tooltip", "Prevent the Belt Grinder from processing the listed sandpaper polishing recipes. Use full recipe IDs, such as createdelight:sandpaper_polishing/rose_quartz.");
        replace(provider, "createdelightcore.config.enableOpenEndedPipeLavaDrainFix", "Safe Open-ended Pipe Lava Draining");
        replace(provider, "createdelightcore.config.enableOpenEndedPipeLavaDrainFix.tooltip", "Safely drain lavalogged source blocks, such as Quark grates, with Create open-ended pipes. Disable to use Create's original draining behavior.");
        replace(provider, "createdelightcore.config.enableSponsorTitles", "Enable Sponsor Titles, Medals and List Sync");
        replace(provider, "createdelightcore.config.enableSponsorTitles.tooltip", "Enable sponsor titles, medals, and background synchronization of the built-in or remote sponsor list.");
        replace(provider, "createdelightcore.config.showDifficultyHud", "Show Difficulty HUD");
        replace(provider, "createdelightcore.config.showDifficultyHud.tooltip", "Show the difficulty name and progress bar on the left side of the screen. Takes effect immediately after saving and does not change difficulty.");
        replace(provider, "block.createdelightcore.sprinkler", "Sprinkler");
        replace(provider, "block.createdelightcore.smart_humidity_regulator", "Smart Humidity Regulator");
        replace(provider, "createdelightcore.humidity.regulator.target", "Target humidity");
        replace(provider, "createdelightcore.humidity.regulator.humidity", "Humidity");
        replace(provider, "block.createdelightcore.smart_humidity_regulator.tooltip.summary", "Sets humidity in a _9 x 9 x 9_ area centered on the device. Overlapping devices use the _highest target humidity_.");
        replace(provider, "block.createdelightcore.smart_humidity_regulator.tooltip.condition1", "When powered and supplied with water");
        replace(provider, "block.createdelightcore.smart_humidity_regulator.tooltip.behaviour1", "Requires an absolute speed _at least 16 RPM_. Connect gears from the sides and supply water from above. Holds _1000 mB_ and consumes _5 mB per tick_ while working. Each device operates independently.");
        replace(provider, "block.createdelightcore.smart_humidity_regulator.tooltip.condition2", "When right-clicking the bottom center");
        replace(provider, "block.createdelightcore.smart_humidity_regulator.tooltip.behaviour2", "Opens the humidity setting bar. Select the desired humidity level.");
        replace(provider, "createdelightcore.humidity.level.arid", "Arid");
        replace(provider, "createdelightcore.humidity.level.dry", "Dry");
        replace(provider, "createdelightcore.humidity.level.average", "Average");
        replace(provider, "createdelightcore.humidity.level.moist", "Moist");
        replace(provider, "createdelightcore.humidity.level.humid", "Humid");
        replace(provider, "block.createdelightcore.dryer", "Dehumidifier");
        replace(provider, "createdelightcore.humidity.sprinkler", "Consumes 500 mB water per 100 ticks to raise humidity by 1; capacity: 1000 mB.");
        replace(provider, "createdelightcore.humidity.sprinkler_range", "Affects a radius of 4 around the first non-air block within 10 blocks below.");
        replace(provider, "createdelightcore.humidity.dryer", "Connect power above or below. Reduces humidity by 1 at an absolute speed at least 16 RPM.");
        replace(provider, "createdelightcore.humidity.dryer_range", "Affects a radius of 4 around the machine; stress impact: 1.");
        replace(provider, "itemGroup.createdelightcore.coin", "Coins & Items");
        replace(provider, "item.createdelightcore.iron_coin", "§7Iron Coin");
        replace(provider, "item.createdelightcore.iron_coin.plural", "§7Iron Coins");
        replace(provider, "item.createdelightcore.copper_coin", "§eCopper Coin");
        replace(provider, "item.createdelightcore.copper_coin.plural", "§eCopper Coins");
        replace(provider, "item.createdelightcore.gold_coin", "§6Gold Coin");
        replace(provider, "item.createdelightcore.gold_coin.plural", "§6Gold Coins");
        replace(provider, "item.createdelightcore.emerald_coin", "§2Emerald Coin");
        replace(provider, "item.createdelightcore.emerald_coin.plural", "§2Emerald Coins");
        replace(provider, "item.createdelightcore.netherite_coin", "§5Netherite Coin");
        replace(provider, "item.createdelightcore.netherite_coin.plural", "§5Netherite Coins");
        replace(provider, "block.createdelightcore.order_requester", "Order Requester");
        replace(provider, "block.createdelightcore.order_board", "Order Notice Board");
        replace(provider, "block.createdelightcore.life_matter_injector", "Life Matter Injector");
        replace(provider, "createdelightcore.life_matter_injector.powered", "Disabled");
        replace(provider, "createdelightcore.life_matter_injector.ready", "Ready");
        replace(provider, "createdelightcore.life_matter_injector.docking.none", "Not aligned");
        replace(provider, "createdelightcore.life_matter_injector.docking.ready", "Aligned (%s/%s)");
        replace(provider, "createdelightcore.life_matter_injector.docking.full", "Controller full (%s/%s)");
        replace(provider, "createdelightcore.life_matter_injector.status", "Input: %s | Last injected: %s | Facing: %s | Docking: %s | %s");
        replace(provider, "createdelightcore.direction.down", "Down");
        replace(provider, "createdelightcore.direction.up", "Up");
        replace(provider, "createdelightcore.direction.north", "North");
        replace(provider, "createdelightcore.direction.south", "South");
        replace(provider, "createdelightcore.direction.west", "West");
        replace(provider, "createdelightcore.direction.east", "East");
        replace(provider, "block.createdelightcore.quality_harvest_controller", "Quality Harvest Controller");
        replace(provider, "createdelightcore.quality_harvest_controller.no_calibrator", "No calibrator");
        replace(provider, "createdelightcore.quality_harvest_controller.status", "Life Matter: %s/%s | %s");
        replace(provider, "createdelightcore.tooltip.coolerState", "Cooler State:");
        replace(provider, "createdelightcore.tooltip.burnerState", "Burner State:");
        replace(provider, "createdelightcore.tooltip.leftTime", "Remaining Time:");
        replace(provider, "createdelightcore.tooltip.seconds", "s");
        replace(provider, "createdelightcore.gui.address", "Address");
        replace(provider, "createdelightcore.gui.candidates", "Candidates");
        replace(provider, "createdelightcore.gui.estimate", "Expected: %s");
        replace(provider, "createdelightcore.gui.expected_reward", "Expected Reward: %s");
        replace(provider, "createdelightcore.gui.reward_score", "Reward Score: %s");
        replace(provider, "createdelightcore.gui.estimate.incomplete", "Incomplete");
        replace(provider, "createdelightcore.gui.estimate.normal", "Normal");
        replace(provider, "createdelightcore.gui.estimate.good", "Good");
        replace(provider, "createdelightcore.gui.estimate.excellent", "Excellent");
        replace(provider, "createdelightcore.gui.estimate.great", "Great");
        replace(provider, "createdelightcore.gui.estimate.great_overflow", "%s %s");
        replace(provider, "createdelightcore.gui.full", "Full");
        replace(provider, "createdelightcore.gui.missing", "Missing");
        replace(provider, "createdelightcore.gui.mode_fixed", "Count");
        replace(provider, "createdelightcore.gui.mode_ratio", "Mix");
        replace(provider, "createdelightcore.gui.order", "Order");
        replace(provider, "createdelightcore.gui.partial", "Partial");
        replace(provider, "createdelightcore.gui.planned_count", "Use %s");
        replace(provider, "createdelightcore.gui.shortage_count", "Need %s");
        replace(provider, "createdelightcore.gui.summary_total", "Total");
        replace(provider, "createdelightcore.gui.ratio_parts_short", "%s pt");
        replace(provider, "createdelightcore.gui.quantity_hint", "Click to adjust quantity. Hold Shift for 16.");
        replace(provider, "createdelightcore.gui.weight_hint", "Click to adjust parts. Hold Shift for 16.");
        replace(provider, "createdelightcore.gui.refresh", "Refresh");
        replace(provider, "createdelightcore.gui.save", "Save");
        replace(provider, "createdelightcore.gui.select_candidates", "Select candidates");
        replace(provider, "createdelightcore.gui.send", "Send");
        replace(provider, "createdelightcore.gui.help.select", "Left-click a candidate to select up to one stack.");
        replace(provider, "createdelightcore.gui.help.multi", "Select more candidates from the same entry to mix items.");
        replace(provider, "createdelightcore.gui.help.quantity", "Use - / + to adjust selected quantities.");
        replace(provider, "createdelightcore.gui.help.cancel", "Right-click a candidate to cancel it.");
        replace(provider, "createdelightcore.gui.help.ratio_select", "Left-click to add a candidate; right-click to remove it.");
        replace(provider, "createdelightcore.gui.help.ratio_weight", "Use - / + to adjust parts; more parts means more of this order goes to that item.");
        replace(provider, "createdelightcore.gui.help.ratio_planned", "Each Use X label shows how many items this order will consume.");
        replace(provider, "createdelightcore.gui.help.ratio_shortage", "Red rows mean stock is short; Need X is how many more items are required.");
        replace(provider, "createdelightcore.gui.help.ratio_missing", "Missing candidates stay saved and work again after restocking.");
        replace(provider, "createdelightcore.gui.help.score", "Higher reward score means more reward bundles and coins when the order is completed.");
        replace(provider, "createdelightcore.gui.help.redstone", "Give the machine a redstone pulse to send the saved request.");
        replace(provider, "createdelightcore.order_request.no_selection", "Select at least one candidate item");
        replace(provider, "createdelightcore.order_request.saved", "Order request saved");
        replace(provider, "createdelightcore.order_request.sent", "Order request sent");
        replace(provider, "createdelightcore.order_request.not_enough_items", "Not enough matching items in the linked network");
        replace(provider, "createdelightcore.order_request.failed", "Order request failed: check the link, address, and package network");
        replace(provider, "createdelightcore.order_board.accept", "Take Draft");
        replace(provider, "createdelightcore.order_board.loading", "Loading today's commissions...");
        replace(provider, "createdelightcore.order_board.kind.adapted", "Adapted");
        replace(provider, "createdelightcore.order_board.kind.expansion", "Expansion");
        replace(provider, "createdelightcore.order_board.kind.opportunity", "Opportunity");
        replace(provider, "createdelightcore.order_board.grade", "Grade %s · %s");
        replace(provider, "createdelightcore.order_board.total", "Amount %s-%s");
        replace(provider, "createdelightcore.order_board.required", "Includes: %s");
        replace(provider, "createdelightcore.order_board.stock", "In storage %s (%s%%)");
        replace(provider, "createdelightcore.order_board.market", "Extra coins ×%s");
        replace(provider, "createdelightcore.order_board.reroll", "Reroll (%s)");
        replace(provider, "createdelightcore.order_board.refresh_in", "Refresh in %s");
        replace(provider, "createdelightcore.order_board.accepted_wait", "Claimed today · refresh in %s");
        replace(provider, "createdelightcore.order_board.hint", "Choose one of today's three drafts");
        replace(provider, "createdelightcore.order_board.already_accepted", "You already claimed a notice-board order today");
        replace(provider, "createdelightcore.order_board.invalid_candidate", "This draft is no longer available");
        replace(provider, "createdelightcore.order_board.candidates_refreshed", "Today's orders have been updated");
        replace(provider, "createdelightcore.order_board.missing_draft_item", "The unopened order item is unavailable");
        replace(provider, "createdelightcore.order_board.accepted", "Order draft claimed");
        replace(provider, "createdelightcore.order_board.rerolled", "Paid %s and generated new candidates");
        replace(provider, "createdelightcore.order_board.reroll_insufficient", "Not enough money; rerolling costs %s");
        replace(provider, "createdelightcore.order_board.reroll_after_accept", "Today's candidates cannot be rerolled after claiming a draft");
        replace(provider, "createdelightcore.order_board.reroll_unavailable", "No replacement candidates are available; no money was charged");
        replace(provider, "createdelightcore.supply_commission.submit", "Confirm");
        replace(provider, "createdelightcore.supply_commission.cancel", "Cancel Selected");
        replace(provider, "createdelightcore.supply_commission.vouchers", "Guild Vouchers");
        replace(provider, "createdelightcore.supply_commission.output", "Delivery Package");
        replace(provider, "createdelightcore.supply_commission.no_unlocked_catalog", "No commissionable items have been discovered");
        replace(provider, "createdelightcore.supply_commission.catalog_position", "Available catalog %s/%s");
        replace(provider, "createdelightcore.supply_commission.preview_batch_simple", "%s items per batch");
        replace(provider, "createdelightcore.supply_commission.preview_cost", "Cost %s vouchers + %s");
        replace(provider, "createdelightcore.supply_commission.preview_time", "Lead time %s");
        replace(provider, "createdelightcore.supply_commission.queue_header", "Queue · Ready %s");
        replace(provider, "createdelightcore.supply_commission.queue_page", "%s/%s");
        replace(provider, "createdelightcore.supply_commission.queue_empty", "No active commissions");
        replace(provider, "createdelightcore.supply_commission.queue_remaining", "%s remaining");
        replace(provider, "createdelightcore.supply_commission.queue_owner", "%s · %s");
        replace(provider, "createdelightcore.supply_commission.break_active", "Finish active commissions and collect delivery packages first");
        replace(provider, "createdelightcore.supply_commission.completed_waiting", "%s x%s finished production and is waiting for output at %s");
        replace(provider, "createdelightcore.supply_commission.arrived", "%s x%s has arrived at the commission table at %s");
        replace(provider, "createdelightcore.supply_commission.output_reserved", "This delivery package belongs to %s");
        replace(provider, "createdelightcore.supply_commission.submit.success", "Supply commission confirmed");
        replace(provider, "createdelightcore.supply_commission.submit.catalog_missing", "There is no valid supply target");
        replace(provider, "createdelightcore.supply_commission.submit.item_not_discovered", "Obtain this item once before commissioning it");
        replace(provider, "createdelightcore.supply_commission.item_discovered", "Supply commission unlocked: %s");
        replace(provider, "createdelightcore.supply_commission.items_discovered", "%s supply commissions unlocked");
        replace(provider, "createdelightcore.supply_commission.submit.vouchers_missing", "The table does not contain enough guild vouchers");
        replace(provider, "createdelightcore.supply_commission.submit.money_missing", "Your LC wallet balance is too low");
        replace(provider, "createdelightcore.supply_commission.submit.payment_failed", "Payment failed; no commission was created");
        replace(provider, "createdelightcore.supply_commission.cancel.full_refund", "Canceled during the grace period: all money and vouchers refunded");
        replace(provider, "createdelightcore.supply_commission.cancel.partial_refund", "Canceled: 50% money refunded; vouchers were not refunded");
        replace(provider, "createdelightcore.supply_commission.cancel.not_owner", "Only the commissioning player may cancel this entry");
        replace(provider, "createdelightcore.supply_commission.cancel.already_complete", "Supply is complete; collect the output package");
        replace(provider, "createdelightcore.supply_commission.cancel.not_found", "That commission no longer exists");
    }


    public static void init(RegistrateLangProvider provider) {
        provider.add(CDCreativeTabs.MISC.get(), "Create Delight | Misc");
        provider.add(CDCreativeTabs.COIN.get(), "Create Delight | Coin");
        provider.add(CDCreativeTabs.FLUID.get(), "Create Delight | Fluid");
        provider.add(CDCreativeTabs.FOOD.get(), "Create Delight | Food");
        provider.add("curios.identifier.tool_ability", "Tool Ability");
        provider.add("key.createdelightcore.bracer_off", "Disable bracer mode");
        provider.add("createdelightcore.bracer.details", "Shift: installed tools · Alt: missing tools");
        provider.add("createdelightcore.bracer.name.create", "Wrench (Create)");
        provider.add("createdelightcore.bracer.name.refurbished_furniture", "Wrench (CFMR Furniture)");
        provider.add("createdelightcore.bracer.vanilla", "Compass (Minecraft)");
        provider.add("createdelightcore.bracer.installed", "Installed tools");
        provider.add("createdelightcore.bracer.missing", "Missing tools");
        provider.add("createdelightcore.bracer.none", "None");
        provider.add("createdelightcore.bracer.wrenches", "Wrenches");
        provider.add("createdelightcore.bracer.use.vanilla", "Point to spawn or a lodestone");
        provider.add("createdelightcore.bracer.use.nature", "Find biomes via GUI");
        provider.add("createdelightcore.bracer.use.explorer", "Find structures via GUI");
        provider.add("createdelightcore.bracer.use.ae2_meteorite", "Locate meteorites");
        provider.add("createdelightcore.bracer.use.bumblezone_honey", "Bind a hive or locate a Cell Maze in the Bumblezone");
        provider.add("createdelightcore.bracer.use.create", "Rotate or remove Create/ME devices");
        provider.add("createdelightcore.bracer.use.refurbished_furniture", "Connect or disconnect furniture circuits");
        provider.add("createdelightcore.bracer.off", "Bracer disabled");
        provider.add("key.createdelightcore.bracer", "Select bracer mode");
        provider.add("key.createdelightcore.suspend", "Suspend bracer");
        provider.add("createdelightcore.bracer.wrench", "Wrench (automatic)");
        provider.add("createdelightcore.bracer.compass", "Compass");
        provider.add("createdelightcore.bracer.title", "Bracer mode");
        provider.add("createdelightcore.bracer.disable", "Off");
        provider.add("createdelightcore.bracer.settings", "HUD");
        provider.add("createdelightcore.bracer.master", "All HUD");
        provider.add("createdelightcore.bracer.back", "Back");
        provider.add("createdelightcore.bracer.count", "Installed tools: %s");
        provider.add("key.categories.createdelightcore", "Create Delight");
        provider.add("createdelightcore.trade.price_min", "Min");
        provider.add("createdelightcore.trade.price_max", "Max");
        // Registrate already supplies the module and supply table names.
        replace(provider, CDItems.SPONSOR_MEDAL.get().getDescriptionId(), "§dJSI Sponsor Medal");
        provider.add("item.createdelightcore.sponsor_medal.desc", "Thank you for supporting the JSI Team");
        provider.add("item.createdelightcore.configuration_module.tooltip.mode", "Current form: %s");
        provider.add("item.createdelightcore.configuration_module.tooltip.unselected", "Current form: unselected");
        provider.add("item.createdelightcore.configuration_module.tooltip.target", "Target ID: %s");
        provider.add("item.createdelightcore.configuration_module.tooltip.charge", "Configuration charge: %s / %s");
        provider.add("item.createdelightcore.configuration_module.tooltip.cost", "Placement cost: %s charge");
        provider.add("item.createdelightcore.configuration_module.tooltip.control", "Hold %s to open the configuration wheel");
        provider.add("item.createdelightcore.configuration_module.tooltip.auto_refill", "Automatically consumes refill components when charge is insufficient");
        provider.add("item.createdelightcore.configuration_module.message.mode", "Selected: %s");
        provider.add("item.createdelightcore.configuration_module.message.auto_refill", "Refilled %s time(s) and restored %s charge");
        provider.add("item.createdelightcore.configuration_module.error.no_modes", "No configuration forms are available");
        provider.add("item.createdelightcore.configuration_module.error.invalid_target", "The selected form cannot be placed");
        provider.add("item.createdelightcore.configuration_module.error.invalid_mode", "The selected form is no longer available");
        provider.add("item.createdelightcore.configuration_module.error.no_charge", "Not enough charge or refill components");
        provider.add("menu.createdelightcore.configuration_module.title", "Select Configuration");
        provider.add("menu.createdelightcore.configuration_module.release_to_select", "Release %s to select a form");

        coin(provider, CDItems.IRON, "Iron Coin", "Iron");
        coin(provider, CDItems.COPPER, "Copper Coin", "Copper");
        coin(provider, CDItems.GOLD, "Gold Coin", "Gold");
        coin(provider, CDItems.EMERALD, "Emerald Coin", "Emerald");
        coin(provider, CDItems.NETHERITE, "Netherite Coin", "Netherite");
        provider.add("death.attack." + CreateDelightCore.MODID + ".molten_metal", "%1$s became a part of the molten metal");
        provider.add("death.attack." + CreateDelightCore.MODID + ".molten_metal.player", "%2$s thought that %1$s was a piece of unmelted metal");
        provider.add("death.attack." + CreateDelightCore.MODID + ".ice_cream", "%1$s was frozen into a popsicle because of eating too much ice cream");
        provider.add("death.attack." + CreateDelightCore.MODID + ".ice_cream.player", "%1$s was frozen into a popsicle because of eating too much ice cream");
        provider.add("death.attack." + CreateDelightCore.MODID + ".radiation", "%1$s rotted away from radiation exposure");
        provider.add("death.attack." + CreateDelightCore.MODID + ".radiation.player", "%1$s rotted away from radiation exposure");


        //milkshake
        addVirtualFluid(provider, CDFluids.APPLE, "Apple Milkshake");
        addVirtualFluid(provider, CDFluids.GLOW_BERRY, "Glow Berry Milkshake");
        addVirtualFluid(provider, CDFluids.CARROT, "Carrot Milkshake");
        addVirtualFluid(provider, CDFluids.BEETROOT, "Beetroot Milkshake");
        addVirtualFluid(provider, CDFluids.ENCHANTED_FRUIT, "Enchanted fruit Milkshake");
        addVirtualFluid(provider, CDFluids.LUCUMA, "Lucuma Milkshake");
        addVirtualFluid(provider, CDFluids.PINK_DRAGON_FRUIT, "Pink Dragon fruit Milkshake");
        //syrup
        addVirtualFluid(provider, CDFluids.BASE_SYRUP, "Base Syrup");
        addVirtualFluid(provider, CDFluids.STRAWBERRY_SYRUP, "Strawberry Syrup");
        addVirtualFluid(provider, CDFluids.VANILLA_SYRUP, "Vanilla Syrup");
        addVirtualFluid(provider, CDFluids.MINT_SYRUP, "Mint Syrup");
        addVirtualFluid(provider, CDFluids.BANANA_SYRUP, "Banana Syrup");
        addVirtualFluid(provider, CDFluids.COCONUT_SYRUP, "Coconut Syrup");
        //Fruit Delight jelly/jello
        addVirtualFluid(provider, CDFluids.LUSH_CONFITURE_JELLY, "Lush Confiture Jelly");
        addVirtualFluid(provider, CDFluids.LUSH_CONFITURE_JELLO, "Melted Lush Confiture Jello");
        addVirtualFluid(provider, CDFluids.GENETIC_CULTURE, "Genetic Culture");
        //jei
        provider.add("jei." + CreateDelightCore.MODID + ".arcane_anvil.scroll", "Scroll Upgrade");
        provider.add("jei." + CreateDelightCore.MODID + ".arcane_anvil.imbue", "Spell Imbuement");
        provider.add("jei." + CreateDelightCore.MODID + ".arcane_anvil.orb", "Equipment Upgrade");
        provider.add("jei." + CreateDelightCore.MODID + ".arcane_anvil.ring", "Affinity Ring Attunement");
        provider.add("jei." + CreateDelightCore.MODID + ".arcane_anvil.imbue_hint", "Place imbueable equipment on the left and a spell scroll on the right.");
        provider.add("jei." + CreateDelightCore.MODID + ".arcane_anvil.ring_hint", "Attune an Affinity Ring with the corresponding spell scroll.");
        provider.add("jei." + CreateDelightCore.MODID + ".anvil.repair", "Repair");
        provider.add("jei." + CreateDelightCore.MODID + ".anvil.self", "Combine Matching Items");
        provider.add("jei." + CreateDelightCore.MODID + ".anvil.tome", "Ancient Tome Upgrades");
        provider.add("jei." + CreateDelightCore.MODID + ".anvil.detail", "Shift + Left Click to view this recipe");
        provider.add("jei." + CreateDelightCore.MODID + ".anvil.planks", "Planks");
        provider.add("jei." + CreateDelightCore.MODID + ".anvil.stone", "Stone Tool Materials");
        provider.add("jei." + CreateDelightCore.MODID + ".BlazeBurnerFluid", "Blaze Burner Fluid Recipe");
        provider.add("jei." + CreateDelightCore.MODID + ".amountConsume", "Consumes %smB");
        provider.add("jei." + CreateDelightCore.MODID + ".amountConsumeCool", "Consumes %smB");
        provider.add("jei." + CreateDelightCore.MODID + ".phantomComposting", "Phantom Composting");
        provider.add("jei." + CreateDelightCore.MODID + ".phantomComposting.dimension", "Transforms in outer planet dimensions");
        provider.add("jei." + CreateDelightCore.MODID + ".phantomComposting.light", "Sky light increases the transformation chance");
        provider.add("jei." + CreateDelightCore.MODID + ".phantomComposting.fluid", "Nearby Ectoplasm source blocks increase the transformation chance");
        provider.add("jei." + CreateDelightCore.MODID + ".phantomComposting.accelerators", "Nearby activator blocks increase the transformation chance");
        //tooltip
        provider.add("tooltip." + CreateDelightCore.MODID + ".holdShiftToSeeHeat", "§r§8Hold [§r§7Shift§r§8] to view Blaze heating information§r");
        provider.add("tooltip." + CreateDelightCore.MODID + ".holdShiftHeat", "§r§8Hold [§r§rShift§r§8] to view Blaze heating information§r");
        provider.add("tooltip." + CreateDelightCore.MODID + ".amountConsume", "§8Fuel Consume: ");
        provider.add("tooltip." + CreateDelightCore.MODID + ".burnTime", "§8Burn Time: ");
        provider.add("tooltip." + CreateDelightCore.MODID + ".heatType", "§8Heating Type: ");
        provider.add("tooltip." + CreateDelightCore.MODID + ".superHeat", "Super Heating");
        provider.add("tooltip." + CreateDelightCore.MODID + ".Heat", "Heating");
        provider.add("tooltip." + CreateDelightCore.MODID + ".holdControlToSeeCool", "§r§8Hold [§r§7Ctrl§r§8] to view Snow Golem cooling information§r");
        provider.add("tooltip." + CreateDelightCore.MODID + ".holdControlCool", "§r§8Hold [§r§rCtrl§r§8] to view Snow Golem cooling information§r");
        provider.add("tooltip." + CreateDelightCore.MODID + ".coolTime", "§8Cooling Time: ");
        provider.add("tooltip." + CreateDelightCore.MODID + ".coolType", "§8Cooling Type: ");
        provider.add("tooltip." + CreateDelightCore.MODID + ".Frozen", "Frozen");
        provider.add("tooltip." + CreateDelightCore.MODID + ".Cooled", "Cooled");
        //jade
        provider.add("config.jade.plugin_balm.jade", "Jade");
        //waystone
        provider.add("gui." + CreateDelightCore.MODID + ".need", "Need ");
        provider.add("gui." + CreateDelightCore.MODID + ".free", "Free");
        //tooltip
        provider.add("tooltip." + CreateDelightCore.MODID + ".jelly_block", "Sticky, but not connecting to other sticky blocks.");
        provider.add("tooltip." + CreateDelightCore.MODID + ".jello_block", "Slippery. Sticks to sticky blocks and same jello/jelly blocks.");
        addManualOverrides(provider);
    }

    private static void replace(RegistrateLangProvider provider, String key, String value) {
        try {
            Field field = LanguageProvider.class.getDeclaredField("data");
            field.setAccessible(true);
            // noinspection unchecked
            Map<String, String> map = (Map<String, String>) field.get(provider);
            map.put(key, value);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            throw new RuntimeException("Error replacing entry in datagen.", e);
        }
    }
}
