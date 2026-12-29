package mc.sayda.creraces.registry;

import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilityRegistry;
import mc.sayda.creraces.ability.EssenceRegistry;
import mc.sayda.creraces.ability.EssenceType;
import mc.sayda.creraces.block.FairyStairsBlock;
import mc.sayda.creraces.item.EssenceBucketItem;
import mc.sayda.creraces.item.FairyStairsItem;
import mc.sayda.creraces.item.ScrollItem;
import mc.sayda.creraces.item.SpellGlyphItem;
import mc.sayda.creraces.item.SpellPageItem;
import mc.sayda.creraces.item.UmbrellaItem;
import mc.sayda.creraces.spellcraft.ComponentKind;
import mc.sayda.creraces.spellcraft.SpellcraftingData;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class ModTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(CreRaces.MODID,
            Registries.CREATIVE_MODE_TAB);

    public static final RegistrySupplier<CreativeModeTab> MAIN_TAB = TABS.register("tab_1_main",
            () -> CreativeTabRegistry.create(builder -> builder
                    .icon(() -> new ItemStack(ModItems.DRYAD_SAPLING_ITEM.get()))
                    .title(Component.translatable("itemGroup.creraces.main"))
                    .displayItems((parameters, output) -> {
                        for (RegistrySupplier<Item> itemSupplier : ModItems.ITEMS) {
                            Item item = itemSupplier.get();
                            // These have their own tabs
                            if (item instanceof ScrollItem || isSpellcastingItem(item) || isEssenceItem(item)) continue;
                            if (item instanceof FairyStairsItem) {
                                fairyStairs().forEach(output::accept);
                                continue;
                            }
                            if (item instanceof UmbrellaItem umbrella) {
                                umbrella.colorVariants().forEach(output::accept);
                                continue;
                            }
                            output.accept(item);
                            if (item instanceof BlockItem block
                                    && block.getBlock().defaultBlockState().hasProperty(ModBlocks.FRUITING)) {
                                output.accept(fruiting(item));
                            }
                        }
                    })));

    public static final RegistrySupplier<CreativeModeTab> SCROLLS_TAB = TABS.register("tab_2_scrolls",
            () -> CreativeTabRegistry.create(builder -> {
                withTabsBefore(builder, MAIN_TAB.getId());
                builder.icon(() -> new ItemStack(ModItems.ABILITY_SCROLL.get()))
                    .title(Component.translatable("itemGroup.creraces.scrolls"))
                    .displayItems((parameters, output) -> {
                        // The blank scroll, then one for each ability
                        output.accept(ModItems.ABILITY_SCROLL.get());
                        AbilityRegistry.getAll().forEach(ability -> output.accept(ScrollItem.create(ability.id())));
                    });
            }));

    public static final RegistrySupplier<CreativeModeTab> SPELLCASTING_TAB = TABS.register("tab_3_spellcasting",
            () -> CreativeTabRegistry.create(builder -> {
                withTabsBefore(builder, SCROLLS_TAB.getId());
                builder.icon(() -> new ItemStack(ModItems.SPELLBOOK.get()))
                    .title(Component.translatable("itemGroup.creraces.spellcasting"))
                    .displayItems((parameters, output) -> {
                        // Tools, then the empty page and premade spells, then the empty glyph and written ones
                        spellcastingTools().forEach(output::accept);
                        SpellcraftingData data = SpellcraftingData.current();
                        output.accept(ModItems.SPELL_PAGE.get());
                        data.premadeSpellIds().forEach(id -> output.accept(SpellPageItem.createPremade(id)));
                        output.accept(ModItems.SPELL_GLYPH.get());
                        data.areas().forEach(area ->
                                output.accept(SpellGlyphItem.create(ComponentKind.AREA, area.id())));
                        data.functions().forEach(function ->
                                output.accept(SpellGlyphItem.create(ComponentKind.FUNCTION, function.id())));
                    });
            }));

    public static final RegistrySupplier<CreativeModeTab> ESSENCE_TAB = TABS.register("tab_4_essence",
            () -> CreativeTabRegistry.create(builder -> {
                withTabsBefore(builder, SPELLCASTING_TAB.getId());
                builder.icon(() -> new ItemStack(EssenceRegistry.BOTTLES.get(EssenceType.ARCANE).get()))
                    .title(Component.translatable("itemGroup.creraces.essence"))
                    .displayItems((parameters, output) -> {
                        for (EssenceType type : EssenceType.values()) {
                            output.accept(EssenceRegistry.SHARDS.get(type).get());
                            output.accept(EssenceRegistry.BOTTLES.get(type).get());
                            output.accept(EssenceBucketItem.of(type, null));
                            output.accept(EssenceRegistry.CLUSTER_ITEMS.get(type).get());
                            output.accept(EssenceRegistry.VORTEX_ITEMS.get(type).get());
                        }
                        output.accept(ModItems.ESSENCE_BELT.get());
                        output.accept(ModItems.ESSENCE_CAULDRON_ITEM.get());
                    });
            }));

    // Sorts this tab after the one with the id. Uses reflection, since only Forge's builder has the
    // method. Fabric sorts tabs by registry path, hence the names tab_1_ to tab_4_
    private static void withTabsBefore(CreativeModeTab.Builder builder, ResourceLocation id) {
        try {
            builder.getClass().getMethod("withTabsBefore", ResourceLocation[].class)
                    .invoke(builder, (Object) new ResourceLocation[] {id});
        } catch (ReflectiveOperationException ignored) {
        }
    }

    /**
     * Tools only for spellcasting. The research table, ink and quill, and cloning template are also
     * for ability scrolls and stay in the main tab.
     */
    private static List<Item> spellcastingTools() {
        List<Item> tools = new ArrayList<>(List.of(ModItems.SPELLCRAFTING_TABLE_ITEM.get(), ModItems.SPELLBOOK.get(),
                ModItems.CHALK.get()));
        ModItems.COLORED_CHALK.values().forEach(chalk -> tools.add(chalk.get()));
        tools.add(ModItems.ERASER.get());
        tools.add(ModItems.SPELL_STONE_ITEM.get());
        return tools;
    }

    private static boolean isSpellcastingItem(Item item) {
        return item instanceof SpellPageItem || item instanceof SpellGlyphItem || spellcastingTools().contains(item);
    }

    /** All planks, both ways round. */
    private static List<ItemStack> fairyStairs() {
        List<ItemStack> stairs = new ArrayList<>();
        for (Holder<Item> planks : BuiltInRegistries.ITEM.getTagOrEmpty(ItemTags.PLANKS)) {
            if (planks.value() instanceof BlockItem block) {
                for (FairyStairsBlock.Side side : FairyStairsBlock.Side.values()) {
                    stairs.add(FairyStairsItem.create(block.getBlock(), side, 1));
                }
            }
        }
        return stairs;
    }

    private static boolean isEssenceItem(Item item) {
        for (EssenceType type : EssenceType.values()) {
            if (EssenceRegistry.SHARDS.get(type).get() == item) return true;
            if (EssenceRegistry.BOTTLES.get(type).get() == item) return true;
            if (EssenceRegistry.CLUSTER_ITEMS.get(type).get() == item) return true;
            if (EssenceRegistry.VORTEX_ITEMS.get(type).get() == item) return true;
        }
        return item == ModItems.ESSENCE_BELT.get()
            || item == ModItems.ESSENCE_CAULDRON_ITEM.get()
            || item == ModItems.ESSENCE_BUCKET.get();
    }

    public static void register() {
        TABS.register();
    }

    /** A flowering block that already has fruit. */
    private static ItemStack fruiting(Item item) {
        ItemStack stack = new ItemStack(item);
        CompoundTag state = new CompoundTag();
        state.putString(ModBlocks.FRUITING.getName(), "true");
        stack.getOrCreateTag().put(BlockItem.BLOCK_STATE_TAG, state);
        stack.setHoverName(Component.translatable(item.getDescriptionId() + ".fruiting")
                .withStyle(style -> style.withItalic(false)));
        return stack;
    }
}
