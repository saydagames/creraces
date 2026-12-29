package mc.sayda.creraces.registry;

import dev.architectury.registry.menu.MenuRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.item.EssenceBeltItem;
import mc.sayda.creraces.world.inventory.EssenceBeltMenu;
import mc.sayda.creraces.world.inventory.LevitationStoneMenu;
import mc.sayda.creraces.world.inventory.QuestBoardMenu;
import mc.sayda.creraces.world.inventory.RaceInventoryMenu;
import mc.sayda.creraces.world.inventory.ResearchTableMenu;
import mc.sayda.creraces.world.inventory.RunicAltarMenu;
import mc.sayda.creraces.world.inventory.RunicControlPanelMenu;
import mc.sayda.creraces.world.inventory.RunicPillarMenu;
import mc.sayda.creraces.world.inventory.ShopMenu;
import mc.sayda.creraces.world.inventory.SpellStoneMenu;
import mc.sayda.creraces.world.inventory.SpellcraftingTableMenu;
import mc.sayda.creraces.world.inventory.TinkerersWorkshopMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

public class ModMenuTypes {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(CreRaces.MODID, Registries.MENU);

    public static final RegistrySupplier<MenuType<ResearchTableMenu>> RESEARCH_TABLE = MENUS.register("research_table",
            () -> MenuRegistry.ofExtended((syncId, inventory, buf) -> new ResearchTableMenu(syncId, inventory, buf)));

    public static final RegistrySupplier<MenuType<SpellcraftingTableMenu>> SPELLCRAFTING_TABLE =
            MENUS.register("spellcrafting_table",
            () -> MenuRegistry.ofExtended((syncId, inventory, buf) ->
                    new SpellcraftingTableMenu(syncId, inventory, buf)));

    public static final RegistrySupplier<MenuType<SpellStoneMenu>> SPELL_STONE = MENUS.register("spell_stone",
            () -> MenuRegistry.ofExtended((syncId, inventory, buf) -> new SpellStoneMenu(syncId, inventory, buf)));

    public static final RegistrySupplier<MenuType<LevitationStoneMenu>> LEVITATION_STONE = MENUS.register(
            "levitation_stone",
            () -> MenuRegistry.ofExtended((syncId, inventory, buf) -> new LevitationStoneMenu(syncId, inventory, buf)));

    public static final RegistrySupplier<MenuType<QuestBoardMenu>> QUEST_BOARD = MENUS.register("quest_board",
            () -> MenuRegistry.ofExtended((syncId, inventory, buf) -> new QuestBoardMenu(syncId, inventory, buf)));

    public static final RegistrySupplier<MenuType<ShopMenu>> SHOP = MENUS.register("shop",
            () -> MenuRegistry.ofExtended((syncId, inventory, buf) -> new ShopMenu(syncId, inventory, buf)));

    public static final RegistrySupplier<MenuType<RunicAltarMenu>> RUNIC_ALTAR = MENUS.register("runic_altar",
            () -> MenuRegistry.ofExtended((syncId, inventory, buf) -> new RunicAltarMenu(syncId, inventory, buf)));

    public static final RegistrySupplier<MenuType<RunicPillarMenu>> RUNIC_PILLAR = MENUS.register("runic_pillar",
            () -> MenuRegistry.ofExtended((syncId, inventory, buf) -> new RunicPillarMenu(syncId, inventory, buf)));

    public static final RegistrySupplier<MenuType<RunicControlPanelMenu>> RUNIC_CONTROL_PANEL = MENUS.register(
            "runic_control_panel",
            () -> MenuRegistry.ofExtended(
                    (syncId, inventory, buf) -> new RunicControlPanelMenu(syncId, inventory, buf)));

    public static final RegistrySupplier<MenuType<TinkerersWorkshopMenu>> TINKERERS_WORKSHOP = MENUS.register(
            "tinkerers_workshop",
            () -> MenuRegistry.ofExtended(
                    (syncId, inventory, buf) -> new TinkerersWorkshopMenu(syncId, inventory, buf)));

    public static final RegistrySupplier<MenuType<EssenceBeltMenu>> ESSENCE_BELT = MENUS.register("essence_belt",
            () -> MenuRegistry.ofExtended((syncId, inventory, buf) -> new EssenceBeltMenu(
                    syncId, inventory,
                    EssenceBeltItem.loadInventory(ItemStack.EMPTY,
                            inventory.player.level().registryAccess()),
                    ItemStack.EMPTY)));

    public static final RegistrySupplier<MenuType<RaceInventoryMenu>> RACE_INVENTORY = MENUS.register("race_inventory",
            () -> MenuRegistry.ofExtended(RaceInventoryMenu::fromNetwork));

    public static void register() {
        MENUS.register();
    }
}
