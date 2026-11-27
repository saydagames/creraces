package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.BodyManager;
import mc.sayda.creraces.entity.BodyEntity;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Tells the caster's bodies to "follow" them or "stay" where they are, or to "toggle" between the
 * two. It commands the target, one of the caster's bodies, or every body with "all". A toggle
 * gives them all the opposite of what the first one was doing.
 */
@SuppressWarnings("null")
public class CommandBodyAction implements ActionRegistry.RaceAction {
    private enum Mode { FOLLOW, STAY, TOGGLE }

    private final Mode mode;
    private final boolean all;

    private CommandBodyAction(Mode mode, boolean all) {
        this.mode = mode;
        this.all = all;
    }

    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        if (player.level().isClientSide()) {
            return true;
        }
        List<BodyEntity> bodies;
        if (all) {
            bodies = BodyManager.bodiesOf(player);
        } else if (target instanceof BodyEntity body && body.isOwnedBy(player)) {
            bodies = List.of(body);
        } else {
            bodies = List.of();
        }
        if (bodies.isEmpty()) {
            return false;
        }
        boolean follow = switch (mode) {
            case FOLLOW -> true;
            case STAY -> false;
            case TOGGLE -> !bodies.get(0).isFollowing();
        };
        bodies.forEach(body -> body.setFollowing(follow));
        player.displayClientMessage(Component.translatable(follow ? "msg.creraces.body.follow" : "msg.creraces.body.stay"), true);
        return true;
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("command_body"), json -> {
            String name = GsonHelper.getAsString(json, "mode", "toggle");
            Mode mode = switch (name) {
                case "follow" -> Mode.FOLLOW;
                case "stay" -> Mode.STAY;
                case "toggle" -> Mode.TOGGLE;
                default -> throw new IllegalArgumentException("unknown mode '" + name + "' (follow, stay, toggle)");
            };
            return new CommandBodyAction(mode, GsonHelper.getAsBoolean(json, "all", false));
        });
    }
}
