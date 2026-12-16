package io.github.jasonsimpart.client.ponder;

import net.createmod.ponder.api.registration.MultiSceneBuilder;
import net.createmod.ponder.api.registration.MultiTagBuilder;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.createmod.ponder.api.registration.StoryBoardEntry;
import net.createmod.ponder.api.registration.TagBuilder;
import net.createmod.ponder.api.scene.PonderStoryBoard;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

public final class FilteringPonderHelpersTest {
    private static final PonderStoryBoard EMPTY = (builder, util) -> {
    };

    public static void run() {
        createNewAgeScenesSkipDisabledAndForwardActive();
        createNewAgeTagsSkipDisabledAndStripDisabledComponents();
        vintageScenesSkipBeltGrinderAndForwardLathe();
        activeSceneStoryboardsStripDisabledTags();
        highlightTagAndHighlightTagsStripDisabledTags();
        forComponentsToleratesNullElement();
        crossNamespaceIdsAreNotDroppedByOwningFilters();
    }

    private static void createNewAgeScenesSkipDisabledAndForwardActive() {
        RecordingSceneHelper recording = new RecordingSceneHelper("create_new_age");
        PonderSceneRegistrationHelper<ResourceLocation> filtered =
                FilteringPonderHelpers.filterCreateNewAgeScenes(recording);

        filtered.addStoryBoard(cna("heat_pipe"), "heating", EMPTY);
        filtered.addStoryBoard(cna("heater"), "heater", EMPTY);
        filtered.addStoryBoard(cna("reactor_rod"), "reactor", EMPTY);
        filtered.addStoryBoard(cna("copper_wire_block"), "wires", EMPTY);
        filtered.addStoryBoard(cna("energiser"), "energiser", EMPTY);
        filtered.addStoryBoard(cna("generator_coil"), "generation", EMPTY);
        filtered.addStoryBoard(cna("basic_motor"), "motor", EMPTY);
        filtered.forComponents(cna("heat_pipe"), cna("basic_motor_extension"))
                .addStoryBoard("motor_extension", EMPTY);

        PonderSceneRegistrationHelper<ResourceLocation> mapped = filtered.withKeyFunction(Function.identity());
        mapped.addStoryBoard(cna("advanced_motor_extension"), "motor_extension", EMPTY);
        mapped.addStoryBoard(cna("stirling_engine"), "heating", EMPTY);

        checkEquals(List.of(
                "create_new_age:energiser@energiser",
                "create_new_age:generator_coil@generation",
                "create_new_age:basic_motor@motor",
                "create_new_age:basic_motor_extension@motor_extension",
                "create_new_age:advanced_motor_extension@motor_extension"), recording.storyboards);
        check(recording.storyboards.stream().noneMatch(entry -> entry.contains("heat_pipe")
                || entry.contains("heater") || entry.contains("reactor") || entry.contains("wires")
                || entry.contains("stirling_engine")), "disabled CNA storyboards leaked");
    }

    private static void createNewAgeTagsSkipDisabledAndStripDisabledComponents() {
        RecordingTagHelper recording = new RecordingTagHelper();
        PonderTagRegistrationHelper<ResourceLocation> filtered =
                FilteringPonderHelpers.filterCreateNewAgeTags(recording);

        filtered.registerTag(cna("heating")).register();
        filtered.registerTag(cna("reactor")).register();
        filtered.registerTag(cna("wiring")).register();
        filtered.registerTag(cna("electrical")).addToIndex().register();
        filtered.registerTag(cna("generation")).register();
        filtered.addToTag(cna("electrical"))
                .add(cna("energiser"))
                .add(cna("electrical_connector"))
                .add(cna("basic_motor"));
        filtered.addToTag(cna("heating")).add(cna("heat_pipe"));
        filtered.withKeyFunction(Function.identity())
                .addToTag(cna("motor_extension"))
                .add(cna("basic_motor_extension"))
                .add(cna("heater"));

        checkEquals(List.of("create_new_age:electrical", "create_new_age:generation"), recording.registeredTags);
        checkEquals(List.of(
                "create_new_age:electrical+create_new_age:energiser",
                "create_new_age:electrical+create_new_age:basic_motor",
                "create_new_age:motor_extension+create_new_age:basic_motor_extension"), recording.taggedComponents);
        check(recording.taggedComponents.stream().noneMatch(entry -> entry.contains("electrical_connector")
                || entry.contains("heat_pipe") || entry.contains("heater")), "disabled CNA tag components leaked");
    }

    private static void vintageScenesSkipBeltGrinderAndForwardLathe() {
        RecordingSceneHelper recording = new RecordingSceneHelper("vintageimprovements");
        PonderSceneRegistrationHelper<ResourceLocation> filtered =
                FilteringPonderHelpers.filterVintageScenes(recording);

        filtered.forComponents(vi("belt_grinder")).addStoryBoard("belt_grinder/processing", EMPTY);
        filtered.forComponents(vi("spring_coiling_machine")).addStoryBoard("spring_coiling_machine/processing", EMPTY);
        filtered.forComponents(vi("lathe_rotating")).addStoryBoard("lathe/processing", EMPTY);
        filtered.addStoryBoard(vi("belt_grinder"), "belt_grinder/processing", EMPTY);

        checkEquals(List.of(
                "vintageimprovements:spring_coiling_machine@spring_coiling_machine/processing",
                "vintageimprovements:lathe_rotating@lathe/processing"), recording.storyboards);
    }

    private static void activeSceneStoryboardsStripDisabledTags() {
        RecordingSceneHelper recording = new RecordingSceneHelper("create_new_age");
        PonderSceneRegistrationHelper<ResourceLocation> filtered =
                FilteringPonderHelpers.filterCreateNewAgeScenes(recording);

        filtered.addStoryBoard(
                cna("energiser"),
                "energiser",
                EMPTY,
                cna("electrical"),
                cna("wiring"),
                cna("heating"),
                cna("reactor"));
        filtered.forComponents(cna("generator_coil"))
                .addStoryBoard("generation", EMPTY, cna("electrical"), cna("wiring"), cna("reactor"));

        checkEquals(List.of("create_new_age:electrical", "create_new_age:electrical"), recording.forwardedTags);
        check(recording.forwardedTags.stream().noneMatch(tag ->
                tag.contains("wiring") || tag.contains("heating") || tag.contains("reactor")),
                "disabled CNA storyboard tags leaked");
    }

    private static void highlightTagAndHighlightTagsStripDisabledTags() {
        RecordingSceneHelper recording = new RecordingSceneHelper("create_new_age");
        PonderSceneRegistrationHelper<ResourceLocation> filtered =
                FilteringPonderHelpers.filterCreateNewAgeScenes(recording);

        StoryBoardEntry returned = filtered.addStoryBoard(cna("energiser"), "energiser", EMPTY);
        returned.highlightTag(cna("wiring"));
        returned.highlightTags(cna("electrical"), cna("reactor"), cna("heating"));

        filtered.forComponents(cna("generator_coil"))
                .addStoryBoard("generation", EMPTY, entry -> {
                    entry.highlightTag(cna("wiring"));
                    entry.highlightTags(cna("electrical"), cna("reactor"));
                });

        checkEquals(List.of("create_new_age:electrical", "create_new_age:electrical"), recording.highlights);
        check(recording.highlights.stream().noneMatch(tag ->
                tag.contains("wiring") || tag.contains("heating") || tag.contains("reactor")),
                "disabled CNA highlight tags leaked");
    }

    private static void forComponentsToleratesNullElement() {
        RecordingSceneHelper recording = new RecordingSceneHelper("create_new_age");
        PonderSceneRegistrationHelper<ResourceLocation> filtered =
                FilteringPonderHelpers.filterCreateNewAgeScenes(recording);

        filtered.forComponents(cna("energiser"), null, cna("basic_motor")).addStoryBoard("motor", EMPTY);

        checkEquals(List.of(
                "create_new_age:energiser@motor",
                "create_new_age:basic_motor@motor"), recording.storyboards);
    }

    private static void crossNamespaceIdsAreNotDroppedByOwningFilters() {
        PonderIdFilter cnaComponents = new PonderIdFilter(
                FilteringPonderHelpers.CNA_DISABLED_COMPONENTS, "create_new_age");
        PonderIdFilter cnaTags = new PonderIdFilter(FilteringPonderHelpers.CNA_DISABLED_TAGS, "create_new_age");
        PonderIdFilter vintage = new PonderIdFilter(
                FilteringPonderHelpers.VINTAGE_DISABLED, "vintageimprovements");

        check(!cnaComponents.test("minecraft:heater"), "minecraft:heater must not match CNA components");
        check(!cnaComponents.test(ResourceLocation.parse("minecraft:heater")),
                "minecraft:heater RL must not match CNA components");
        check(!vintage.test("create:belt_grinder"), "create:belt_grinder must not match Vintage");
        check(!vintage.test(ResourceLocation.parse("create:belt_grinder")),
                "create:belt_grinder RL must not match Vintage");
        check(!cnaTags.test("othermod:heating"), "othermod:heating must not match CNA tags");
        check(cnaComponents.test("create_new_age:heater"), "owning-namespace heater must match CNA");
        check(vintage.test("vintageimprovements:belt_grinder"), "owning-namespace belt_grinder must match Vintage");

        RecordingSceneHelper cnaRecording = new RecordingSceneHelper("create_new_age");
        PonderSceneRegistrationHelper<ResourceLocation> cnaFiltered =
                FilteringPonderHelpers.filterCreateNewAgeScenes(cnaRecording);
        cnaFiltered.addStoryBoard(ResourceLocation.parse("minecraft:heater"), "intro", EMPTY);
        cnaFiltered.addStoryBoard(
                cna("energiser"),
                "energiser",
                EMPTY,
                ResourceLocation.parse("othermod:heating"),
                cna("electrical"));
        checkEquals(List.of("minecraft:heater@intro", "create_new_age:energiser@energiser"), cnaRecording.storyboards);
        checkEquals(List.of("othermod:heating", "create_new_age:electrical"), cnaRecording.forwardedTags);

        RecordingSceneHelper viRecording = new RecordingSceneHelper("vintageimprovements");
        PonderSceneRegistrationHelper<ResourceLocation> viFiltered =
                FilteringPonderHelpers.filterVintageScenes(viRecording);
        viFiltered.addStoryBoard(ResourceLocation.parse("create:belt_grinder"), "processing", EMPTY);
        checkEquals(List.of("create:belt_grinder@processing"), viRecording.storyboards);
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void checkEquals(Object expected, Object actual) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError("expected " + expected + " but was " + actual);
        }
    }

    private static ResourceLocation cna(String path) {
        return ResourceLocation.fromNamespaceAndPath("create_new_age", path);
    }

    private static ResourceLocation vi(String path) {
        return ResourceLocation.fromNamespaceAndPath("vintageimprovements", path);
    }

    private static final class RecordingSceneHelper implements PonderSceneRegistrationHelper<ResourceLocation> {
        private final String namespace;
        private final List<String> storyboards = new ArrayList<>();
        private final List<String> forwardedTags = new ArrayList<>();
        private final List<String> highlights = new ArrayList<>();

        private RecordingSceneHelper(String namespace) {
            this.namespace = namespace;
        }

        @Override
        @SuppressWarnings("unchecked")
        public <S> PonderSceneRegistrationHelper<S> withKeyFunction(Function<S, ResourceLocation> keyFunction) {
            return (PonderSceneRegistrationHelper<S>) this;
        }

        @Override
        public StoryBoardEntry addStoryBoard(
                ResourceLocation component, ResourceLocation schematic, PonderStoryBoard board, ResourceLocation... tags) {
            storyboards.add(component + "@" + schematic.getPath());
            recordTags(tags);
            return new RecordingStoryBoard(highlights);
        }

        @Override
        public StoryBoardEntry addStoryBoard(
                ResourceLocation component, String schematic, PonderStoryBoard board, ResourceLocation... tags) {
            storyboards.add(component + "@" + schematic);
            recordTags(tags);
            return new RecordingStoryBoard(highlights);
        }

        @Override
        public MultiSceneBuilder forComponents(ResourceLocation... components) {
            return forComponents(List.of(components));
        }

        @Override
        public MultiSceneBuilder forComponents(Iterable<? extends ResourceLocation> components) {
            List<ResourceLocation> copy = new ArrayList<>();
            components.forEach(copy::add);
            return new RecordingMultiScene(copy);
        }

        @Override
        public ResourceLocation asLocation(String location) {
            return ResourceLocation.fromNamespaceAndPath(namespace, location);
        }

        private void recordTags(ResourceLocation... tags) {
            if (tags == null) {
                return;
            }
            for (ResourceLocation tag : tags) {
                forwardedTags.add(tag.toString());
            }
        }

        private final class RecordingMultiScene implements MultiSceneBuilder {
            private final List<ResourceLocation> components;

            private RecordingMultiScene(List<ResourceLocation> components) {
                this.components = components;
            }

            private MultiSceneBuilder record(String schematic) {
                for (ResourceLocation component : components) {
                    storyboards.add(component + "@" + schematic);
                }
                return this;
            }

            @Override
            public MultiSceneBuilder addStoryBoard(ResourceLocation schematic, PonderStoryBoard board) {
                return record(schematic.getPath());
            }

            @Override
            public MultiSceneBuilder addStoryBoard(
                    ResourceLocation schematic, PonderStoryBoard board, ResourceLocation... tags) {
                record(schematic.getPath());
                recordTags(tags);
                return this;
            }

            @Override
            public MultiSceneBuilder addStoryBoard(
                    ResourceLocation schematic, PonderStoryBoard board, Consumer<StoryBoardEntry> extra) {
                record(schematic.getPath());
                if (extra != null) {
                    extra.accept(new RecordingStoryBoard(highlights));
                }
                return this;
            }

            @Override
            public MultiSceneBuilder addStoryBoard(String schematic, PonderStoryBoard board) {
                return record(schematic);
            }

            @Override
            public MultiSceneBuilder addStoryBoard(
                    String schematic, PonderStoryBoard board, ResourceLocation... tags) {
                record(schematic);
                recordTags(tags);
                return this;
            }

            @Override
            public MultiSceneBuilder addStoryBoard(
                    String schematic, PonderStoryBoard board, Consumer<StoryBoardEntry> extra) {
                record(schematic);
                if (extra != null) {
                    extra.accept(new RecordingStoryBoard(highlights));
                }
                return this;
            }
        }
    }

    private static final class RecordingTagHelper implements PonderTagRegistrationHelper<ResourceLocation> {
        private final List<String> registeredTags = new ArrayList<>();
        private final List<String> taggedComponents = new ArrayList<>();

        @Override
        @SuppressWarnings("unchecked")
        public <S> PonderTagRegistrationHelper<S> withKeyFunction(Function<S, ResourceLocation> keyFunction) {
            return (PonderTagRegistrationHelper<S>) this;
        }

        @Override
        public TagBuilder registerTag(ResourceLocation id) {
            registeredTags.add(id.toString());
            return NoopTag.INSTANCE;
        }

        @Override
        public TagBuilder registerTag(String id) {
            registeredTags.add(id);
            return NoopTag.INSTANCE;
        }

        @Override
        public void addTagToComponent(ResourceLocation component, ResourceLocation tag) {
            taggedComponents.add(tag + "+" + component);
        }

        @Override
        public MultiTagBuilder.Tag<ResourceLocation> addToTag(ResourceLocation tag) {
            return component -> {
                taggedComponents.add(tag + "+" + component);
                return this.addToTag(tag);
            };
        }

        @Override
        public MultiTagBuilder.Tag<ResourceLocation> addToTag(ResourceLocation... tags) {
            return component -> {
                for (ResourceLocation tag : tags) {
                    taggedComponents.add(tag + "+" + component);
                }
                return this.addToTag(tags);
            };
        }

        @Override
        public MultiTagBuilder.Component addToComponent(ResourceLocation component) {
            return tag -> {
                taggedComponents.add(tag + "+" + component);
                return this.addToComponent(component);
            };
        }

        @Override
        public MultiTagBuilder.Component addToComponent(ResourceLocation... components) {
            return tag -> {
                for (ResourceLocation component : components) {
                    taggedComponents.add(tag + "+" + component);
                }
                return this.addToComponent(components);
            };
        }
    }

    private static final class RecordingStoryBoard implements StoryBoardEntry {
        private final List<String> highlights;

        private RecordingStoryBoard(List<String> highlights) {
            this.highlights = highlights;
        }

        @Override
        public PonderStoryBoard getBoard() {
            return EMPTY;
        }

        @Override
        public String getNamespace() {
            return "test";
        }

        @Override
        public ResourceLocation getSchematicLocation() {
            return ResourceLocation.fromNamespaceAndPath("test", "board");
        }

        @Override
        public ResourceLocation getComponent() {
            return ResourceLocation.fromNamespaceAndPath("test", "component");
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
            highlights.add(tag.toString());
            return this;
        }

        @Override
        public StoryBoardEntry highlightTags(ResourceLocation... tags) {
            for (ResourceLocation tag : tags) {
                highlights.add(tag.toString());
            }
            return this;
        }

        @Override
        public StoryBoardEntry highlightAllTags() {
            return this;
        }
    }

    private static final class NoopTag implements TagBuilder {
        private static final NoopTag INSTANCE = new NoopTag();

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
}
