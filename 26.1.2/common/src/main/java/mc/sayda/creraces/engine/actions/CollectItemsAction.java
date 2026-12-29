package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.AreaShape;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.List;

/** Teleports items in an area to the caster's feet. */
@SuppressWarnings("null")
public class CollectItemsAction implements ActionRegistry.RaceAction {
    private final AreaShape area;

    private CollectItemsAction(AreaShape area) {
        this.area = area;
    }

    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        if (player.level().isClientSide()) {
            return true;
        }
        AreaShape.Placed placed = area.place(player, target, slot, interactPos, CreRacesConfig.AOE_MAX_RADIUS.get());
        if (placed == null) {
            return false;
        }
        // A dot's bounds are too small, so use the whole blocks
        List<ItemEntity> items = player.level().getEntitiesOfClass(ItemEntity.class, placed.bounds().inflate(1),
                item -> placed.contains(item.position()));
        for (ItemEntity item : items) {
            item.teleportTo(player.getX(), player.getY(), player.getZ());
            item.setNoPickUpDelay();
        }
        return !items.isEmpty();
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("collect_items"), json ->
                new CollectItemsAction(AreaShape.fromJson(json, 3.0)));
    }
}
