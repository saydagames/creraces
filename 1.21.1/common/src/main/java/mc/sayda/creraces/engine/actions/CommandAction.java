package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.TrustedCommands;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.regex.Pattern;

/**
 * Runs a server command as the caster. "@s" and "@t" become the UUIDs of the caster and target.
 * "permission_level" only works for commands in TrustedCommands.
 */
public class CommandAction implements ActionRegistry.RaceAction {
    public static final ResourceLocation ID = CreRaces.id("command");

    private static final int OPERATOR_PERMISSION_LEVEL = 4;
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
        if (player.level().isClientSide() || commandTemplate.isEmpty()) {
            return true;
        }

        // UUIDs work for mobs too, and can't be used to inject a selector
        String command = SELF.matcher(commandTemplate).replaceAll(player.getUUID().toString());
        if (target != null) {
            command = TARGET.matcher(command).replaceAll(target.getUUID().toString());
        }

        CommandSourceStack source = player.createCommandSourceStack();
        if (permissionLevel >= 0 && TrustedCommands.allows(commandTemplate, permissionLevel)) {
            source = source.withPermission(permissionLevel);
        } else if (runAsOp) {
            // Operators keep level 4, everyone else gets 0
            int grantedLevel = source.hasPermission(OPERATOR_PERMISSION_LEVEL) ? OPERATOR_PERMISSION_LEVEL : 0;
            source = source.withPermission(grantedLevel);
        }
        if (runAtEntity) {
            source = source.withPosition(player.position()).withRotation(player.getRotationVector());
        }
        if (silent) {
            source = source.withSuppressedOutput();
        }

        player.getServer().getCommands().performPrefixedCommand(source, command);
        return true;
    }
}
