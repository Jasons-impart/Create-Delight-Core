package io.github.jasonsimpart.mixin.tetra;

import io.github.jasonsimpart.compat.tetra.TetraHoloGuiBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/**
 * Tetra 6.13.0 hologram item list pagination. Mutil 1.21.1-6.3.1 is absent from
 * the offline compile classpath, so GUI access goes through the reflection
 * bridge (verified against tetra-1.21.1-6.13.0.jar and mutil-1.21.1-6.3.1.jar).
 * Client-only: registered in the mixins.json "client" section.
 */
@Pseudo
@Mixin(targets = "se.mickelus.tetra.items.modular.impl.holo.gui.craft.item.HoloItemsGui", remap = false)
public abstract class HoloItemsGuiPaginationMixin {
    @Unique
    private static final int CREATEDelightCore$PAGE_SIZE = 7;
    @Unique
    private static final int CREATEDelightCore$CONTROL_Y = 100;

    @Unique
    private List<Object> createdelightcore$pageEntries = Collections.emptyList();
    @Unique
    private int createdelightcore$currentPage;
    @Unique
    private int createdelightcore$pageCount = 1;
    @Unique
    private boolean createdelightcore$showingItemList = true;
    @Unique
    private Object createdelightcore$previousPageButton;
    @Unique
    private Object createdelightcore$nextPageButton;
    @Unique
    private Object createdelightcore$pageLabel;

    @Inject(
            method = "<init>(IIIILjava/util/function/Consumer;Ljava/util/function/Consumer;Ljava/lang/Runnable;)V",
            at = @At("RETURN"),
            remap = false,
            require = 1
    )
    private void createdelightcore$addPageControls(int x, int y, int width, int height,
                                                   Consumer<String> onItemSelect,
                                                   Consumer<String> onSlotSelect,
                                                   Runnable onMaterialsClick,
                                                   CallbackInfo ci) {
        if (!TetraHoloGuiBridge.isAvailable()) {
            return;
        }
        Object previousPageButton = TetraHoloGuiBridge.createPageButton(
                -32, CREATEDelightCore$CONTROL_Y, 16, 12, "<",
                () -> createdelightcore$changePage(-1));
        Object nextPageButton = TetraHoloGuiBridge.createPageButton(
                32, CREATEDelightCore$CONTROL_Y, 16, 12, ">",
                () -> createdelightcore$changePage(1));
        Object pageLabel = TetraHoloGuiBridge.createPageLabel(
                0, CREATEDelightCore$CONTROL_Y + 2, "");
        if (previousPageButton == null || nextPageButton == null || pageLabel == null) {
            return;
        }
        TetraHoloGuiBridge.attachTopCenter(previousPageButton);
        TetraHoloGuiBridge.addChild(this, previousPageButton);
        TetraHoloGuiBridge.attachTopCenter(nextPageButton);
        TetraHoloGuiBridge.addChild(this, nextPageButton);
        TetraHoloGuiBridge.attachTopCenter(pageLabel);
        TetraHoloGuiBridge.addChild(this, pageLabel);
        this.createdelightcore$previousPageButton = previousPageButton;
        this.createdelightcore$nextPageButton = nextPageButton;
        this.createdelightcore$pageLabel = pageLabel;
        createdelightcore$setControlsVisible(false);
    }

    @ModifyVariable(
            method = "createItem(Lse/mickelus/tetra/items/modular/impl/holo/gui/craft/HolosphereEntryData;I)Lse/mickelus/tetra/items/modular/impl/holo/gui/craft/item/HoloItemGui;",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0,
            remap = false,
            require = 1
    )
    private int createdelightcore$usePageLocalIndex(int index) {
        if (!TetraHoloGuiBridge.isAvailable()) {
            return index;
        }
        return Math.floorMod(index, CREATEDelightCore$PAGE_SIZE);
    }

    @Inject(
            method = "loadEntries(Ljava/util/List;)V",
            at = @At("RETURN"),
            remap = false,
            require = 1
    )
    private void createdelightcore$collectEntries(List<?> entries, CallbackInfo ci) {
        if (!TetraHoloGuiBridge.isAvailable()) {
            return;
        }
        Object container = TetraHoloGuiBridge.getItemContainer(this);
        if (container == null) {
            return;
        }
        List<?> children = TetraHoloGuiBridge.getChildren(container);
        if (children == null) {
            return;
        }
        List<Object> pageEntries = new ArrayList<>(children.size());
        pageEntries.addAll(children);
        this.createdelightcore$pageEntries = pageEntries;
        this.createdelightcore$pageCount = Math.max(1,
                (this.createdelightcore$pageEntries.size() + CREATEDelightCore$PAGE_SIZE - 1)
                        / CREATEDelightCore$PAGE_SIZE);
        this.createdelightcore$currentPage = Math.min(
                this.createdelightcore$currentPage,
                this.createdelightcore$pageCount - 1);
        createdelightcore$applyPage();
    }

    @Inject(
            method = "changeItem(Ljava/lang/String;)V",
            at = @At("RETURN"),
            remap = false,
            require = 1
    )
    private void createdelightcore$updateControlsForSelection(String key, CallbackInfo ci) {
        if (!TetraHoloGuiBridge.isAvailable()) {
            return;
        }
        this.createdelightcore$showingItemList = key == null;
        if (this.createdelightcore$showingItemList) {
            createdelightcore$restoreCurrentPage();
        } else {
            createdelightcore$setControlsVisible(false);
        }
    }

    @Unique
    private void createdelightcore$changePage(int offset) {
        if (!TetraHoloGuiBridge.isAvailable()) {
            return;
        }
        int nextPage = Math.max(0, Math.min(
                this.createdelightcore$pageCount - 1,
                this.createdelightcore$currentPage + offset));
        if (nextPage != this.createdelightcore$currentPage) {
            this.createdelightcore$currentPage = nextPage;
            createdelightcore$applyPage();
        }
    }

    @Unique
    private void createdelightcore$applyPage() {
        if (!TetraHoloGuiBridge.isAvailable()) {
            return;
        }
        if (!this.createdelightcore$showingItemList) {
            createdelightcore$setControlsVisible(false);
            return;
        }
        int firstEntry = this.createdelightcore$currentPage * CREATEDelightCore$PAGE_SIZE;
        int lastEntry = Math.min(
                firstEntry + CREATEDelightCore$PAGE_SIZE,
                this.createdelightcore$pageEntries.size());
        for (int index = 0; index < this.createdelightcore$pageEntries.size(); index++) {
            Object entry = this.createdelightcore$pageEntries.get(index);
            boolean onCurrentPage = index >= firstEntry && index < lastEntry;
            TetraHoloGuiBridge.setVisible(entry, onCurrentPage);
        }
        createdelightcore$updateControls();
    }

    @Unique
    private void createdelightcore$restoreCurrentPage() {
        if (!TetraHoloGuiBridge.isAvailable()) {
            return;
        }
        int firstEntry = this.createdelightcore$currentPage * CREATEDelightCore$PAGE_SIZE;
        int lastEntry = Math.min(
                firstEntry + CREATEDelightCore$PAGE_SIZE,
                this.createdelightcore$pageEntries.size());
        for (int index = 0; index < this.createdelightcore$pageEntries.size(); index++) {
            Object entry = this.createdelightcore$pageEntries.get(index);
            boolean onCurrentPage = index >= firstEntry && index < lastEntry;
            TetraHoloGuiBridge.setVisible(entry, onCurrentPage);
            if (onCurrentPage) {
                // HoloItemGui#setVisible stops its active show animation and delegates to
                // GuiElement. During a detail -> list transition this otherwise leaves
                // restored entries visible but transparent until another page refresh.
                // Mutil 1.21.1-6.3.1 GuiElement#setOpacity(float) exists (verified via javap).
                TetraHoloGuiBridge.setOpacity(entry, 1.0F);
            }
        }
        createdelightcore$updateControls();
    }

    @Unique
    private void createdelightcore$updateControls() {
        if (!TetraHoloGuiBridge.isAvailable()
                || this.createdelightcore$previousPageButton == null
                || this.createdelightcore$nextPageButton == null
                || this.createdelightcore$pageLabel == null) {
            return;
        }
        boolean showControls = this.createdelightcore$pageCount > 1;
        createdelightcore$setControlsVisible(showControls);
        TetraHoloGuiBridge.setEnabled(
                this.createdelightcore$previousPageButton,
                this.createdelightcore$currentPage > 0);
        TetraHoloGuiBridge.setEnabled(
                this.createdelightcore$nextPageButton,
                this.createdelightcore$currentPage + 1 < this.createdelightcore$pageCount);
        TetraHoloGuiBridge.setString(
                this.createdelightcore$pageLabel,
                (this.createdelightcore$currentPage + 1) + " / " + this.createdelightcore$pageCount);
    }

    @Unique
    private void createdelightcore$setControlsVisible(boolean visible) {
        if (!TetraHoloGuiBridge.isAvailable()) {
            return;
        }
        if (this.createdelightcore$previousPageButton != null) {
            TetraHoloGuiBridge.setVisible(this.createdelightcore$previousPageButton, visible);
        }
        if (this.createdelightcore$nextPageButton != null) {
            TetraHoloGuiBridge.setVisible(this.createdelightcore$nextPageButton, visible);
        }
        if (this.createdelightcore$pageLabel != null) {
            TetraHoloGuiBridge.setVisible(this.createdelightcore$pageLabel, visible);
        }
    }
}
