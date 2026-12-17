# Quality Food 品质机制

CDC 在多种加工机器上补齐或纠正 Quality Food 的品质写入。本页记录当前规则和注意事项；仓储转换的逐路径调查见 [食物存储转换品质修复](../../doc/food-quality-storage-fix.md)，铜工作盆流体品质见 [兼容补丁台账](compatibility-patches.md) 与 [铜工作盆产出流体品质修复](../../doc/copper-basin-fluid-quality-fix.md)。作物收割与生命质校准器走 `QualityFoodMixin`、`QualityHarvestAutomationContext`，不在本页展开。

## 必须记住的 API 行为

Quality Food 的 `QualityUtils.applyQuality(ItemStack, Quality)` 实际调用三参数重载，默认 `canUpgrade = false`：

- 目标品质无效（包括 `Quality.NONE`）或物品不是有效食物时，直接返回，不会“写成无品质”。
- 默认模式下，只要产物**已经带有品质**，就不会改写。
- 即使传入 `canUpgrade = true`，也不会把更高品质降到更低品质。

因此：要覆盖上游已经写上的品质，或把金星降回铁星、把有星清成无星，必须先去掉产物上的 `quality_food` 标签（`ItemStack.removeTagKey` 或删除 `QualityUtils.QUALITY_TAG`），再调用 `applyQuality`。`Quality.NONE` 在清标签后不要再调用 `applyQuality`，清掉即为无星。

配方的 `getResultItem` 和 Create 的 `RecipeApplier.applyRecipeOn` 可能返回或改写**共享结果模板**。必须先 `copy()`，禁止直接对模板 `setCount` 或写品质，否则上一份金星会串到下一份铁星或无星。

在物品流体能力自身的 `getFluid/getFluidInTank` 内，不要调用 QFF 的 `applyEmptyingQuality`：该 helper 会再次读取物品的流体能力，导致递归溢出。此处直接用 `QualityUtils.getQuality(container)` 与 QFF `withQuality(fluid, quality)`；未满大酒瓶的 `SakeFluid` 已含品质，保留其原值。

妖归使用的 L2Library 2.4.25 `BaseTank.fill(stack, EXECUTE)` 会 `shrink` 调用者传入的流体；测试或后续计算需要传副本，或在入罐后用 `getFluidInTank(0).copy()` 获取实际批次，不能继续把已耗空的变量当原料。

妖归 2.7.0 发酵桶每格限放 1 件物品。带流体的 `SimpleFermentationRecipe` 对 `results` 每一项只调用一次 `addItem`，忽略剩余堆叠。构造多件产物时按原生 `nattou` 配方逐件列出。混合发酵 GameTest 用 4 个单件结果验证 4 根胡萝卜与 1000 mB 蜜酒共用品质，单个 `count=4` 的结果在原生结算时只会入槽 1 根。

Quality Food 的 `RecipeApplierMixin` 会在 `applyRecipeOn` 之后对每个结果调用 `applyQuality(result, List.of(input), player)`。这条路径会按原料品质权重再随机掷一次铁/金/钻石（各档独立判定，后面掷中的会盖住前面的），并且改的是共享模板。

CDC 的 `QualityFoodMixin.applyQualityFromIngredientsMixin` 会拦截上述掷骰入口：任一有效原料没有有效品质时，清掉产物品质并取消掷骰；全部有效原料都已有品质时则放行上游掷骰，所以铁星原料有机会出金星。

## 即时效果与品质

QF 2.4.3 的 `FoodUtils.modifyEffect` 在品质调整后统一丢弃 `duration <= 0` 的效果。`quality_food.FoodEffectQualityMixin` 将即时效果的时长检查阈值改为 -1，保留零时长即时效果。QF 仍检查非即时效果的正时长、负等级、品质有效性和黑名单。补丁只在 QF 存在时加载。

佳丽私酿的瞬间治疗、教父的至高点、螺丝起子的倒立、幽匿特调的尖啸攻击和招牌鸡尾酒继承的零时长即时效果均经过这个入口。招牌鸡尾酒原生以整秒保存药水时长，不足一秒的非即时效果仍会遵守正时长校验。对应回归使用真实酒效映射，覆盖四档品质、签名鸡尾酒 NBT、实际瞬间治疗，以及持续效果和有害效果的 QF 规则。升级 QF 后的复核条件见[兼容补丁台账](compatibility-patches.md)。

`FoodEffectQualityMixin` 拦截 `FoodUtils.handleFoodProperties` 第一次 `List.forEach`，按饮品 ID 与效果 ID 匹配 17 款饮品的 20 组主效果。全部匹配项按当前 QF 正面效果配置计算时长和概率，并按原顺序写入 `FoodProperties.Builder`。时长取整数 tick，概率范围为 `[0, 1]`。未命中和黑名单条目交回原处理器，物品附加效果、零时长瞬发处理和 CDC 独立醉酒沿用各自的计算路径。

- 13 组主效果同时缩放时长与等级，包括凋零糟粕的虚弱、缓慢、凋零。普通／铁／金／钻石按整合包配置将时长乘以 1／1.5／1.5／3，并增加 0／0／1／2 级。
- 7 组主效果命中 `CREATEDELIGHTCORE_DURATION_ONLY_EFFECTS`，按相同倍率缩放时长，保持原等级。覆盖森罗果酿的 `astringent`、`sliding`、`rage_aura`、`glowing`，以及绝对伏特加的反转重力、闪光果浆的发光和凋零糟粕的失明。
- 同一集合包含原版、森罗酒馆、世界名酒、SMC 和甜果乐事的 25 个效果 ID。`modifyEffect` 的有益分支命中集合时将品质等级增量置零，任意食物和饮品都使用 QF 的正面时长与概率配置。普通有害效果由 QF 缩减，凋零糟粕的失明按上面的主效果规则处理。
- 长岛冰茶沿用原生传送。宿命之海 I 级施加 300 tick 饥饿 I，II 级施加 300 tick 生命恢复 II，III 级及以上再加 600 tick 伤害吸收 II。螺丝起子的倒立以饮用者碰撞箱为基准，I 级向外扩展 16 格，每高一级多扩展 8 格。即时饮用与效果 tick 共用同一范围计算。
- 教父的至高点使用 `MOTION_BLOCKING` 高度图传送至当前位置正上方的最高地表。I 级施加 600 tick 饥饿 I，II 级施加 300 tick 缓降和生命恢复 I，III 级及以上施加 300 tick 缓降和生命恢复 II，再加 600 tick 伤害吸收 I。
- 幽匿特调的尖啸攻击向视线方向发射音波。I 级伤害为饮用者当前生命值的 1.2 倍，每高一级增加 0.3 倍。至高点与尖啸攻击的即时饮用和效果 tick 共用同一等级规则。

## 酒类物品提示

`AlcoholDrinks.registerQualityBonus` 在 `registerDrink` 后登记基础时长（tick）、从 0 开始的等级和 `durationOnly`。消费与提示共用 `FoodUtils.modifyEffect` 的计算结果，JEED 在服务端与客户端共用 `tooltipEffectSources()`。仅展示上游已施加的效果仍用 `registerTooltipEffect`。

烈焰麦酒的原生 `DrinkableItem.drinkAction` 会直接施加急迫 III，后加低等级急迫无法降级。启用品质增益且可生成效果时，`FireAleEffectMixin` 跳过该酒的原生回调，`AlcoholConsumptionMixin` 在扣除物品前读取品质并在消费后施加醉酒及增益。抗火和可选的岩浆行走仅延长时长，急迫同时提升等级。酒杯返还独立于这条效果路径。

森罗瓶酒、森罗果酿、沿用森罗瓶型的世界名酒和醋的文字提示显示 QF 品质，并在有颜色定义时显示颜色。`TavernQuality.tooltipEffects` 为这些 `DrinkBlockItem` 复用饮用效果，`AlcoholTooltips` 按 QF 客户端选项添加 `EffectComponent`，由 QF 显示效果图标和概率。世界名酒瓶优先使用附属模组的颜色名称和 RGB，其他瓶装饮品使用森罗原生颜色标签。

`CocktailBlockItem` 及其子类显示 QF 品质，并通过 `PotionUtils.addPotionTooltip` 以原版文字格式显示必定生效的饮用效果。整合包 `03_tavern_jeed.js` 为长岛冰茶和教父登记传送触发的饥饿、生命恢复和伤害吸收，并为教父登记缓降。

## 两条写入策略

| 策略 | 做法 | 适用 |
|---|---|---|
| 原样继承 | 按当前输入的品质写入产物；输入无星则产物无星，不掷级、不串上一份的品质。 | 冷冻、挤压盆、脱粒机、机械脱模器、仓储转换、石窑；烤箱实际效果也是继承。 |
| 允许掷级 | 调用 `applyQuality(产物, 原料列表, player)`，让 Quality Food（及上述 mixin 放行条件）按权重随机决定产物品质。 | 机械炸锅、油炸锅、煎锅、MBD2 物品产出。 |

原样继承时，若产物进手时**还没有品质**（例如 `getResultItem` 的新副本、`rollResults` 新建堆叠），可以直接 `applyQuality(产物, 输入品质)`。若产物进手时**已经被掷过或残留了品质**（典型是刚走过 `RecipeApplier`），必须先清标签再写；冷冻那种“直接写入”盖不住已经掷出来的金星。

公共实现：

- `content/util/StorageRecipeQuality.convert`：先 `copy()`，认定存储转换后再 `removeTagKey(QUALITY_TAG)`，然后 `QualityUtils.handleConversion`。注释写明：上游若已赋值，`NONE` 也必须保持 `NONE`。
- `content/util/QualityFoodUtil.applyQuality`：掷出目标品质后先删标签再写入。
- `QualityFoodMixin.create_Delight_Core$clearQuality`：删除 `QUALITY_TAG`，标签空则 `setTag(null)`。

## 机器与路径

| 路径 | 策略 | 实现 | 注意 |
|---|---|---|---|
| 冷冻方块 tick | 原样继承 | `mixin/ratatouille/FrozenBlockEntityQualityMixin` | 鼓风机冷冻走 Create `RecipeApplier`（Quality Food 已覆盖），本 mixin 只修方块实体 tick。先 `copy()` `getResultItem` 模板；`@ModifyVariable(ordinal = 1)` 对准输出 `newStack`，`0` 是输入。 |
| 家具冰箱冷冻室（`light_freezer` / `dark_freezer`） | 原样继承 | `mixin/refurbished_furniture/FreezerQualityMixin` | 继承 `ProcessingContainerBlockEntity` 的冷冻台仅当 `this instanceof FreezerBlockEntity` 时接管 `canProcessInput` 的 `canOutput` 堆叠判定与 `onCompleteProcess` 的扣料前品质采样/写入，避免同星无法堆叠或不同星串味。 |
| 挤压盆 | 原样继承 | `mixin/ratatouille/SqueezeBasinBlockEntityMixin` | `rollResults` 新建产物，不经 `RecipeApplier`。扣料前采样槽 0，`acceptOutputs` 前写入首个产物；输入只有槽 0，不要读槽 1。 |
| 脱粒机 | 原样继承 | `mixin/ratatouille/ThresherBlockEntityMixin` | 产物当时通常尚无品质，直接 `applyQuality(stack, 输入)`。 |
| 机械脱模器 | 原样继承 | `mixin/ratatouille/MechanicalDemolderQualityMixin` | 走 `RecipeApplier`，Quality Food 会先掷级并可能改共享模板。必须 `copy()`、清除 `quality_food`，再写成当前输入品质。测法：铁星烤好的蛋糕模具走机械脱模，胚应仍是铁星；再脱金星后再脱铁星或无星，后面不应被上一份金星污染。烤箱后、脱模前模具仍是铁星，说明问题在脱模这一步。 |
| 仓储转换（工作盆压块/解包、机械合成器、Quark 合成器、振动台解包） | 原样继承 | `StorageRecipeQuality`；`mixin/create/BasinRecipeMixin`、`RecipeGridHandlerQualityMixin`；`mixin/quark/CrafterBlockEntityQualityMixin`；`mixin/vintageimprovements/VibratingTableQualityMixin` | 识别存储配方后确定性继承，不走随机掷级。工作盆需在扣料前保存输入快照。细节见 [食物存储转换品质修复](../../doc/food-quality-storage-fix.md)。 |
| 石窑 | 原样继承 | `mixin/bakeries/StoneKilnBlockEntityMixin`、`StoneKilnShovelItemMixin` | 把输入的 `quality_food` NBT 直接拷到产物，绕过 `applyQuality` 的不覆盖限制。 |
| 烤箱 `BakeData` | 原样继承（效果） | `mixin/ratatouille/BakeDataMixin` | 先把输入整份 NBT（含品质）拷到产物，再调用掷骰接口；因为已经有品质，掷骰实际写不进去。 |
| 机械炸锅、油炸锅、煎锅 | 允许掷级 | `mixin/createbicbit/MechanicalFryerEntityMixin`、`mixin/casualness_delight/DeepFryingPanEntityMixin`、`mixin/refurbished_furniture/FryingPanBlockEntityMixin` | `applyQuality(产物, List.of(输入), null)`。炸锅类需在扣料前 `copy()` 输入，避免空输入。 |
| MBD2 物品产出 | 允许掷级 | `mixin/mbd2/ItemRecipeHandlerQualityMixin`、`content/util/MBD2RecipeQualityContext` | IN 扣料前按机器缓存输入样本，OUT 插入前 `applyQuality(产物, 样本, null)`。 |
| 铜工作盆流体 | 补写被跳过的流体品质 | `mixin/fluidlogistics/CopperBasinQualityMixin` | 铜盆覆写 `acceptOutputs` 后把流体从父类调用里剥掉，Quality Food Fluids 的注入拿到空列表会跳过。见兼容补丁台账。 |
| 妖怪归家简单发酵 | 允许掷级 | `mixin/youkaishomecoming/{FermentationTankQualityMixin,SimpleFermentationRecipeAccessor}` | 扣料前保存实际物品与流体，调用一次 QFF `rollBasinQuality(items, fluids)`；本批物品与流体产物共用结果，复制后清除模板残留品质，无星批次不串星。 |
| 妖怪归家原生酒瓶能力与装瓶 | 原样继承 | `mixin/youkaishomecoming/`；`compat/alcohol/YoukaiBottleQuality` | 原生装瓶在交互前保存流体快照，确认罐内减少后，在合并玩家库存前写品质，整罐排空后也能继承。大瓶未满时品质保存在 `SakeFluid` 内，满瓶重建物品时需把品质写到酒瓶；已删除的五款葡萄酒及对应大瓶不接入品质。 |
| 森罗酒馆酒桶与基酒 | 先酿造，初始品质封顶金，之后单次陈酿升级 | `compat/kaleidoscopetavern/`；`mixin/kaleidoscopetavern/`；KJS `Kaleidoscope Tavern/tags.js` | 基础酿造等待配方的 `unit_time`，原生配方为 2400 tick；期间仅保存待产出记录，实际输出槽为空，物品与流体能力均无成品可取，完成时才一次性生成，完成后普通／铁／金再陈酿 30／60／90 分钟，仅升一级。两个阶段随原生存档及更新包同步，开盖暂停，Jade 显示相应剩余时间。基酒排除醋和西瓜汁，直接使用 QF 品质与基础酒效档；铁起可调酒。六果汁压榨在比较前继承水果品质并模拟接收，CGT 瓶液互转桥接 QF／QFF 根品质；莫洛托夫沿用原规则。 |
| 森罗醋与鸡尾酒 | 按实际原料计算 QF 品质，药效统一经过 QF | 同上；`ShakerRecipeQualityMixin`、`ShakerFallbackQualityMixin`、`ShakerPourQualityMixin`、`CocktailDropsQualityMixin` | 无匹配配方的酒桶保留投料。已存的旧森罗醋保留余量、瓶器、初酿进度和品质。鸡尾酒配方、摇动时长及无配方兜底分别仅掷级一次，保留签名杯颜色／效果；倒杯使用 QF 位置品质，普通档使用 `NONE_PLAYER_PLACED`。Mojito 倒杯及手动摆放补存实际成品，两条 `Block.getDrops` 最终入口在原生生成后统一补品质；摆放、取回与破坏沿用 QF 位置存储和清理。`TavernCreativeTabs` 保序替换基酒及全部 14 种鸡尾酒为钻品质，旧醋的创造栏和 JEI 隐藏由整合包脚本处理。 |
| 魔法炼药锅酿造与装排液 | 酿造允许掷级；装排液原样继承 | `mixin/ironsspellbooks/AlchemistCauldronQualityMixin`、`AlchemistRecipeQualityMixin` | 酿造复用 QFF `rollBasinQuality(items, fluids)`，同时计入配料与流体；匹配只忽略品质，消耗实际批次 NBT；输出模板先复制，无品质输入清除模板残留品质。 |
| 恶魂酒醪桶 | 按实际食材允许掷级 | `mixin/dungeonsdelight/MonsterPotWortMixin` | 仅 `createdelight:alcohol_preparation/ghastly_spirits`：六槽各需并消耗 4 份，容器槽 7 必须有空桶，内部餐食槽 6 与输出槽 8 为空才开工；先复制结果模板、按扣料前输入掷级，避免缺桶或堵输出时损失原料。 |

## 外部酒与酵母

六款外部成品由 KJS 的 `createdelight:tavern_fermented_drinks` 标签明确接入 `TavernQuality.canAge/isBatchProduct`，复用已有待产出记录、初酿金品质上限、普通／铁／金 30／60／90 分钟单次陈酿和存档恢复；外部物品仍使用各自的原效果和标准 QF 品质。

雪克杯使用森罗原生 `cocktail_ingredient` 标签识别基酒，并按实际投入的物品栈检查铁品质。原版药水沿用森罗的投料与玻璃瓶余物。外部基酒投料成功后优先使用原生合成余物，再查 `ItemFluidContainers` 的空容器。包侧增加外部基酒时只配置原生颜色标签。

`createdelight:tavern_fermented_drinks` 中使用森罗 `DrinkBlockItem` 的附属瓶酒，同步使用原生瓶酒的第三档酒效。`createdelight:tavern_cocktails` 使附属 `CocktailBlockItem` 的调制、摆放取回和 CGT 瓶液转换读写标准品质。雪克杯总标签下的 `createdelight:tavern_shaker_mixers` 允许普通品质辅料入杯，返还余物，并在固定配方和自由调酒的品质计算中跳过这些辅料。

魔法烹饪锅的黄油与黄油啤酒、怪物锅的迷人血玛丽在成品生成时按实际扣除的食材结算 QFF 品质。内部餐食槽仍有成品时等待其转出。怪物锅对迷人血玛丽的自动出料比较物品及 NBT，避免把不同品质并进同一堆叠。

父包在 `kubejs/server_scripts/Kaleidoscope Tavern/recipe.js` 按原 ID 覆盖 24 条原生酒桶配方，使用森罗空瓶、2400 tick 和每瓶一份干酵母。酵母沿用普通原料的产量计算，满额 16 瓶需 16 份。开盖时投料，盖上后沿用酒类配方原生匹配与扣料。酒类 JEI 各原料显示为 16 份。

原生酒桶按 `hashCode` 偏移每 97 个世界 tick 检查一次配方。GameTest 使用 `succeedWhen` 随真实 tick 重试，每次回调内安装和恢复临时配方。手工构造的 `BarrelRecipe` 要像原生 serializer 一样用 `Ingredient.EMPTY` 补齐四格，供 `RecipeMatcher` 匹配四个输入槽。

`MonsterPotWortJeiMixin` 仅对恶魂酒醪配方复制 JEI 候选物品并显示每槽 4 份，避免原生 `Ingredient.getItems()` 的单件预览低报成本；不修改配方模板或其他怪物锅配方，且仅在客户端与 JEI 存在时加载。

三条 `farmers_spell:alchemist_cauldron/{amethyst_tequila,catacombs_wine,ice_venom_wine}` 仅在配方实际输出对应 `createdelight:*_wort` 且流体／配料匹配时，把 `serverTick` 的 `cooktimes > 100` 阈值改为 19（20 tick），其他配方保留 100；品质继续走上表炼药路径。恶魂酒醪每 1L 前置 80 tick，三魔法酒醪每 250mB 前置 20 tick；四款后续满 4L 初酿 2880 tick，与前置累计共 3200 tick。内容配方与颜色由父仓维护。

`FireAleContainerMixin` 仅对 Iron's Spells 烈焰麦酒将 `finishUsingItem` 的原生 `returnItem` 替换为 B&C 酒杯，沿用原方法的单杯／堆叠余物处理；需两模组同时存在。

2026-11-19：生产迁移的外部酒 NBT／批次恢复、怪物锅四倍材料／空桶／堵输出／品质、烈焰麦酒堆叠余物测试已编译；缺酵母等待已撤回，相关断言改为开盖不酿造、盖盖子后普通酵母原料满额产出。Java 17 构建及 refmap 校验通过。首轮迁移两次 `runGameTestServer` 均在启动时无法读取 `mixins.createdelightcore.json`，新增断言未执行；主／测试资源已在 `MOD_CLASSES`，源文件与构建副本一致，构建 JAR 内配置和 refmap 静态校验正常，更具体的类加载原因尚未确定。真实游戏回归待补，不能沿用此前酒类测试的通过结果。

森罗酒桶的 Jade 与交互提示首行剥除 QFF 的 `with_quality` 名称包装并保留自定义名，品质只在独立行显示；待产出模板在酿造完成前尚未赋品质，直接显示 `ItemStack.getHoverName()` 会被 QFF 自动冠以“普通”，与批次品质冲突。

森罗六种果汁及桶沿用原生注册，保留 QF／QFF 支持标签。Forge `FluidBucketWrapper` 通用品质往返由 QFF 负责修复；CDC 不注册替代桶、不添加果汁桶 OEI 映射或专用桶 Mixin。六果汁四档品质的原生桶往返已通过当前本地 QFF 构建回归，CDC 继续保留该回归测试。

## 成品罐与固定酒瓶

`TavernBarrelFluidOutput` 根据 `BarrelRecipe.assemble` 的实际结果、配方瓶器和单份量选择成品罐。CGT 1.2.0 原生饮品使用其目录与 `DrinkFluidConversions.fromItem`。固定外部成品通过 `ItemFluidContainers` 查表。转换失败或总量超过 4,000 mB 时使用物品输出，日志带配方 ID 和物品 ID。

批次 NBT v4 保存初酿与陈酿、组装份数、每份毫升数、单件原成品、瓶器、流体及余量。初酿结束后写入成品罐，陈酿只更新剩余酒液品质。旧批次在服务端加载配方和标签后校验并迁移，已开始的批次使用保存的瓶器与模板。CGT 的 Forge/Create 入口由 `CgtBarrelVisibilityMixin` 和 `CgtBarrelDrainMixin` 接到成品罐，龙头为地面容器装瓶时从同一份库存按整瓶扣除。Jade 与交互提示显示完整瓶数、品质和陈酿进度。

父包 KJS 从 `CDAlcoholDrinks` 提交固定流体、液量和空容器 ID。CDC 在 `FMLLoadCompleteEvent.enqueueWork` 解析并冻结，已创建的物品栈在查询能力时获取规则。Forge 原生能力优先，首次冻结用独立栈诊断差异。妖怪归家的原生杯可能返碗或竹子。固定能力只排出完整一份，`EXECUTE` 后由 `getContainer()` 提供单件空容器。处理堆叠时先分出一件。

## 通用醋

KubeJS 使用现有 schema 定义酒桶配方 `createdelight:tavern_barrel/vinegar`，并通过 `TavernBarrelRecipes.registerFixedBatch` 登记原料数量。配方使用 4 L 水、豆渣和谷物各 5 份、干酵母 16 份，生成 `createdelight:vinegar` 4 L。酒桶初酿直接使用配方的 `unit_time`，通用醋每批固定 11520 tick（576 秒）。瓶液映射使用共用的 `ItemFluidContainers`，管道和龙头共用成品罐。初酿最高金，普通／铁／金继续按酒桶的时钟升一级。

普通醋大缸沿用 3 L 水、豆渣和谷物各 3 份，加入 10 份干酵母及布封。大缸原生按槽存单件，`VatYeastMixin` 读取原生投料规则，将干酵母按堆叠计数，在消费或取回时按件遍历快照和扣除。初酿完成时按实际消耗的物品掷一次品质，上限金星，完成后定档。品质跟随大缸库存的 NBT、管道提取和手动盛瓶。

东北乐事普通醋瓶在 KubeJS 注册到现有的 `ItemFluidContainers`，其原生能力读取注册流体并保留 `Damage` 的用量计算。Create 分液、部分出料、补液和排空按实际毫升处理，补液匹配同品质。玻璃瓶到醋瓶的 Create 注液由 KubeJS 配方指定。初酿、陈酿、饮用及瓶液转换的配置和内容入口见父仓内容地图。

## 给新机器补品质时

1. 先分清产出从哪来：共享 `getResultItem` 模板、`RecipeApplier.applyRecipeOn`，还是 `rollResults` 一类新建堆叠。
2. 再决定策略：玩家应看到“和输入一样”（原样继承），还是“按合成转换再掷一次”（允许掷级）。
3. 原样继承且产物可能已被写入品质时：`copy()` → 清除 `quality_food` → `applyQuality(产物, 输入品质)`；输入无星则只清除、不再写入。
4. 不要指望 `applyQuality(产物, 输入品质)` 覆盖或降档已有品质；也不要用 `applyQuality(..., true)` 来降档。
5. 需要输入快照时，在扣料或槽位被清空之前 `copy()`。
6. 新 mixin 登记到 `src/main/resources/mixins.createdelightcore.json`；可选模组用 `CombatMixinPlugin` 按模组 ID 条件加载。
7. 验证至少覆盖：单一品质连续产出仍是该品质；金星之后再出铁星或无星不串味；若加工分多步，确认品质是在哪一步被改掉的。

## Bakeries 面胚制作台（#2497）

`DoughCraftingRecipe.assemble(Container, RegistryAccess)` 仅复制配方结果，不经 Create RecipeApplier；菜单传入的配方容器只有输入槽 0。`DoughCraftingRecipeQualityMixin` 在 RETURN 复制结果、剥离旧 `quality_food`，再对有效有品质的槽 0 调用集合重载 `applyQuality(output, List.of(input), null)`。沿用品质合成的掷级语义，不保证原星级不变；无品质输入只清标签，不掷级。输入、数量和无关输出 NBT 不变。Mixin 按 Bakeries / Quality Food 是否安装加载，关键注入 `require=1`。

非食物中间态仍须由整合包加入材料白名单，包括生派酥皮、蛋挞壳和生蛋挞；本 mixin 不替整合包注册这些标签。`DoughCraftingQualityGameTests` 覆盖 NONE/IRON/GOLD/DIAMOND、连续有星后无星、共享模板隔离、原料/数量和无关 NBT。完整 GameTest 需启动开发测试服，不能把独立 stub 测试视为游戏内验证。
