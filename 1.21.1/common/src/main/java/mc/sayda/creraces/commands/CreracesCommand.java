package mc.sayda.creraces.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.Ability;
import mc.sayda.creraces.ability.AbilityManager;
import mc.sayda.creraces.ability.AbilityRegistry;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.network.SyncAbilitiesPacket;
import mc.sayda.creraces.network.SyncRacesPacket;
import mc.sayda.creraces.race.MirrorAccess;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RaceIncidents;
import mc.sayda.creraces.race.RaceManager;
import mc.sayda.creraces.race.RaceRegistry;
import mc.sayda.creraces.race.RaceRoster;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;

/** The /creraces command. See also {@link PocketCommands}, {@link TerritoryCommands} and {@link SpellCommands}. */
@SuppressWarnings("null")
public class CreracesCommand {
    private static final Random RANDOM = new Random();

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("creraces")
                .then(Commands.literal("help")
                        .executes(ctx -> executeHelp(ctx.getSource())))
                .then(openScreenCommand("hud", BoundaryHandler::sendOpenHUDEditor))
                .then(openScreenCommand("abilities", BoundaryHandler::sendOpenSkillWheel))
                .then(openScreenCommand("team", BoundaryHandler::sendOpenTeamGUI))
                .then(TerritoryCommands.territory())
                .then(TerritoryCommands.clan())
                .then(openScreenCommandWithTarget("select", BoundaryHandler::sendOpenSelection))
                .then(openScreenCommandWithTarget("mirror", player -> MirrorAccess.open(player, true)))
                .then(openScreenCommandWithTarget("debug", BoundaryHandler::sendOpenDebug))
                .then(Commands.literal("reset")
                        .requires(CreracesCommand::isOp)
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(ctx -> executeReset(ctx.getSource(),
                                        EntityArgument.getPlayer(ctx, "target"))))
                        .executes(ctx -> runForSelf(ctx, player -> executeReset(ctx.getSource(), player))))
                .then(Commands.literal("setrace")
                        .requires(CreracesCommand::isOp)
                        .then(Commands.argument("target", EntityArgument.player())
                                .then(Commands.argument("race", ResourceLocationArgument.id())
                                        .suggests(CreracesCommand::suggestRaces)
                                        .executes(ctx -> executeSet(ctx.getSource(),
                                                EntityArgument.getPlayer(ctx, "target"),
                                                ResourceLocationArgument.getId(ctx, "race"))))))
                .then(Commands.literal("grant")
                        .requires(CreracesCommand::isOp)
                        .then(Commands.argument("target", EntityArgument.player())
                                .then(Commands.literal("all")
                                        .executes(ctx -> executeGrantAll(ctx.getSource(),
                                                EntityArgument.getPlayer(ctx, "target"))))
                                .then(Commands.argument("ability", ResourceLocationArgument.id())
                                        .suggests(CreracesCommand::suggestAbilities)
                                        .executes(ctx -> executeGrant(ctx.getSource(),
                                                EntityArgument.getPlayer(ctx, "target"),
                                                ResourceLocationArgument.getId(ctx, "ability"))))))
                .then(Commands.literal("revoke")
                        .requires(CreracesCommand::isOp)
                        .then(Commands.argument("target", EntityArgument.player())
                                .then(Commands.literal("all")
                                        .executes(ctx -> executeRevokeAll(ctx.getSource(),
                                                EntityArgument.getPlayer(ctx, "target"))))
                                .then(Commands.argument("ability", ResourceLocationArgument.id())
                                        .suggests(CreracesCommand::suggestUnlockedAbilities)
                                        .executes(ctx -> executeRevoke(ctx.getSource(),
                                                EntityArgument.getPlayer(ctx, "target"),
                                                ResourceLocationArgument.getId(ctx, "ability"))))))
                .then(Commands.literal("setrandom")
                        .requires(CreracesCommand::isOp)
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(ctx -> executeSetRandom(ctx.getSource(),
                                        EntityArgument.getPlayer(ctx, "target"))))
                        .executes(ctx -> runForSelf(ctx, player -> executeSetRandom(ctx.getSource(), player))))
                .then(Commands.literal("reload")
                        .requires(CreracesCommand::isOp)
                        .executes(ctx -> executeReload(ctx.getSource())))
                .then(Commands.literal("refresh")
                        .executes(ctx -> executeRefresh(ctx.getSource())))
                .then(Commands.literal("transfer")
                        .then(Commands.literal("coins")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                                .executes(ctx -> executeTransferCoins(ctx.getSource(),
                                                        EntityArgument.getPlayer(ctx, "target"),
                                                        IntegerArgumentType.getInteger(ctx, "amount")))))))
                .then(Commands.literal("total")
                        .executes(ctx -> executeTotal(ctx.getSource())))
                .then(Commands.literal("modify")
                        .requires(CreracesCommand::isOp)
                        .then(Commands.argument("target", EntityArgument.player())
                                .then(Commands.argument("variable", StringArgumentType.word())
                                        .suggests(CreracesCommand::suggestVariables)
                                        .then(Commands.argument("value", StringArgumentType.word())
                                                .suggests(CreracesCommand::suggestValues)
                                                .executes(ctx -> executeModify(ctx.getSource(),
                                                        EntityArgument.getPlayer(ctx, "target"),
                                                        StringArgumentType.getString(ctx, "variable"),
                                                        StringArgumentType.getString(ctx, "value")))))))
                .then(PocketCommands.pocket())
                .then(SpellCommands.spell()));

        dispatcher.register(Commands.literal("raceteam")
                .executes(ctx -> runForSelf(ctx, player -> openScreen(player, BoundaryHandler::sendOpenTeamGUI))));
    }

    static boolean isOp(CommandSourceStack source) {
        return source.hasPermission(2);
    }

    /** Does nothing from the console. */
    static int runForSelf(CommandContext<CommandSourceStack> ctx, ToIntFunction<ServerPlayer> command) {
        ServerPlayer player = ctx.getSource().getPlayer();
        return player == null ? 0 : command.applyAsInt(player);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> openScreenCommand(String name,
            Consumer<ServerPlayer> screenSender) {
        return Commands.literal(name)
                .executes(ctx -> runForSelf(ctx, player -> openScreen(player, screenSender)));
    }

    /** Like {@link #openScreenCommand}, but operators can pick another player. */
    private static LiteralArgumentBuilder<CommandSourceStack> openScreenCommandWithTarget(String name,
            Consumer<ServerPlayer> screenSender) {
        return openScreenCommand(name, screenSender)
                .then(Commands.argument("target", EntityArgument.player())
                        .requires(CreracesCommand::isOp)
                        .executes(ctx -> openScreen(EntityArgument.getPlayer(ctx, "target"), screenSender)));
    }

    private static int openScreen(ServerPlayer player, Consumer<ServerPlayer> screenSender) {
        screenSender.accept(player);
        return 1;
    }

    private static int executeHelp(CommandSourceStack source) {
        boolean isOp = isOp(source);

        source.sendSuccess(() -> Component.translatable("help.creraces.header").withStyle(ChatFormatting.GOLD), false);

        sendHelp(source, "/creraces hud", "help.creraces.hud");
        sendHelp(source, "/creraces abilities", "help.creraces.abilities");
        sendHelp(source, "/creraces select" + (isOp ? " [player]" : ""), "help.creraces.selection");
        sendHelp(source, "/creraces mirror" + (isOp ? " [player]" : ""), "help.creraces.mirror");
        sendHelp(source, "/creraces debug" + (isOp ? " [player]" : ""), "help.creraces.debug");
        sendHelp(source, "/creraces team", "help.creraces.team");
        sendHelp(source, "/creraces territory", "help.creraces.territory");
        sendHelp(source, "/creraces clan", "help.creraces.clan");
        sendHelp(source, "/creraces pocket <invite|join|leave|list|kick|revoke>", "help.creraces.pocket");
        sendHelp(source, "/creraces refresh", "help.creraces.refresh");
        sendHelp(source, "/creraces transfer coins <player> <amount>", "help.creraces.transfer");
        sendHelp(source, "/creraces total", "help.creraces.total");

        if (isOp) {
            sendHelp(source, "/creraces reset <player>", "help.creraces.reset");
            sendHelp(source, "/creraces setrace <player> <id>", "help.creraces.setrace");
            sendHelp(source, "/creraces setrandom <player>", "help.creraces.setrandom");
            sendHelp(source, "/creraces grant <player> <ability|all>", "help.creraces.grant");
            sendHelp(source, "/creraces revoke <player> <ability|all>", "help.creraces.revoke");
            sendHelp(source, "/creraces modify <player> <var> <val>", "help.creraces.modify");
            sendHelp(source, "/creraces reload", "help.creraces.reload");
            sendHelp(source, "/creraces pocket goto <index>", "help.creraces.pocket_goto");
            sendHelp(source, "/creraces territory race unclaim <race_id>", "help.creraces.territory_race_unclaim");
            sendHelp(source, "/creraces territory chunk unclaim <x> <z>", "help.creraces.territory_chunk_unclaim");
            sendHelp(source, "/creraces territory chunk info <x> <z>", "help.creraces.territory_chunk_info");
        }

        return 1;
    }

    private static void sendHelp(CommandSourceStack source, String command, String descKey) {
        source.sendSuccess(() -> Component.literal(command)
                .withStyle(ChatFormatting.AQUA)
                .append(Component.translatable(descKey).withStyle(ChatFormatting.WHITE)), false);
    }

    private static int executeTransferCoins(CommandSourceStack source, ServerPlayer target, int amount) {
        ServerPlayer sender = source.getPlayer();
        if (sender == null) {
            return 0;
        }
        if (sender == target) {
            source.sendFailure(Component.translatable("msg.creraces.transfer.self"));
            return 0;
        }
        IPlayerVariables from = DataUtils.getVariables(sender).orElse(null);
        IPlayerVariables to = DataUtils.getVariables(target).orElse(null);
        if (from == null || to == null) {
            return 0;
        }
        if (from.getCoins() < amount) {
            source.sendFailure(Component.translatable("msg.creraces.transfer.not_enough", (long) from.getCoins()));
            return 0;
        }
        from.setCoins(from.getCoins() - amount);
        from.sync(sender);
        to.setCoins(to.getCoins() + amount);
        to.sync(target);
        source.sendSuccess(() -> Component.translatable("msg.creraces.transfer.sent", amount, target.getDisplayName()),
                false);
        target.sendSystemMessage(Component.translatable("msg.creraces.transfer.received", amount,
                sender.getDisplayName()));
        return amount;
    }

    /** Players per race, including offline ones, sorted by count. */
    private static int executeTotal(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        RaceRoster roster = RaceRoster.get(server);
        Map<ResourceLocation, Integer> online = new HashMap<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ResourceLocation race = DataUtils.getVariables(player).map(IPlayerVariables::getRace).orElse(null);
            if (race == null) {
                race = RaceRegistry.NONE;
            }
            // Update the players that are online
            roster.record(player.getUUID(), race);
            if (!race.equals(RaceRegistry.NONE)) {
                online.merge(race, 1, Integer::sum);
            }
        }

        Map<ResourceLocation, Integer> counts = roster.counts();
        if (counts.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("msg.creraces.total.empty"), false);
            return 0;
        }
        int total = counts.values().stream().mapToInt(Integer::intValue).sum();
        source.sendSuccess(() -> Component.translatable("msg.creraces.total.header", total)
                .withStyle(ChatFormatting.GOLD), false);
        counts.entrySet().stream()
                .sorted(Map.Entry.<ResourceLocation, Integer>comparingByValue().reversed()
                        .thenComparing(entry -> entry.getKey().toString()))
                .forEach(entry -> {
                    Race race = RaceRegistry.get(entry.getKey());
                    Component name = race != null ? race.name() : Component.literal(entry.getKey().toString());
                    int onlineCount = online.getOrDefault(entry.getKey(), 0);
                    source.sendSuccess(() -> Component.translatable("msg.creraces.total.line",
                            name, entry.getValue(), onlineCount), false);
                });
        return total;
    }

    private static int executeReset(CommandSourceStack source, ServerPlayer target) {
        RaceIncidents.transformPlayer(target, RaceRegistry.NONE);
        source.sendSuccess(() -> Component.literal("Reset race for " + target.getGameProfile().getName()), true);
        return 1;
    }

    private static int executeSet(CommandSourceStack source, ServerPlayer target, ResourceLocation raceId) {
        // Ids without a namespace parse as minecraft:, so try ours too
        ResourceLocation actualId = raceId;
        if (raceId.getNamespace().equals("minecraft") && RaceRegistry.get(raceId) == null) {
            actualId = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, raceId.getPath());
        }

        Race race = RaceRegistry.get(actualId);
        if (race == null) {
            source.sendFailure(Component.literal("Unknown race: " + actualId).withStyle(ChatFormatting.RED));
            return 0;
        }

        RaceIncidents.transformPlayer(target, race.id());
        source.sendSuccess(() -> Component.translatable("cmd.creraces.set_success",
                race.name(), target.getGameProfile().getName()), true);
        return 1;
    }

    private static int executeGrant(CommandSourceStack source, ServerPlayer target, ResourceLocation abilityId) {
        return DataUtils.getVariables(target).map(vars -> {
            if (AbilityRegistry.get(abilityId) == null) {
                source.sendFailure(Component.literal("Unknown ability: " + abilityId).withStyle(ChatFormatting.RED));
                return 0;
            }

            vars.unlockAbility(abilityId);
            BoundaryHandler.resyncVariables(target, target);

            source.sendSuccess(() -> Component.literal("Granted " + abilityId + " to " + target.getGameProfile()
                    .getName())
                    .withStyle(ChatFormatting.GREEN), true);
            return 1;
        }).orElse(0);
    }

    private static int executeRevoke(CommandSourceStack source, ServerPlayer target, ResourceLocation abilityId) {
        return DataUtils.getVariables(target).map(vars -> {
            vars.revokeAbility(abilityId);
            // Updates slots and open menus
            RaceIncidents.refreshPlayer(target);

            source.sendSuccess(() -> Component.literal("Revoked " + abilityId + " from " + target.getGameProfile()
                    .getName())
                    .withStyle(ChatFormatting.YELLOW), true);
            return 1;
        }).orElse(0);
    }

    private static int executeGrantAll(CommandSourceStack source, ServerPlayer target) {
        return DataUtils.getVariables(target).map(vars -> {
            List<ResourceLocation> abilities = AbilityRegistry.getAll().stream().map(Ability::id).toList();
            abilities.forEach(vars::unlockAbility);
            BoundaryHandler.resyncVariables(target, target);

            source.sendSuccess(() -> Component.literal("Granted all " + abilities.size() + " abilities to "
                    + target.getGameProfile().getName()).withStyle(ChatFormatting.GREEN), true);
            return abilities.size();
        }).orElse(0);
    }

    private static int executeRevokeAll(CommandSourceStack source, ServerPlayer target) {
        return DataUtils.getVariables(target).map(vars -> {
            // Revoking changes the set
            List<ResourceLocation> unlocked = List.copyOf(vars.getUnlockedAbilities());
            unlocked.forEach(vars::revokeAbility);
            RaceIncidents.refreshPlayer(target);

            source.sendSuccess(() -> Component.literal("Revoked all " + unlocked.size() + " abilities from "
                    + target.getGameProfile().getName()).withStyle(ChatFormatting.YELLOW), true);
            return unlocked.size();
        }).orElse(0);
    }

    private static int executeSetRandom(CommandSourceStack source, ServerPlayer target) {
        List<Race> races = RaceRegistry.getAll().stream()
                .filter(Race::selectable)
                .toList();
        if (races.isEmpty())
            return 0;

        Race randomRace = races.get(RANDOM.nextInt(races.size()));
        return executeSet(source, target, randomRace.id());
    }

    private static int executeReload(CommandSourceStack source) {
        source.sendSuccess(() -> Component.translatable("cmd.creraces.reloading")
                .withStyle(ChatFormatting.YELLOW), true);

        List<String> ids = new ArrayList<>(source.getServer().getPackRepository().getSelectedIds());

        // reloadResources() is async, so sync to clients once it's done
        source.getServer().reloadResources(ids).thenRunAsync(() -> {
            CreRaces.LOGGER.info("Reload finished, sending the new race and ability data to players");

            SyncRacesPacket racePacket = RaceManager.createSyncPacket();
            SyncAbilitiesPacket abilityPacket = AbilityManager.createSyncPacket();

            List<ServerPlayer> players = source.getServer().getPlayerList().getPlayers();
            for (ServerPlayer player : players) {
                BoundaryHandler.syncRacesToPlayer(player, racePacket);
                BoundaryHandler.syncAbilitiesToPlayer(player, abilityPacket);
            }

            // The cached wiki text may be outdated
            BoundaryHandler.broadcastClearCache();

            source.sendSuccess(() -> Component.translatable("cmd.creraces.reloaded")
                    .withStyle(ChatFormatting.GREEN), true);
            CreRaces.LOGGER.info("Sent reloaded data to {} players", players.size());
        }, source.getServer());

        return 1;
    }

    private static int executeModify(CommandSourceStack source, ServerPlayer target, String variable, String value) {
        return DataUtils.getVariables(target).map(vars -> {
            String varLower = variable.toLowerCase(Locale.ROOT);
            String normalizedValue = value.toLowerCase(Locale.ROOT);

            // modify only takes numbers
            if (normalizedValue.equals("true"))
                normalizedValue = "1.0";
            else if (normalizedValue.equals("false"))
                normalizedValue = "0.0";

            boolean core = switch (varLower) {
                case "mana", "energy", "grit", "rage", "karma", "ap", "ad", "ah", "cr", "coins", "faith",
                        "soul", "spirit", "minibuild",
                        "a1", "a2", "a3", "a4", "a5",
                        "c1", "c2", "c3", "c4", "c5" -> true;
                default -> false;
            };

            try {
                switch (varLower) {
                    case "mana" -> vars.setMana(Double.parseDouble(normalizedValue));
                    case "energy" -> vars.setEnergy(Double.parseDouble(normalizedValue));
                    case "grit" -> vars.setGrit(Double.parseDouble(normalizedValue));
                    case "rage" -> vars.setRage(Double.parseDouble(normalizedValue));
                    case "karma" -> vars.setKarma(Double.parseDouble(normalizedValue));
                    case "ap" -> vars.setAp(Double.parseDouble(normalizedValue));
                    case "ad" -> vars.setAd(Double.parseDouble(normalizedValue));
                    case "ah" -> vars.setAh(Double.parseDouble(normalizedValue));
                    case "cr" -> vars.setCr(Double.parseDouble(normalizedValue));
                    case "coins" -> vars.setCoins(Double.parseDouble(normalizedValue));
                    case "faith" -> vars.setFaith(Math.max(0, Double.parseDouble(normalizedValue)));
                    case "soul" -> vars.setSoul(Double.parseDouble(normalizedValue));
                    case "morphed" -> vars.setMorphed(normalizedValue.equals("1.0"));
                    case "spirit" -> {
                        vars.setInSpiritRealm(normalizedValue.equals("1.0"));
                        BoundaryHandler.resyncForAllTrackers(target);
                        BoundaryHandler.resyncVariables(target, target);
                    }
                    case "minibuild" -> vars.setMiniBuild(normalizedValue.equals("1.0"));
                    case "gstate" -> vars.setGState(Integer.parseInt(normalizedValue));
                    case "gstate_preference" -> vars.setGStatePreference(Integer.parseInt(normalizedValue));
                    case "a1", "a2", "a3", "a4", "a5" -> {
                        ResourceLocation id = abilityInSlot(vars, varLower);
                        if (id != null)
                            vars.setPersistentState(id, Double.parseDouble(normalizedValue));
                    }
                    case "c1", "c2", "c3", "c4", "c5" -> {
                        ResourceLocation id = abilityInSlot(vars, varLower);
                        if (id != null)
                            vars.setCooldown(id, (int) Double.parseDouble(normalizedValue));
                    }
                    default -> {
                        ResourceLocation stateId = varLower.startsWith("state:") ? parseStateId(varLower) : null;
                        if (stateId != null) {
                            vars.setPersistentState(stateId, Double.parseDouble(normalizedValue));
                        } else {
                            vars.setCustomization(varLower, value);
                        }
                    }
                }
            } catch (NumberFormatException e) {
                source.sendFailure(Component.literal("Invalid number: " + value));
                return 0;
            }

            RaceIncidents.refreshPlayer(target);

            ChatFormatting color = core ? ChatFormatting.GREEN : ChatFormatting.AQUA;
            source.sendSuccess(() -> Component.literal("Modified " + variable + " to " + value
                    + " for " + target.getGameProfile().getName()).withStyle(color), true);
            return 1;
        }).orElse(0);
    }

    /** "a3" and "c3" both mean the ability in slot A3. */
    private static ResourceLocation abilityInSlot(IPlayerVariables vars, String slotKey) {
        return vars.getAbilityInSlot(AbilitySlot.valueOf("A" + slotKey.charAt(1)));
    }

    /** "state:foo" means creraces:foo, "state:mod:foo" is used as is. */
    private static ResourceLocation parseStateId(String variable) {
        String subKey = variable.substring("state:".length());
        if (!subKey.contains(":")) {
            subKey = CreRaces.MODID + ":" + subKey;
        }
        return ResourceLocation.tryParse(subKey);
    }

    private static int executeRefresh(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null)
            return 0;

        RaceIncidents.refreshPlayer(player);
        source.sendSuccess(() -> Component.literal("Refreshed racial state.").withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    static CompletableFuture<Suggestions> suggestRaces(CommandContext<CommandSourceStack> context,
            SuggestionsBuilder builder) {
        RaceRegistry.getAll().stream().filter(Race::selectable).forEach(race -> builder.suggest(race.id().toString()));
        return builder.buildFuture();
    }

    private static CompletableFuture<Suggestions> suggestAbilities(CommandContext<CommandSourceStack> context,
            SuggestionsBuilder builder) {
        AbilityRegistry.getAll().forEach(ability -> builder.suggest(ability.id().toString()));
        return builder.buildFuture();
    }

    private static CompletableFuture<Suggestions> suggestUnlockedAbilities(CommandContext<CommandSourceStack> context,
            SuggestionsBuilder builder) {
        try {
            ServerPlayer target = EntityArgument.getPlayer(context, "target");
            DataUtils.getVariables(target).ifPresent(
                    vars -> vars.getUnlockedAbilities().forEach(id -> builder.suggest(id.toString())));
        } catch (Exception ignored) {
            // The selector doesn't match anyone yet
        }
        return builder.buildFuture();
    }

    private static CompletableFuture<Suggestions> suggestVariables(CommandContext<CommandSourceStack> context,
            SuggestionsBuilder builder) {
        List.of("mana", "energy", "grit", "rage", "karma", "ap", "ad", "ah", "cr", "coins", "faith", "soul",
                "gstate", "gstate_preference", "morphed", "spirit", "minibuild").forEach(builder::suggest);

        // Slot states (a1-a5) and cooldowns (c1-c5)
        List.of("a1", "a2", "a3", "a4", "a5", "c1", "c2", "c3", "c4", "c5").forEach(builder::suggest);

        try {
            ServerPlayer target = EntityArgument.getPlayer(context, "target");
            DataUtils.getVariables(target).ifPresent(vars -> vars.getCustomizations().keySet()
                    .forEach(builder::suggest));
        } catch (Exception ignored) {
            // The selector doesn't match anyone yet
        }

        return builder.buildFuture();
    }

    private static CompletableFuture<Suggestions> suggestValues(CommandContext<CommandSourceStack> context,
            SuggestionsBuilder builder) {
        String variable = StringArgumentType.getString(context, "variable").toLowerCase(Locale.ROOT);

        if (variable.equals("gstate") || variable.equals("gstate_preference")) {
            // 0 is Masculine, 1 Feminine and 2 Automatic, which only gstate can be
            builder.suggest("0");
            builder.suggest("1");
            if (variable.equals("gstate")) {
                builder.suggest("2");
            }
        } else if (variable.equals("morphed") || variable.equals("spirit") || variable.equals("minibuild")) {
            builder.suggest("true");
            builder.suggest("false");
        }
        return builder.buildFuture();
    }
}
