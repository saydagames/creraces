package mc.sayda.creraces.client;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.EssenceType;
import mc.sayda.creraces.item.EssenceBucketItem;
import mc.sayda.creraces.item.SpellGlyphItem;
import mc.sayda.creraces.item.SpellPageItem;
import mc.sayda.creraces.item.SpiritCompassItem;
import mc.sayda.creraces.item.ThermometerItem;
import mc.sayda.creraces.spellcraft.ComponentKind;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.Optional;

/** Properties and tint sources for the item models in assets/creraces/items. Registered by each loader. */
public final class ItemModelTypes {
    private ItemModelTypes() {
    }

    /** The needle's angle from 0 to 1. */
    public record SpiritCompassAngle() implements RangeSelectItemModelProperty {
        public static final Identifier ID = CreRaces.id("spirit_compass");
        public static final MapCodec<SpiritCompassAngle> MAP_CODEC = MapCodec.unit(new SpiritCompassAngle());

        @Override
        public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
            return SpiritCompassItem.needleAngle(stack, level, owner);
        }

        @Override
        public MapCodec<SpiritCompassAngle> type() {
            return MAP_CODEC;
        }
    }

    /** The thermometer's stage from 0 to 1, in quarters. */
    public record ThermometerStage() implements RangeSelectItemModelProperty {
        public static final Identifier ID = CreRaces.id("thermometer");
        public static final MapCodec<ThermometerStage> MAP_CODEC = MapCodec.unit(new ThermometerStage());

        @Override
        public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
            return ThermometerItem.stage(stack, level, owner);
        }

        @Override
        public MapCodec<ThermometerStage> type() {
            return MAP_CODEC;
        }
    }

    /** "area" or "function". Null for an empty glyph. */
    public record SpellGlyphKind() implements SelectItemModelProperty<String> {
        public static final Identifier ID = CreRaces.id("spell_glyph_kind");
        public static final SelectItemModelProperty.Type<SpellGlyphKind, String> TYPE =
                SelectItemModelProperty.Type.create(MapCodec.unit(new SpellGlyphKind()), Codec.STRING);

        @Nullable
        @Override
        public String get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner, int seed,
                ItemDisplayContext displayContext) {
            ComponentKind kind = SpellGlyphItem.kindOf(stack);
            return kind != null ? kind.id() : null;
        }

        @Override
        public Codec<String> valueCodec() {
            return Codec.STRING;
        }

        @Override
        public SelectItemModelProperty.Type<SpellGlyphKind, String> type() {
            return TYPE;
        }
    }

    /**
     * The glyph's area or function as {@code "<namespace>:<area|function>/<path>"}, for giving a
     * single one its own texture.
     */
    public record SpellGlyphComponent() implements SelectItemModelProperty<String> {
        public static final Identifier ID = CreRaces.id("spell_glyph_component");
        public static final SelectItemModelProperty.Type<SpellGlyphComponent, String> TYPE =
                SelectItemModelProperty.Type.create(MapCodec.unit(new SpellGlyphComponent()), Codec.STRING);

        @Nullable
        @Override
        public String get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner, int seed,
                ItemDisplayContext displayContext) {
            ComponentKind kind = SpellGlyphItem.kindOf(stack);
            Identifier component = SpellGlyphItem.componentOf(stack);
            if (kind == null || component == null) {
                return null;
            }
            return component.getNamespace() + ":" + kind.id() + "/" + component.getPath();
        }

        @Override
        public Codec<String> valueCodec() {
            return Codec.STRING;
        }

        @Override
        public SelectItemModelProperty.Type<SpellGlyphComponent, String> type() {
            return TYPE;
        }
    }

    public record SpellPageWritten() implements ConditionalItemModelProperty {
        public static final Identifier ID = CreRaces.id("spell_page_written");
        public static final MapCodec<SpellPageWritten> MAP_CODEC = MapCodec.unit(new SpellPageWritten());

        @Override
        public boolean get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner, int seed,
                ItemDisplayContext displayContext) {
            return !SpellPageItem.isEmptyPage(stack);
        }

        @Override
        public MapCodec<SpellPageWritten> type() {
            return MAP_CODEC;
        }
    }

    /** The named essence's colour, or the bucket's. White for none. */
    public record EssenceTint(Optional<EssenceType> essence) implements ItemTintSource {
        public static final Identifier ID = CreRaces.id("essence");
        public static final MapCodec<EssenceTint> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                EssenceType.CODEC.optionalFieldOf("essence").forGetter(EssenceTint::essence)
        ).apply(i, EssenceTint::new));

        @Override
        public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
            EssenceType type = essence.orElseGet(() -> EssenceBucketItem.getEssenceType(stack));
            return type != null ? ARGB.opaque(type.getColor()) : -1;
        }

        @Override
        public MapCodec<EssenceTint> type() {
            return MAP_CODEC;
        }
    }
}
