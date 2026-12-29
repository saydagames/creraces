package mc.sayda.creraces.registry;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.serialization.Codec;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import mc.sayda.creraces.CreRaces;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.minecraft.world.level.gamerules.GameRuleType;
import net.minecraft.world.level.gamerules.GameRuleTypeVisitor;

public class ModGameRules {
    public static final DeferredRegister<GameRule<?>> GAME_RULES = DeferredRegister.create(CreRaces.MODID,
            Registries.GAME_RULE);

    public static final RegistrySupplier<GameRule<Boolean>> RULE_RACEGRIEFING =
            registerBoolean("race_griefing", GameRuleCategory.PLAYER, true);

    // Synced to clients by MinecraftServerGameRuleMixin
    public static final RegistrySupplier<GameRule<Boolean>> SPIRIT_FLAME_VISIBLE =
            registerBoolean("spirit_flame_visible", GameRuleCategory.MISC, true);

    /** Whether race actions can change terrain. Always false on the client. */
    public static boolean allowsRaceGriefing(Level level) {
        return level instanceof ServerLevel serverLevel && serverLevel.getGameRules().get(RULE_RACEGRIEFING.get());
    }

    private static RegistrySupplier<GameRule<Boolean>> registerBoolean(String name, GameRuleCategory category,
            boolean defaultValue) {
        return GAME_RULES.register(name, () -> new GameRule<>(category, GameRuleType.BOOL, BoolArgumentType.bool(),
                GameRuleTypeVisitor::visitBoolean, Codec.BOOL, value -> value ? 1 : 0, defaultValue,
                FeatureFlagSet.of()));
    }

    public static void register() {
        GAME_RULES.register();
    }
}
