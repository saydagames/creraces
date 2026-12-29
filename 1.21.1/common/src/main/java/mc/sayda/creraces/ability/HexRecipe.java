package mc.sayda.creraces.ability;

import mc.sayda.creraces.item.ScrollItem;
import mc.sayda.creraces.item.SpellGlyphItem;
import mc.sayda.creraces.registry.ModItems;
import mc.sayda.creraces.spellcraft.ComponentKind;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

/**
 * A research table recipe: a hex grid pattern of essences and what it writes.
 *
 * @param positioned whether the cells must sit at their exact q,r coordinates; otherwise only the
 * shape matters
 */
public record HexRecipe(Result result, Map<HexPos, EssenceType> pattern, boolean positioned) {

    /** What a recipe writes: an ability onto an ability scroll, or an area or function onto an empty spell glyph. */
    public sealed interface Result permits AbilityResult, ComponentResult {
        /** Whether this result can be written onto {@code blank}. */
        boolean fits(ItemStack blank);

        /** The empty item to write on. */
        ItemStack blank();

        ItemStack create();

        /** Whether {@code written} came from this recipe. */
        boolean wrote(ItemStack written);
    }

    public record AbilityResult(ResourceLocation ability, int level) implements Result {
        @Override
        public boolean fits(ItemStack blank) {
            return ScrollItem.isEmptyScroll(blank);
        }

        @Override
        public ItemStack blank() {
            return new ItemStack(ModItems.ABILITY_SCROLL.get());
        }

        @Override
        public ItemStack create() {
            return ScrollItem.create(ability, level);
        }

        @Override
        public boolean wrote(ItemStack written) {
            return written.getItem() instanceof ScrollItem && ability.equals(ScrollItem.abilityOf(written));
        }
    }

    public record ComponentResult(ComponentKind kind, ResourceLocation component) implements Result {
        @Override
        public boolean fits(ItemStack blank) {
            return SpellGlyphItem.isEmptyGlyph(blank);
        }

        @Override
        public ItemStack blank() {
            return new ItemStack(ModItems.SPELL_GLYPH.get());
        }

        @Override
        public ItemStack create() {
            return SpellGlyphItem.create(kind, component);
        }

        @Override
        public boolean wrote(ItemStack written) {
            return SpellGlyphItem.holds(written, kind, component);
        }
    }

    /** Moves the pattern so its smallest q and r are 0. */
    public static Map<HexPos, EssenceType> normalize(Map<HexPos, EssenceType> raw) {
        if (raw.isEmpty()) return raw;
        int minQ = raw.keySet().stream().mapToInt(HexPos::q).min().orElse(0);
        int minR = raw.keySet().stream().mapToInt(HexPos::r).min().orElse(0);
        Map<HexPos, EssenceType> out = new HashMap<>();
        for (Map.Entry<HexPos, EssenceType> e : raw.entrySet()) {
            out.put(new HexPos(e.getKey().q() - minQ, e.getKey().r() - minR), e.getValue());
        }
        return out;
    }

    /** {@code grid} must be the raw grid, not a normalized one. */
    public boolean matches(Map<HexPos, EssenceType> grid) {
        return positioned ? pattern.equals(grid) : pattern.equals(normalize(grid));
    }

    /** The pattern as drawn in the research table and JEI, centred unless it is positioned. */
    public Map<HexPos, EssenceType> gridPattern() {
        return positioned ? pattern : centred(pattern);
    }

    private static Map<HexPos, EssenceType> centred(Map<HexPos, EssenceType> pattern) {
        if (pattern.isEmpty()) {
            return pattern;
        }
        int minQ = Integer.MAX_VALUE, maxQ = Integer.MIN_VALUE;
        int minR = Integer.MAX_VALUE, maxR = Integer.MIN_VALUE;
        for (HexPos pos : pattern.keySet()) {
            minQ = Math.min(minQ, pos.q()); maxQ = Math.max(maxQ, pos.q());
            minR = Math.min(minR, pos.r()); maxR = Math.max(maxR, pos.r());
        }
        int baseOffQ = Math.round((minQ + maxQ) / 2.0f);
        int baseOffR = Math.round((minR + maxR) / 2.0f);

        // Try the computed centre, then nearby offsets
        int[] deltas = {0, -1, 1, -2, 2};
        for (int dq : deltas) {
            for (int dr : deltas) {
                Map<HexPos, EssenceType> candidate = shifted(pattern, baseOffQ + dq, baseOffR + dr);
                if (candidate.keySet().stream().allMatch(HexPos::isOnGrid)) {
                    return candidate;
                }
            }
        }
        // Larger than the grid, centre it as well as possible
        return shifted(pattern, baseOffQ, baseOffR);
    }

    private static Map<HexPos, EssenceType> shifted(Map<HexPos, EssenceType> pattern, int offQ, int offR) {
        Map<HexPos, EssenceType> out = new HashMap<>();
        for (Map.Entry<HexPos, EssenceType> entry : pattern.entrySet()) {
            out.put(new HexPos(entry.getKey().q() - offQ, entry.getKey().r() - offR), entry.getValue());
        }
        return out;
    }
}
