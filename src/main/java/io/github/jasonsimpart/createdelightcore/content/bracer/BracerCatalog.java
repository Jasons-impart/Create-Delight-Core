package io.github.jasonsimpart.createdelightcore.content.bracer;

import com.google.gson.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraftforge.fml.ModList;
import java.util.*;
import static net.minecraft.util.GsonHelper.*;
import static io.github.jasonsimpart.createdelightcore.content.bracer.BracerRecipe.*;

final class BracerCatalog {
    private static String key(JsonObject object) {
        String key = getAsString(object, "id");
        if (!key.matches("[a-z0-9_.-]{1,48}")) throw new JsonSyntaxException("Invalid id " + key);
        return key;
    }

    static BracerRecipe parse(ResourceLocation id, JsonObject root, boolean server) {
        if (!ID.equals(id) || getAsInt(root, "schema_version") != 1)
            throw new JsonSyntaxException("Invalid catalog path or version: " + id);
        var groups = new HashSet<String>();
        var items = new HashSet<String>();
        var tools = new LinkedHashMap<String, Tool>();
        var sync = root.deepCopy();
        for (var entry : getAsJsonArray(sync, "categories")) {
            var c = entry.getAsJsonObject();
            String category = key(c), name = getAsString(c, "name");
            String selection = getAsString(c, "selection");
            if (!groups.add(category) || !Set.of("auto","manual").contains(selection))
                throw new JsonSyntaxException("Invalid category " + category);
            var group = new Group(category, name, getAsString(c, "heading", name), selection.equals("auto"));
            var iterator = getAsJsonArray(c, "tools").iterator();
            while (iterator.hasNext()) {
                var t = iterator.next().getAsJsonObject();
                String ability = "createdelightcore:" + category + "/" + key(t);
                if (!getAsBoolean(t, "enabled", true) || (server && t.has("requires")
                        && !ModList.get().isLoaded(getAsString(t, "requires")))) {
                    iterator.remove();
                    continue;
                }
                try {
                    String item = getAsString(t, "item"), adapter = getAsString(t, "adapter");
                    var icon = getAsItem(t, "item");
                    boolean selectable = getAsBoolean(t, "selectable", !group.auto());
                    boolean gui = getAsBoolean(t, "gui", false);
                    boolean search = adapter.equals("nature") || adapter.equals("explorer");
                    boolean wrench = adapter.equals("create") || adapter.equals("refurbished_furniture");
                    String required = switch (adapter) {
                        case "create" -> "create:wrench";
                        case "refurbished_furniture" -> "refurbished_furniture:wrench";
                        case "vanilla" -> "minecraft:compass";
                        case "bumblezone_honey" -> "the_bumblezone:honey_compass";
                        case "nature" -> "naturescompass:naturescompass";
                        case "explorer" -> "explorerscompass:explorerscompass";
                        case "display_only" -> item;
                        default -> throw new JsonSyntaxException("Unknown adapter " + adapter);
                    };
                    if (icon == Items.AIR || !required.equals(item) || !items.add(icon.builtInRegistryHolder().key().location().toString())
                            || tools.containsKey(ability) || gui != search || group.auto() != wrench
                            || (wrench && !category.equals("wrench")) || (selectable && (wrench || adapter.equals("display_only"))))
                        throw new JsonSyntaxException("Duplicate or incompatible item, selection, gui or adapter: " + item);
                    boolean forge = false;
                    if (t.has("capabilities")) for (var cap : getAsJsonArray(t, "capabilities")) {
                        if (!adapter.equals("create") || !cap.getAsString().equals("forge_wrench"))
                            throw new JsonSyntaxException("Unsupported capability " + cap);
                        forge = true;
                    }
                    tools.put(ability, new Tool(group, ability, icon, adapter, getAsString(t,"name",""),
                            getAsString(t,"description",""), selectable, gui, getAsBoolean(t,"projection",true),
                            getAsInt(t,"priority",0), forge, t.has("hud") ? hud(getAsJsonObject(t,"hud")) : null));
                } catch (RuntimeException e) {
                    throw new JsonSyntaxException("Bracer tool " + ability + ": " + e.getMessage(), e);
                }
            }
        }
        String payload = sync.toString();
        if (payload.length() > 262144) throw new JsonSyntaxException("Catalog exceeds sync limit");
        return new BracerRecipe(id, List.copyOf(tools.values()), payload);
    }

    private static Hud hud(JsonObject h) {
        if (!getAsBoolean(h,"enabled",true)) return null;
        String renderer = getAsString(h,"renderer","item");
        if (!Set.of("item","meteorite").contains(renderer)) throw new JsonSyntaxException("Unknown renderer " + renderer);
        Panel panel = null;
        if (h.has("panel")) {
            var p = getAsJsonObject(h,"panel");
            String source = getAsString(p,"source"), side = getAsString(p,"side");
            int width = getAsInt(p,"width",105);
            float scale = getAsFloat(p,"scale",.85f);
            if (!Set.of("structure","biome","item").contains(source) || !Set.of("left","right").contains(side)
                    || width < 1 || width > 4096 || !(scale > 0 && scale <= 2))
                throw new JsonSyntaxException("Invalid panel source, side, width or scale");
            var rows = rows(p,"rows",source);
            panel = new Panel(source, side, width, scale, rows, p.has("pending_rows") ? rows(p,"pending_rows",source) : rows);
        }
        return new Hud(getAsInt(h,"order",0),renderer,getAsBoolean(h,"active_only",false),panel);
    }

    private static List<List<String>> rows(JsonObject panel, String key, String source) {
        var result = new ArrayList<List<String>>();
        for (var element : getAsJsonArray(panel,key)) {
            var pair = element.getAsJsonArray();
            if (pair.size() != 2) throw new JsonSyntaxException(key + " requires left/right pairs");
            for (var cell : pair) {
                String field = cell.getAsString();
                if (Set.of("","name","durability","max_damage").contains(field) || field.startsWith("text:")) continue;
                if (source.equals("item") || !Set.of("status","target","coordinates","distance","radius_label","radius").contains(field))
                    throw new JsonSyntaxException("Unknown HUD field " + field);
            }
            result.add(List.of(pair.get(0).getAsString(),pair.get(1).getAsString()));
        }
        return List.copyOf(result);
    }
}
