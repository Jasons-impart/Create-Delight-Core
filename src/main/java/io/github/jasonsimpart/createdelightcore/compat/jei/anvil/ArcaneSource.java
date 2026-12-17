package io.github.jasonsimpart.createdelightcore.compat.jei.anvil;

import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.world.item.Item;

/** Constructor arguments identify Iron's four operations without expanding their item lists. */
public interface ArcaneSource {
    enum Kind { SCROLL, IMBUE, ORB, RING }
    record Data(Kind kind, Item tool, Item orb, AbstractSpell spell, int level) {}
    Data createdelightcore$arcaneData();
}
