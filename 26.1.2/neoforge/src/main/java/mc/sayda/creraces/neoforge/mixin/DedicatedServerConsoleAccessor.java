package mc.sayda.creraces.neoforge.mixin;

import net.minecraft.server.ConsoleInput;
import net.minecraft.server.dedicated.DedicatedServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

/** Queue of console commands, for LegacyMigrationHooks. */
@Mixin(DedicatedServer.class)
public interface DedicatedServerConsoleAccessor {
    @Accessor("consoleInput")
    List<ConsoleInput> creraces$getConsoleInput();
}
