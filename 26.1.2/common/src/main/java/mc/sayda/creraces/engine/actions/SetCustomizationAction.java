package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.DataValue;
import mc.sayda.creraces.engine.EntitySelector;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RaceIncidents;
import mc.sayda.creraces.race.RaceRegistry;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.Objects;

/**
 * Sets a "customization" of the player to "value", or removes it. Updates addons and stats if it's
 * one of the race's own.
 */
public class SetCustomizationAction implements ActionRegistry.RaceAction {
    private final String key;
    @Nullable
    private final DataValue value;
    private final EntitySelector entity;

    public SetCustomizationAction(String key, @Nullable DataValue value, EntitySelector entity) {
        this.key = key;
        this.value = value;
        this.entity = entity;
    }

    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        if (!(entity.resolve(player, target) instanceof Player subject)) {
            return true;
        }
        Object resolved = value != null ? value.resolve(player, target, slot, interactPos) : null;
        if (value != null && resolved == null) {
            return false;
        }
        String newValue = resolved != null ? String.valueOf(resolved) : null;
        DataUtils.getVariables(subject).ifPresent(vars -> {
            // Some races run this every second
            if (Objects.equals(vars.getCustomizations().get(key), newValue)) {
                return;
            }
            vars.setCustomization(key, newValue);
            if (subject instanceof ServerPlayer serverPlayer && definesKey(RaceRegistry.get(vars.getRace()))) {
                RaceIncidents.applyCustomizationChange(serverPlayer);
            }
            BoundaryHandler.resyncVariables(subject, subject);
        });
        return true;
    }

    /** Others don't affect addons or stats. */
    private boolean definesKey(@Nullable Race race) {
        return race != null && race.customization().stream().anyMatch(cust -> cust.id().equals(key));
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("set_customization"), json -> {
            String operation = GsonHelper.getAsString(json, "operation", "set");
            if (!operation.equals("set") && !operation.equals("remove")) {
                throw new IllegalArgumentException("unknown operation '" + operation + "' (set, remove)");
            }
            DataValue value = operation.equals("set") ? DataValue.fromJson(json, "value", DataValue.DataType.STRING)
                    : null;
            if (operation.equals("set") && value == null) {
                throw new IllegalArgumentException("needs a \"value\"");
            }
            return new SetCustomizationAction(GsonHelper.getAsString(json, "customization"), value,
                    EntitySelector.fromJson(json, EntitySelector.SELF));
        });
    }
}
