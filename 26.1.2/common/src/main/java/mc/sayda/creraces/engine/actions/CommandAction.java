package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.TrustedCommands;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.regex.Pattern;

/**
 * Runs a server command as the caster. "@s" and "@t" become the UUIDs of the caster and target.
 * "permission_level" only works for commands in TrustedCommands.
 */
public class CommandAction implements ActionRegistry.RaceAction {
    public static final Identifier ID = CreRaces.id("command");

    private static final Pattern SELF = Pattern.compile("@s(?!\\[)");
    private static final Pattern TARGET = Pattern.compile("@t(?!\\[)");

    private final String commandTemplate;
    private final boolean runAsOp;
    private final boolean runAtEntity;
    private final int permissionLevel;
    private final boolean silent;

    public CommandAction(String commandTemplate, boolean runAsOp, boolean runAtEntity, int permissionLevel,
            boolean silent) {
        this.commandTemplate = commandTemplate;
        this.runAsOp = runAsOp;
        this.runAtEntity = runAtEntity;
        this.permissionLevel = permissionLevel;
        this.silent = silent;
    }

    public static void register() {
        ActionRegistry.register(ID, json -> new CommandAction(
                GsonHelper.getAsString(json, "command", ""),
                GsonHelper.getAsBoolean(json, "as_op", false),
                GsonHelper.getAsBoolean(json, "at_entity", false),
                GsonHelper.getAsInt(json, "permission_level", -1),
                GsonHelper.getAsBoolean(json, "silent", false)));
    }

    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        if (!(player instanceof ServerPlayer serverPlayer) || commandTemplate.isEmpty()) {
            return true;
        }

        // UUIDs work for mobs too, and can't be used to inject a selector
        String command = SELF.matcher(commandTemplate).replaceAll(player.getUUID().toString());
        if (target != null) {
            command = TARGET.matcher(command).replaceAll(target.getUUID().toString());
        }

        CommandSourceStack source = serverPlayer.createCommandSourceStack();
        if (permissionLevel >= 0 && TrustedCommands.allows(commandTemplate, permissionLevel)) {
            source = source.withPermission(TrustedCommands.atLevel(permissionLevel));
        } else if (runAsOp) {
            // Operators keep level 4, everyone else gets 0
            boolean operator = source.permissions().hasPermission(Permissions.COMMANDS_OWNER);
            source = source.withPermission(operator ? LevelBasedPermissionSet.OWNER : LevelBasedPermissionSet.ALL);
        }
        if (runAtEntity) {
            source = source.withPosition(player.position()).withRotation(player.getRotationVector());
        }
        if (silent) {
            source = source.withSuppressedOutput();
        }

        serverPlayer.level().getServer().getCommands().performPrefixedCommand(source, command);
        return true;
    }
}
