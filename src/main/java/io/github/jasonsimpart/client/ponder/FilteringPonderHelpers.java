package io.github.jasonsimpart.client.ponder;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;
import net.createmod.ponder.api.registration.MultiSceneBuilder;
import net.createmod.ponder.api.registration.MultiTagBuilder;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.createmod.ponder.api.registration.StoryBoardEntry;
import net.createmod.ponder.api.registration.TagBuilder;
import net.createmod.ponder.api.scene.PonderStoryBoard;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

/** Wraps Ponder registration helpers so disabled pack content is skipped without NPEs. */
public final class FilteringPonderHelpers {
    // "reactor" storyboard is intentionally skipped even though reactor_casing / reactor_glass
    // remain craftable for CDPR's MBD2 fission_reactor (which has its own Ponder scene).
    public static final Set<String> CNA_DISABLED_STORYBOARDS = Set.of(
            "heating", "heater", "reactor", "wires",
            "create_new_age:heating", "create_new_age:heater",
            "create_new_age:reactor", "create_new_age:wires");
    public static final Set<String> CNA_DISABLED_TAGS = Set.of(
            "heating", "reactor", "wiring",
            "create_new_age:heating", "create_new_age:reactor", "create_new_age:wiring");
    public static final Set<String> CNA_DISABLED_COMPONENTS = Set.of(
            "heat_pipe", "heat_pump", "heater", "stirling_engine",
            "basic_solar_heating_plate", "advanced_solar_heating_plate",
            "reactor_rod", "reactor_fuel_acceptor", "reactor_heat_vent",
            "nuclear_fuel", "solid_corium", "corium",
            "electrical_connector",
            "overcharged_iron_wire", "overcharged_golden_wire", "overcharged_diamond_wire",
            "copper_wire_block", "overcharged_iron_wire_block",
            "overcharged_golden_wire_block", "overcharged_diamond_wire_block",
            "blank_circuit", "copper_circuit");
    public static final Set<String> VINTAGE_DISABLED = Set.of(
            "belt_grinder", "belt_grinder/processing", "vintageimprovements:belt_grinder");

    private static final String CNA_NAMESPACE = "create_new_age";
    private static final String VINTAGE_NAMESPACE = "vintageimprovements";
    private static final PonderIdFilter CNA_STORYBOARDS = new PonderIdFilter(CNA_DISABLED_STORYBOARDS, CNA_NAMESPACE);
    private static final PonderIdFilter CNA_TAGS = new PonderIdFilter(CNA_DISABLED_TAGS, CNA_NAMESPACE);
    private static final PonderIdFilter CNA_COMPONENTS = new PonderIdFilter(CNA_DISABLED_COMPONENTS, CNA_NAMESPACE);
    private static final PonderIdFilter VINTAGE = new PonderIdFilter(VINTAGE_DISABLED, VINTAGE_NAMESPACE);
    private static final ResourceLocation FILTERED =
            ResourceLocation.fromNamespaceAndPath("createdelightcore", "filtered");

    private FilteringPonderHelpers() {
    }

    public static PonderSceneRegistrationHelper<ResourceLocation> filterCreateNewAgeScenes(
            PonderSceneRegistrationHelper<ResourceLocation> helper) {
        return wrapScenes(helper, Function.identity(), CNA_STORYBOARDS, CNA_TAGS, CNA_COMPONENTS);
    }

    public static PonderTagRegistrationHelper<ResourceLocation> filterCreateNewAgeTags(
            PonderTagRegistrationHelper<ResourceLocation> helper) {
        return wrapTags(helper, Function.identity(), CNA_TAGS, CNA_COMPONENTS);
    }

    public static PonderSceneRegistrationHelper<ResourceLocation> filterVintageScenes(
            PonderSceneRegistrationHelper<ResourceLocation> helper) {
        return wrapScenes(helper, Function.identity(), VINTAGE, VINTAGE, VINTAGE);
    }

    public static PonderTagRegistrationHelper<ResourceLocation> filterVintageTags(
            PonderTagRegistrationHelper<ResourceLocation> helper) {
        return wrapTags(helper, Function.identity(), new PonderIdFilter(Set.of(), VINTAGE_NAMESPACE), VINTAGE);
    }

    static <T> PonderSceneRegistrationHelper<T> wrapScenes(
            PonderSceneRegistrationHelper<T> helper,
            Function<T, ResourceLocation> toId,
            PonderIdFilter skipStoryboard,
            PonderIdFilter skipTag,
            PonderIdFilter skipComponent) {
        return new FilteringSceneHelper<>(helper, toId, skipStoryboard, skipTag, skipComponent);
    }

    static <T> PonderTagRegistrationHelper<T> wrapTags(
            PonderTagRegistrationHelper<T> helper,
            Function<T, ResourceLocation> toId,
            PonderIdFilter skipTag,
            PonderIdFilter skipComponent) {
        return new FilteringTagHelper<>(helper, toId, skipTag, skipComponent);
    }

    static ResourceLocation[] filterTags(ResourceLocation[] tags, PonderIdFilter skipTag) {
        if (tags == null || tags.length == 0) {
            return new ResourceLocation[0];
        }
        List<ResourceLocation> kept = new ArrayList<>(tags.length);
        for (ResourceLocation tag : tags) {
            if (tag != null && !skipTag.test(tag)) {
                kept.add(tag);
            }
        }
        return kept.toArray(ResourceLocation[]::new);
    }

    private static StoryBoardEntry wrapEntry(StoryBoardEntry entry, PonderIdFilter skipTag) {
        if (entry == null) {
            return NoopStoryBoard.INSTANCE;
        }
        return new FilteringStoryBoardEntry(entry, skipTag);
    }

    private static final class FilteringSceneHelper<T> implements PonderSceneRegistrationHelper<T> {
        private final PonderSceneRegistrationHelper<T> delegate;
        private final Function<T, ResourceLocation> toId;
        private final PonderIdFilter skipStoryboard;
        private final PonderIdFilter skipTag;
        private final PonderIdFilter skipComponent;

        private FilteringSceneHelper(
                PonderSceneRegistrationHelper<T> delegate,
                Function<T, ResourceLocation> toId,
                PonderIdFilter skipStoryboard,
                PonderIdFilter skipTag,
                PonderIdFilter skipComponent) {
            this.delegate = delegate;
            this.toId = toId;
            this.skipStoryboard = skipStoryboard;
            this.skipTag = skipTag;
            this.skipComponent = skipComponent;
        }

        @Override
        public <S> PonderSceneRegistrationHelper<S> withKeyFunction(Function<S, T> keyFunction) {
            return new FilteringSceneHelper<>(
                    delegate.withKeyFunction(keyFunction),
                    component -> idOf(keyFunction.apply(component)),
                    skipStoryboard,
                    skipTag,
                    skipComponent);
        }

        @Override
        public StoryBoardEntry addStoryBoard(
                T component, ResourceLocation schematic, PonderStoryBoard board, ResourceLocation... tags) {
            if (shouldSkip(component, schematic)) {
                return NoopStoryBoard.INSTANCE;
            }
            return wrapEntry(delegate.addStoryBoard(component, schematic, board, filterTags(tags, skipTag)), skipTag);
        }

        @Override
        public StoryBoardEntry addStoryBoard(
                T component, String schematic, PonderStoryBoard board, ResourceLocation... tags) {
            if (shouldSkip(component, schematic)) {
                return NoopStoryBoard.INSTANCE;
            }
            return wrapEntry(delegate.addStoryBoard(component, schematic, board, filterTags(tags, skipTag)), skipTag);
        }

        @Override
        public MultiSceneBuilder forComponents(T... components) {
            return forComponents(components == null ? List.of() : Arrays.asList(components));
        }

        @Override
        public MultiSceneBuilder forComponents(Iterable<? extends T> components) {
            if (components == null) {
                return NoopMultiScene.INSTANCE;
            }
            List<T> kept = new ArrayList<>();
            for (T component : components) {
                if (!skipComponent(component)) {
                    kept.add(component);
                }
            }
            if (kept.isEmpty()) {
                return NoopMultiScene.INSTANCE;
            }
            return new FilteringMultiScene(delegate.forComponents(kept), skipStoryboard, skipTag);
        }

        @Override
        public ResourceLocation asLocation(String location) {
            return delegate.asLocation(location);
        }

        private boolean shouldSkip(T component, ResourceLocation schematic) {
            return skipComponent(component) || (schematic != null && skipStoryboard.test(schematic));
        }

        private boolean shouldSkip(T component, String schematic) {
            return skipComponent(component) || skipStoryboard.test(schematic)
                    || skipStoryboard.test(asLocation(schematic));
        }

        private boolean skipComponent(T component) {
            ResourceLocation id = idOf(component);
            return component == null || (id != null && skipComponent.test(id));
        }

        private ResourceLocation idOf(T component) {
            if (component == null) {
                return null;
            }
            if (component instanceof ResourceLocation location) {
                return location;
            }
            try {
                return toId.apply(component);
            } catch (RuntimeException ignored) {
                return null;
            }
        }
    }

    private record FilteringMultiScene(
            MultiSceneBuilder delegate, PonderIdFilter skipStoryboard, PonderIdFilter skipTag)
            implements MultiSceneBuilder {
        @Override
        public MultiSceneBuilder addStoryBoard(ResourceLocation schematic, PonderStoryBoard board) {
            return skipStoryboard.test(schematic) ? this : wrap(delegate.addStoryBoard(schematic, board));
        }

        @Override
        public MultiSceneBuilder addStoryBoard(
                ResourceLocation schematic, PonderStoryBoard board, ResourceLocation... tags) {
            return skipStoryboard.test(schematic)
                    ? this
                    : wrap(delegate.addStoryBoard(schematic, board, filterTags(tags, skipTag)));
        }

        @Override
        public MultiSceneBuilder addStoryBoard(
                ResourceLocation schematic, PonderStoryBoard board, Consumer<StoryBoardEntry> extra) {
            if (skipStoryboard.test(schematic)) {
                return this;
            }
            return wrap(delegate.addStoryBoard(schematic, board, wrapExtra(extra)));
        }

        @Override
        public MultiSceneBuilder addStoryBoard(String schematic, PonderStoryBoard board) {
            return skipStoryboard.test(schematic) ? this : wrap(delegate.addStoryBoard(schematic, board));
        }

        @Override
        public MultiSceneBuilder addStoryBoard(
                String schematic, PonderStoryBoard board, ResourceLocation... tags) {
            return skipStoryboard.test(schematic)
                    ? this
                    : wrap(delegate.addStoryBoard(schematic, board, filterTags(tags, skipTag)));
        }

        @Override
        public MultiSceneBuilder addStoryBoard(
                String schematic, PonderStoryBoard board, Consumer<StoryBoardEntry> extra) {
            if (skipStoryboard.test(schematic)) {
                return this;
            }
            return wrap(delegate.addStoryBoard(schematic, board, wrapExtra(extra)));
        }

        private Consumer<StoryBoardEntry> wrapExtra(Consumer<StoryBoardEntry> extra) {
            if (extra == null) {
                return null;
            }
            return entry -> extra.accept(wrapEntry(entry, skipTag));
        }

        private MultiSceneBuilder wrap(MultiSceneBuilder next) {
            return new FilteringMultiScene(next, skipStoryboard, skipTag);
        }
    }

    private record FilteringStoryBoardEntry(StoryBoardEntry delegate, PonderIdFilter skipTag)
            implements StoryBoardEntry {
        @Override
        public PonderStoryBoard getBoard() {
            return delegate.getBoard();
        }

        @Override
        public String getNamespace() {
            return delegate.getNamespace();
        }

        @Override
        public ResourceLocation getSchematicLocation() {
            return delegate.getSchematicLocation();
        }

        @Override
        public ResourceLocation getComponent() {
            return delegate.getComponent();
        }

        @Override
        public List<ResourceLocation> getTags() {
            return delegate.getTags();
        }

        @Override
        public List<SceneOrderingEntry> getOrderingEntries() {
            return delegate.getOrderingEntries();
        }

        @Override
        public StoryBoardEntry orderBefore(String namespace, String other) {
            return wrap(delegate.orderBefore(namespace, other));
        }

        @Override
        public StoryBoardEntry orderAfter(String namespace, String other) {
            return wrap(delegate.orderAfter(namespace, other));
        }

        @Override
        public StoryBoardEntry highlightTag(ResourceLocation tag) {
            if (tag == null || skipTag.test(tag)) {
                return this;
            }
            return wrap(delegate.highlightTag(tag));
        }

        @Override
        public StoryBoardEntry highlightTags(ResourceLocation... tags) {
            ResourceLocation[] kept = filterTags(tags, skipTag);
            if (kept.length == 0) {
                return this;
            }
            return wrap(delegate.highlightTags(kept));
        }

        @Override
        public StoryBoardEntry highlightAllTags() {
            return wrap(delegate.highlightAllTags());
        }

        private StoryBoardEntry wrap(StoryBoardEntry next) {
            return next == null ? this : new FilteringStoryBoardEntry(next, skipTag);
        }
    }

    private static final class FilteringTagHelper<T> implements PonderTagRegistrationHelper<T> {
        private final PonderTagRegistrationHelper<T> delegate;
        private final Function<T, ResourceLocation> toId;
        private final PonderIdFilter skipTag;
        private final PonderIdFilter skipComponent;

        private FilteringTagHelper(
                PonderTagRegistrationHelper<T> delegate,
                Function<T, ResourceLocation> toId,
                PonderIdFilter skipTag,
                PonderIdFilter skipComponent) {
            this.delegate = delegate;
            this.toId = toId;
            this.skipTag = skipTag;
            this.skipComponent = skipComponent;
        }

        @Override
        public <S> PonderTagRegistrationHelper<S> withKeyFunction(Function<S, T> keyFunction) {
            return new FilteringTagHelper<>(
                    delegate.withKeyFunction(keyFunction),
                    component -> idOf(keyFunction.apply(component)),
                    skipTag,
                    skipComponent);
        }

        @Override
        public TagBuilder registerTag(ResourceLocation id) {
            return skipTag.test(id) ? NoopTagBuilder.INSTANCE : delegate.registerTag(id);
        }

        @Override
        public TagBuilder registerTag(String id) {
            return skipTag.test(id) ? NoopTagBuilder.INSTANCE : delegate.registerTag(id);
        }

        @Override
        public void addTagToComponent(T component, ResourceLocation tag) {
            if (!skipComponent(component) && !skipTag.test(tag)) {
                delegate.addTagToComponent(component, tag);
            }
        }

        @Override
        public MultiTagBuilder.Tag<T> addToTag(ResourceLocation tag) {
            if (skipTag.test(tag)) {
                return NoopMultiTag.instance();
            }
            return new FilteringMultiTag<>(delegate.addToTag(tag), this::skipComponent);
        }

        @Override
        public MultiTagBuilder.Tag<T> addToTag(ResourceLocation... tags) {
            ResourceLocation[] kept = filterTags(tags, skipTag);
            if (kept.length == 0) {
                return NoopMultiTag.instance();
            }
            return new FilteringMultiTag<>(delegate.addToTag(kept), this::skipComponent);
        }

        @Override
        public MultiTagBuilder.Component addToComponent(T component) {
            if (skipComponent(component)) {
                return NoopComponent.INSTANCE;
            }
            return new FilteringComponent(delegate.addToComponent(component), skipTag);
        }

        @Override
        public MultiTagBuilder.Component addToComponent(T... components) {
            if (components == null) {
                return NoopComponent.INSTANCE;
            }
            List<T> kept = new ArrayList<>();
            for (T component : components) {
                if (!skipComponent(component)) {
                    kept.add(component);
                }
            }
            if (kept.isEmpty()) {
                return NoopComponent.INSTANCE;
            }
            @SuppressWarnings("unchecked")
            T[] keptArray = (T[]) java.lang.reflect.Array.newInstance(
                    components.getClass().getComponentType(), kept.size());
            return new FilteringComponent(delegate.addToComponent(kept.toArray(keptArray)), skipTag);
        }

        private boolean skipComponent(T component) {
            ResourceLocation id = idOf(component);
            return component == null || (id != null && skipComponent.test(id));
        }

        private ResourceLocation idOf(T component) {
            if (component == null) {
                return null;
            }
            if (component instanceof ResourceLocation location) {
                return location;
            }
            try {
                return toId.apply(component);
            } catch (RuntimeException ignored) {
                return null;
            }
        }
    }

    private record FilteringMultiTag<T>(MultiTagBuilder.Tag<T> delegate, java.util.function.Predicate<T> skip)
            implements MultiTagBuilder.Tag<T> {
        @Override
        public MultiTagBuilder.Tag<T> add(T component) {
            return skip.test(component) ? this : new FilteringMultiTag<>(delegate.add(component), skip);
        }
    }

    private record FilteringComponent(MultiTagBuilder.Component delegate, PonderIdFilter skipTag)
            implements MultiTagBuilder.Component {
        @Override
        public MultiTagBuilder.Component add(ResourceLocation tag) {
            return skipTag.test(tag) ? this : new FilteringComponent(delegate.add(tag), skipTag);
        }
    }

    private static final class NoopStoryBoard implements StoryBoardEntry {
        private static final NoopStoryBoard INSTANCE = new NoopStoryBoard();
        private static final PonderStoryBoard EMPTY = (builder, util) -> {
        };

        @Override
        public PonderStoryBoard getBoard() {
            return EMPTY;
        }

        @Override
        public String getNamespace() {
            return "createdelightcore";
        }

        @Override
        public ResourceLocation getSchematicLocation() {
            return FILTERED;
        }

        @Override
        public ResourceLocation getComponent() {
            return FILTERED;
        }

        @Override
        public List<ResourceLocation> getTags() {
            return List.of();
        }

        @Override
        public List<SceneOrderingEntry> getOrderingEntries() {
            return List.of();
        }

        @Override
        public StoryBoardEntry orderBefore(String namespace, String other) {
            return this;
        }

        @Override
        public StoryBoardEntry orderAfter(String namespace, String other) {
            return this;
        }

        @Override
        public StoryBoardEntry highlightTag(ResourceLocation tag) {
            return this;
        }

        @Override
        public StoryBoardEntry highlightTags(ResourceLocation... tags) {
            return this;
        }

        @Override
        public StoryBoardEntry highlightAllTags() {
            return this;
        }
    }

    private static final class NoopMultiScene implements MultiSceneBuilder {
        private static final NoopMultiScene INSTANCE = new NoopMultiScene();

        @Override
        public MultiSceneBuilder addStoryBoard(ResourceLocation schematic, PonderStoryBoard board) {
            return this;
        }

        @Override
        public MultiSceneBuilder addStoryBoard(
                ResourceLocation schematic, PonderStoryBoard board, ResourceLocation... tags) {
            return this;
        }

        @Override
        public MultiSceneBuilder addStoryBoard(
                ResourceLocation schematic, PonderStoryBoard board, Consumer<StoryBoardEntry> extra) {
            return this;
        }

        @Override
        public MultiSceneBuilder addStoryBoard(String schematic, PonderStoryBoard board) {
            return this;
        }

        @Override
        public MultiSceneBuilder addStoryBoard(
                String schematic, PonderStoryBoard board, ResourceLocation... tags) {
            return this;
        }

        @Override
        public MultiSceneBuilder addStoryBoard(
                String schematic, PonderStoryBoard board, Consumer<StoryBoardEntry> extra) {
            return this;
        }
    }

    private static final class NoopTagBuilder implements TagBuilder {
        private static final NoopTagBuilder INSTANCE = new NoopTagBuilder();

        @Override
        public TagBuilder title(String title) {
            return this;
        }

        @Override
        public TagBuilder description(String description) {
            return this;
        }

        @Override
        public TagBuilder addToIndex() {
            return this;
        }

        @Override
        public TagBuilder icon(ResourceLocation location) {
            return this;
        }

        @Override
        public TagBuilder icon(String location) {
            return this;
        }

        @Override
        public TagBuilder idAsIcon() {
            return this;
        }

        @Override
        public TagBuilder item(ItemLike item, boolean useBlockEntity, boolean useItemModel) {
            return this;
        }

        @Override
        public void register() {
        }
    }

    private static final class NoopMultiTag<T> implements MultiTagBuilder.Tag<T> {
        private static final NoopMultiTag<Object> INSTANCE = new NoopMultiTag<>();

        @SuppressWarnings("unchecked")
        private static <T> MultiTagBuilder.Tag<T> instance() {
            return (MultiTagBuilder.Tag<T>) INSTANCE;
        }

        @Override
        public MultiTagBuilder.Tag<T> add(T component) {
            return this;
        }
    }

    private static final class NoopComponent implements MultiTagBuilder.Component {
        private static final NoopComponent INSTANCE = new NoopComponent();

        @Override
        public MultiTagBuilder.Component add(ResourceLocation tag) {
            return this;
        }
    }
}
