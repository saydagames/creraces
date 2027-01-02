package mc.sayda.creraces.block.entity;

import mc.sayda.creraces.block.DonationBoxBlock;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.faith.Believers;
import mc.sayda.creraces.faith.Blessings;
import mc.sayda.creraces.faith.Faith;
import mc.sayda.creraces.faith.FaithLedger;
import mc.sayda.creraces.faith.Followers;
import mc.sayda.creraces.faith.LivingConditions;
import mc.sayda.creraces.item.OmamoriItem;
import mc.sayda.creraces.item.currency.CoinItem;
import mc.sayda.creraces.race.RaceFaith;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.registry.ModItems;
import mc.sayda.creraces.registry.ModPoiTypes;
import mc.sayda.creraces.registry.ModSounds;
import mc.sayda.creraces.registry.ModVillagerProfessions;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The shrine side of a donation box. Once a day nearby believers walk over to pray, which gives the
 * owner faith and leaves a coin. Other players can donate for a blessing. <p>
 * The box hires a believing villager as its shrine maiden, or a follower takes the job. On days she
 * works at the box she converts villagers, prayers give more, believers come from further away, and
 * the owner's faith decays less (race:maiden_worked).
 */
@SuppressWarnings("null")
public class DonationBoxBlockEntity extends BlockEntity {
    /** At the same time. */
    private static final int MAX_PILGRIMS = 4;
    /** Believers that take longer than this are stuck. */
    private static final int GIVE_UP_TICKS = 60 * 20;
    private static final int RETRY_TICKS = 60 * 20;
    private static final double ARRIVAL_DISTANCE = 2.5;
    private static final double SPREAD_RADIUS = 16;
    private static final float WALK_SPEED = 0.6f;
    /** From the start of work to the end of the meeting. */
    private static final long PRAYER_START = 2000;
    private static final long PRAYER_END = 11000;
    /** How long believers glow after a sneak-click. */
    private static final int REVEAL_TICKS = 3 * 20;
    /** Shrine maidens work until the meeting starts, like vanilla villagers. */
    private static final long WORK_END = 9000;
    /** How close the maiden has to be to count as working. */
    private static final double DUTY_DISTANCE = 6;
    private static final int CONVERSION_TICKS = 60 * 20;
    /** Like villagers. */
    private static final int MAX_MAIDEN_LEVEL = 5;

    @Nullable
    private UUID owner;
    private String ownerName = "";
    private int storedValue;

    // Saved, or reloading the chunk would reset them
    private long countedDay = -1;
    private int prayersToday;
    private final Map<UUID, Integer> donationsToday = new HashMap<>();
    private final Set<UUID> visitorsToday = new HashSet<>();

    // The shrine maiden, a villager or a following player
    @Nullable
    private UUID maiden;
    private boolean maidenIsPlayer;
    private String maidenName = "";
    private int maidenLevel = 1;
    private long maidenWorkedDay = -1;
    private int conversionsToday;

    // Not saved, walks start over after a reload
    private final Map<UUID, Pilgrim> pilgrims = new HashMap<>();
    private final Map<UUID, Long> resting = new HashMap<>();
    private long nextConversion;

    private record Pilgrim(Mob mob, double conditions, long startedAt) {
    }

    public DonationBoxBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.DONATION_BOX_ENTITY.get(), pos, state);
    }

    @Nullable
    public UUID owner() {
        return owner;
    }

    public int storedValue() {
        return storedValue;
    }

    /** A villager's or a player's UUID, null if the box has no shrine maiden. */
    @Nullable
    public UUID maiden() {
        return maiden;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DonationBoxBlockEntity box) {
        // Spreads the boxes over different ticks
        long phase = level.getGameTime() + pos.hashCode();
        if (level instanceof ServerLevel serverLevel && Math.floorMod(phase, 5) == 0) {
            box.tickPilgrimages(serverLevel, Math.floorMod(phase, 20) == 0);
        }
    }

    private void tickPilgrimages(ServerLevel level, boolean callMore) {
        ServerPlayer ownerPlayer = activeOwner(level.getServer());
        if (ownerPlayer == null && callMore && owner != null
                && level.getServer().getPlayerList().getPlayer(owner) != null) {
            // Online without faith, so their believers may have been let go, the maiden too
            keepMaiden(level);
        }
        long timeOfDay = Math.floorMod(level.getDayTime(), Level.TICKS_PER_DAY);
        if (ownerPlayer == null || timeOfDay < PRAYER_START || timeOfDay >= PRAYER_END) {
            pilgrims.clear();
            return;
        }
        long today = Faith.today(level.getServer());
        startDay(today);
        walkPilgrims(level, today);
        if (callMore) {
            tendShrine(level, today, timeOfDay);
            callBelievers(level, today);
        }
    }

    /** The owner, if online and of a faith race. */
    @Nullable
    private ServerPlayer activeOwner(MinecraftServer server) {
        if (owner == null) {
            return null;
        }
        ServerPlayer player = server.getPlayerList().getPlayer(owner);
        return player != null && RaceFaith.of(player) != null ? player : null;
    }

    private void startDay(long today) {
        if (countedDay != today) {
            countedDay = today;
            prayersToday = 0;
            donationsToday.clear();
            visitorsToday.clear();
            resting.clear();
            conversionsToday = 0;
            setChanged();
        }
    }

    /** Sends out the nearest believers who haven't prayed today. */
    private void callBelievers(ServerLevel level, long today) {
        int room = MAX_PILGRIMS - pilgrims.size();
        int capacity = CreRacesConfig.FAITH_BELIEVERS_PER_SHRINE.get();
        if (capacity >= 0) {
            room = Math.min(room, capacity - prayersToday - pilgrims.size());
        }
        if (room <= 0) {
            return;
        }
        long now = level.getGameTime();
        resting.values().removeIf(until -> until <= now);

        List<Mob> believers = level.getEntitiesOfClass(Mob.class, new AABB(worldPosition).inflate(callingRadius(today)),
                mob -> isOwnBeliever(mob) && !Believers.hasPrayedOn(mob, today) && !pilgrims.containsKey(mob.getUUID())
                        && !resting.containsKey(mob.getUUID()) && !mob.isSleeping() && !isBusy(mob)
                        && !isShrineMaidenAtWork(mob));
        Vec3 center = Vec3.atCenterOf(worldPosition);
        // Believers who turned against the owner give up here
        believers.removeIf(Believers::renounceIfSoured);
        believers.sort(Comparator.comparingDouble(mob -> mob.distanceToSqr(center)));
        for (Mob mob : believers.subList(0, Math.min(room, believers.size()))) {
            // Scored at home, before it sets off
            pilgrims.put(mob.getUUID(), new Pilgrim(mob, LivingConditions.score(mob), now));
            walkOver(mob);
        }
    }

    private void walkPilgrims(ServerLevel level, long today) {
        long now = level.getGameTime();
        Iterator<Pilgrim> iterator = pilgrims.values().iterator();
        while (iterator.hasNext()) {
            Pilgrim pilgrim = iterator.next();
            Mob mob = pilgrim.mob();
            if (mob.isRemoved() || !isOwnBeliever(mob) || Believers.hasPrayedOn(mob, today)
                    || mob.isSleeping() || isBusy(mob)) {
                iterator.remove();
            } else if (hasArrived(mob)) {
                iterator.remove();
                pray(mob, pilgrim.conditions());
            } else if (now - pilgrim.startedAt() > GIVE_UP_TICKS) {
                // Shut in or blocked
                iterator.remove();
                resting.put(mob.getUUID(), now + RETRY_TICKS);
            } else {
                walkOver(mob);
            }
        }
    }

    /** Further on days a maiden worked here. */
    private double callingRadius(long today) {
        int radius = CreRacesConfig.FAITH_SHRINE_RADIUS.get();
        return maidenWorkedDay == today
                ? radius + CreRacesConfig.FAITH_MAIDEN_RADIUS_BONUS.get() * maidenLevel : radius;
    }

    /** Hires a shrine maiden when there is none, and lets her work. Once a second in the prayer hours. */
    public void tendShrine(ServerLevel level, long today, long timeOfDay) {
        if (!keepMaiden(level)) {
            hireMaiden(level);
        }
        Entity worker = timeOfDay < WORK_END ? maidenAtWork(level) : null;
        if (worker == null) {
            return;
        }
        if (worker instanceof Villager villager) {
            maidenLevel = villager.getVillagerData().getLevel();
        }
        if (maidenWorkedDay != today) {
            FaithLedger ledger = FaithLedger.get(level.getServer());
            if (maidenIsPlayer) {
                maidenLevel = playerMaidenLevel(ledger.countWorkDay(maiden, today));
            }
            maidenWorkedDay = today;
            ledger.recordMaidenWork(owner, today);
            setChanged();
        }
        long now = level.getGameTime();
        if (now >= nextConversion && conversionsToday < maidenLevel * CreRacesConfig.FAITH_MAIDEN_CONVERSIONS.get()) {
            nextConversion = now + CONVERSION_TICKS;
            if (preach(level, today)) {
                conversionsToday++;
                setChanged();
            }
        }
    }

    /** Lets a maiden go who left, stopped believing or died. Returns whether the box still has one. */
    private boolean keepMaiden(ServerLevel level) {
        if (maiden == null) {
            return false;
        }
        if (maidenIsPlayer) {
            // Leaving the job or the owner clears this
            if (jobSite().equals(FaithLedger.get(level.getServer()).maidenBox(maiden))) {
                return true;
            }
        } else if (level.getEntity(maiden) instanceof Villager villager) {
            if (holdsJobHere(villager) && !Believers.renounceIfSoured(villager) && isOwnBeliever(villager)) {
                return true;
            }
            if (holdsJobHere(villager)) {
                villager.getBrain().eraseMemory(MemoryModuleType.JOB_SITE);
            }
            releaseJobSite(level);
        } else if (jobSiteTaken(level.getPoiManager())) {
            // Out of reach, but still has the job. Dying would have freed it
            return true;
        }
        clearMaiden();
        return false;
    }

    /** Gives the job to the nearest believer without one, maidens who lost their box first. */
    private void hireMaiden(ServerLevel level) {
        Vec3 center = Vec3.atCenterOf(worldPosition);
        level.getEntitiesOfClass(Villager.class,
                        new AABB(worldPosition).inflate(CreRacesConfig.FAITH_SHRINE_RADIUS.get()),
                        villager -> isOwnBeliever(villager) && canBeHired(villager))
                .stream()
                .min(Comparator.comparing((Villager villager) -> !isShrineMaiden(villager))
                        .thenComparingDouble(villager -> villager.distanceToSqr(center)))
                .ifPresent(villager -> hire(level, villager));
    }

    private void hire(ServerLevel level, Villager villager) {
        // Fails for boxes placed before they were job sites
        if (level.getPoiManager().take(this::isShrineJobSite, (type, pos) -> pos.equals(worldPosition),
                worldPosition, 1).isEmpty()) {
            return;
        }
        villager.getBrain().setMemory(MemoryModuleType.JOB_SITE, jobSite());
        if (!isShrineMaiden(villager)) {
            villager.setVillagerData(villager.getVillagerData()
                    .setProfession(ModVillagerProfessions.SHRINE_MAIDEN.get()));
            villager.refreshBrain(level);
        }
        level.broadcastEntityEvent(villager, EntityEvent.VILLAGER_HAPPY);
        maiden = villager.getUUID();
        maidenIsPlayer = false;
        maidenName = "";
        maidenLevel = villager.getVillagerData().getLevel();
        setChanged();
        ServerPlayer ownerPlayer = activeOwner(level.getServer());
        if (ownerPlayer != null) {
            ownerPlayer.displayClientMessage(Component.translatable("msg.creraces.donation_box.maiden_hired",
                    worldPosition.getX(), worldPosition.getY(), worldPosition.getZ())
                    .withStyle(ChatFormatting.GOLD), false);
        }
    }

    /** Jobless, or a Shrine Maiden who lost her box. Not one already on her way to another job. */
    private static boolean canBeHired(Villager villager) {
        Brain<Villager> brain = villager.getBrain();
        if (brain.hasMemoryValue(MemoryModuleType.JOB_SITE)
                || brain.hasMemoryValue(MemoryModuleType.POTENTIAL_JOB_SITE)) {
            return false;
        }
        return villager.getVillagerData().getProfession() == VillagerProfession.NONE || isShrineMaiden(villager);
    }

    private static boolean isShrineMaiden(Villager villager) {
        return villager.getVillagerData().getProfession() == ModVillagerProfessions.SHRINE_MAIDEN.get();
    }

    /** Maidens with a box stay there instead of praying. */
    private static boolean isShrineMaidenAtWork(Mob mob) {
        return mob instanceof Villager villager && isShrineMaiden(villager)
                && villager.getBrain().hasMemoryValue(MemoryModuleType.JOB_SITE);
    }

    private boolean holdsJobHere(Villager villager) {
        return isShrineMaiden(villager)
                && villager.getBrain().getMemory(MemoryModuleType.JOB_SITE).map(jobSite()::equals).orElse(false);
    }

    /** The maiden, if she is at the box and able to work. */
    @Nullable
    private Entity maidenAtWork(ServerLevel level) {
        double reach = DUTY_DISTANCE * DUTY_DISTANCE;
        Vec3 center = Vec3.atCenterOf(worldPosition);
        if (maidenIsPlayer) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(maiden);
            return player != null && player.level() == level && player.isAlive() && !player.isSpectator()
                    && player.distanceToSqr(center) <= reach ? player : null;
        }
        return level.getEntity(maiden) instanceof Villager villager && !villager.isSleeping() && !isBusy(villager)
                && villager.distanceToSqr(center) <= reach ? villager : null;
    }

    /** The maiden asks a non-believer nearby to believe. Returns false if there was no one to ask. */
    private boolean preach(ServerLevel level, long today) {
        UUID believedIn = owner;
        List<Mob> listeners = level.getEntitiesOfClass(Mob.class, new AABB(worldPosition).inflate(callingRadius(today)),
                mob -> Believers.isEligible(mob) && Believers.ownerOf(mob) == null
                        && !Believers.dislikes(mob, believedIn));
        if (listeners.isEmpty()) {
            return false;
        }
        Mob listener = listeners.get(level.random.nextInt(listeners.size()));
        if (level.random.nextDouble() < OmamoriItem.conversionChance(believedIn, listener)) {
            Believers.convert(listener, believedIn);
        }
        return true;
    }

    /** A follower takes the job or leaves it. A villager who has it keeps it. */
    private void toggleMaidenJob(ServerPlayer player) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        FaithLedger ledger = FaithLedger.get(player.server);
        keepMaiden(serverLevel);
        if (player.getUUID().equals(maiden)) {
            ledger.setMaidenBox(maiden, null);
            clearMaiden();
            player.displayClientMessage(Component.translatable("msg.creraces.donation_box.maiden_left", ownerName),
                    true);
            return;
        }
        if (maiden != null) {
            player.displayClientMessage(Component.translatable("msg.creraces.donation_box.maiden_taken"), true);
            return;
        }
        // Their old box lets them go on its next check
        ledger.setMaidenBox(player.getUUID(), jobSite());
        maiden = player.getUUID();
        maidenIsPlayer = true;
        maidenName = player.getGameProfile().getName();
        maidenLevel = playerMaidenLevel(ledger.daysWorked(maiden));
        setChanged();
        player.displayClientMessage(Component.translatable("msg.creraces.donation_box.maiden_joined", ownerName)
                .withStyle(ChatFormatting.GOLD), true);
    }

    /** Player maidens level up by working, from level 1. */
    public static int playerMaidenLevel(int daysWorked) {
        return Math.min(MAX_MAIDEN_LEVEL, 1 + daysWorked / CreRacesConfig.FAITH_PLAYER_MAIDEN_DAYS_PER_LEVEL.get());
    }

    private void clearMaiden() {
        maiden = null;
        maidenIsPlayer = false;
        maidenName = "";
        setChanged();
    }

    private GlobalPos jobSite() {
        return GlobalPos.of(level.dimension(), worldPosition);
    }

    private boolean isShrineJobSite(Holder<PoiType> type) {
        return type.is(ModPoiTypes.SHRINE_MAIDEN.getId());
    }

    private boolean jobSiteTaken(PoiManager pois) {
        return pois.getInRange(this::isShrineJobSite, worldPosition, 1, PoiManager.Occupancy.IS_OCCUPIED)
                .anyMatch(record -> record.getPos().equals(worldPosition));
    }

    /** Only while taken, vanilla throws for job sites that were never added. */
    private void releaseJobSite(ServerLevel level) {
        if (jobSiteTaken(level.getPoiManager())) {
            level.getPoiManager().release(worldPosition);
        }
    }

    private boolean isOwnBeliever(Mob mob) {
        return owner != null && owner.equals(Believers.ownerOf(mob)) && Believers.isEligible(mob);
    }

    /** Panicking or hiding from a raid. */
    private static boolean isBusy(Mob mob) {
        Brain<?> brain = mob.getBrain();
        return brain.isActive(Activity.PANIC) || brain.isActive(Activity.HIDE)
                || brain.isActive(Activity.PRE_RAID) || brain.isActive(Activity.RAID);
    }

    /** Sends the mob to the box, again if something else took over its walk target. */
    private void walkOver(Mob mob) {
        Brain<?> brain = mob.getBrain();
        if (brain.checkMemory(MemoryModuleType.WALK_TARGET, MemoryStatus.REGISTERED)) {
            boolean headingHere = brain.getMemory(MemoryModuleType.WALK_TARGET)
                    .map(target -> target.getTarget().currentBlockPosition().equals(worldPosition))
                    .orElse(false);
            if (!headingHere) {
                brain.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(worldPosition, WALK_SPEED, 1));
            }
        } else if (mob.getNavigation().isDone()) {
            mob.getNavigation().moveTo(worldPosition.getX() + 0.5, worldPosition.getY(),
                    worldPosition.getZ() + 0.5, WALK_SPEED);
        }
    }

    private boolean hasArrived(Mob mob) {
        double reach = ARRIVAL_DISTANCE * ARRIVAL_DISTANCE;
        BlockPos rightPos = DonationBoxBlock.partnerPos(worldPosition, getBlockState());
        return mob.distanceToSqr(Vec3.atCenterOf(worldPosition)) <= reach
                || mob.distanceToSqr(Vec3.atCenterOf(rightPos)) <= reach;
    }

    /** A believer reached the box. The owner gains {@code conditions} times its devotion in faith. */
    public boolean pray(Mob mob, double conditions) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return false;
        }
        ServerPlayer ownerPlayer = activeOwner(serverLevel.getServer());
        long today = Faith.today(serverLevel.getServer());
        if (ownerPlayer == null || !isOwnBeliever(mob) || Believers.hasPrayedOn(mob, today)) {
            return false;
        }
        startDay(today);
        Believers.markPrayed(mob, today);
        prayersToday++;
        double maidenBonus = maidenWorkedDay == today
                ? 1 + CreRacesConfig.FAITH_MAIDEN_PRAYER_BONUS.get() * maidenLevel : 1;
        Faith.kanakoGatherFaith(ownerPlayer, conditions * Believers.devotion(mob, owner) * maidenBonus);
        boolean dime = serverLevel.random.nextDouble() < CreRacesConfig.FAITH_PRAYER_DIME_CHANCE.get();
        storedValue += coinValue(dime ? ModItems.DIME.get() : ModItems.PENNY.get());
        setChanged();

        mob.getLookControl().setLookAt(Vec3.atCenterOf(worldPosition));
        serverLevel.sendParticles(ParticleTypes.END_ROD, mob.getX(), mob.getY() + mob.getBbHeight() + 0.3, mob.getZ(),
                8, 0.3, 0.2, 0.3, 0.02);
        serverLevel.playSound(null, worldPosition, ModSounds.BLESSING.get(), SoundSource.BLOCKS, 0.6f, 1.0f);
        spreadWord(serverLevel, mob, conditions);
        return true;
    }

    /** Happy believers sometimes convert a neighbour. */
    private void spreadWord(ServerLevel level, Mob believer, double conditions) {
        if (owner == null || conditions < CreRacesConfig.FAITH_SPREAD_MIN_CONDITIONS.get()
                || level.random.nextDouble() >= CreRacesConfig.FAITH_SPREAD_CHANCE.get()) {
            return;
        }
        UUID believedIn = owner;
        level.getEntitiesOfClass(Mob.class, believer.getBoundingBox().inflate(SPREAD_RADIUS),
                        mob -> mob != believer && Believers.isEligible(mob) && Believers.ownerOf(mob) == null
                                && !Believers.dislikes(mob, believedIn))
                .stream()
                .min(Comparator.comparingDouble(believer::distanceToSqr))
                .ifPresent(neighbour -> Believers.convert(neighbour, believedIn));
    }

    /** Makes {@code player} the owner if they can keep faith and have no other box nearby. */
    public void claim(ServerPlayer player) {
        if (owner != null || level == null || RaceFaith.of(player) == null) {
            return;
        }
        FaithLedger ledger = FaithLedger.get(player.server);
        int spacing = CreRacesConfig.FAITH_SHRINE_SPACING.get();
        BlockPos nearest;
        while ((nearest = ledger.nearestBox(player.getUUID(), level.dimension(), worldPosition)) != null
                && nearest.distSqr(worldPosition) < (double) spacing * spacing) {
            if (level.isLoaded(nearest) && !(level.getBlockEntity(nearest) instanceof DonationBoxBlockEntity other
                    && player.getUUID().equals(other.owner))) {
                ledger.removeBox(player.getUUID(), GlobalPos.of(level.dimension(), nearest));
                continue;
            }
            player.displayClientMessage(Component.translatable("msg.creraces.donation_box.too_close",
                    nearest.getX(), nearest.getY(), nearest.getZ(), spacing).withStyle(ChatFormatting.RED), false);
            return;
        }
        owner = player.getUUID();
        ownerName = player.getGameProfile().getName();
        ledger.addBox(owner, GlobalPos.of(level.dimension(), worldPosition));
        setChanged();
        player.displayClientMessage(Component.translatable("msg.creraces.donation_box.claimed")
                .withStyle(ChatFormatting.GOLD), true);
    }

    /**
     * The owner empties the box, others donate or pray. A sneak-click shows the believers, or for
     * followers takes or leaves the shrine maiden's job.
     */
    public void use(ServerPlayer player, ItemStack held) {
        startDay(Faith.today(player.server));
        if (owner != null && player.isShiftKeyDown()) {
            if (!owner.equals(player.getUUID()) && Followers.follows(player, owner)) {
                toggleMaidenJob(player);
            } else {
                revealBelievers(player);
            }
        } else if (owner == null) {
            if (RaceFaith.of(player) != null) {
                claim(player);
            } else {
                player.displayClientMessage(Component.translatable("msg.creraces.donation_box.unowned"), true);
            }
        } else if (owner.equals(player.getUUID())) {
            collect(player);
            showStatus(player);
        } else if (held.getItem() instanceof CoinItem coin) {
            reimuDonationBox(player, held, coin);
        } else if (held.isEmpty()) {
            visitorPrayer(player);
        } else {
            player.displayClientMessage(Component.translatable("msg.creraces.donation_box.offer_hint", ownerName),
                    true);
        }
    }

    /** Makes the owner's believers and followers glow, as far as the spacing between boxes. */
    private void revealBelievers(ServerPlayer player) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        UUID believedIn = owner;
        AABB area = new AABB(worldPosition).inflate(CreRacesConfig.FAITH_SHRINE_SPACING.get());
        List<LivingEntity> believers = new ArrayList<>(serverLevel.getEntitiesOfClass(Mob.class, area,
                mob -> believedIn.equals(Believers.ownerOf(mob))));
        believers.addAll(serverLevel.getPlayers(follower -> area.contains(follower.position())
                && Followers.follows(follower, believedIn)));
        for (LivingEntity believer : believers) {
            believer.addEffect(new MobEffectInstance(MobEffects.GLOWING, REVEAL_TICKS, 0, false, false));
        }
        player.displayClientMessage(Component.translatable("msg.creraces.donation_box.revealed", believers.size()),
                true);
    }

    /** A blessing for the donor and faith for the owner. */
    private void reimuDonationBox(ServerPlayer donor, ItemStack held, CoinItem coin) {
        int given = donationsToday.getOrDefault(donor.getUUID(), 0);
        if (given >= CreRacesConfig.FAITH_DONATION_DAILY_LIMIT.get()) {
            donor.displayClientMessage(Component.translatable("msg.creraces.donation_box.donation_limit"), true);
            return;
        }
        donationsToday.put(donor.getUUID(), given + 1);
        int value = coin.value();
        if (!donor.getAbilities().instabuild) {
            held.shrink(1);
        }
        storedValue += value;
        setChanged();

        Blessings.forDonation(donor, value);
        offerDevotion(donor.server, value * CreRacesConfig.FAITH_DONATION_DEVOTION.get());
        donor.level().playSound(null, worldPosition, ModSounds.COIN_PICKUP_1.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
        donor.level().playSound(null, worldPosition, ModSounds.BLESSING.get(), SoundSource.BLOCKS, 0.6f, 1.0f);
        donor.displayClientMessage(Component.translatable("msg.creraces.donation_box.donated", ownerName)
                .withStyle(ChatFormatting.GOLD), true);
    }

    /** Praying with an empty hand, once a day. */
    private void visitorPrayer(ServerPlayer visitor) {
        if (!visitorsToday.add(visitor.getUUID())) {
            visitor.displayClientMessage(Component.translatable("msg.creraces.donation_box.already_prayed"), true);
            return;
        }
        setChanged();
        Blessings.forPrayer(visitor);
        offerDevotion(visitor.server, CreRacesConfig.FAITH_VISITOR_PRAYER_DEVOTION.get());
        visitor.level().playSound(null, worldPosition, ModSounds.BLESSING.get(), SoundSource.BLOCKS, 0.6f, 1.0f);
        visitor.displayClientMessage(Component.translatable("msg.creraces.donation_box.prayed", ownerName)
                .withStyle(ChatFormatting.GOLD), true);
    }

    /** Kept for the owner while they are offline. */
    private void offerDevotion(MinecraftServer server, double devotion) {
        if (owner == null) {
            return;
        }
        ServerPlayer ownerPlayer = activeOwner(server);
        if (ownerPlayer != null) {
            Faith.kanakoGatherFaith(ownerPlayer, devotion);
        } else {
            FaithLedger.get(server).holdDevotion(owner, devotion);
        }
    }

    private void collect(ServerPlayer player) {
        if (storedValue <= 0) {
            return;
        }
        int value = storedValue;
        storedValue = 0;
        setChanged();
        DataUtils.getVariables(player).ifPresent(vars -> {
            vars.setCoins(vars.getCoins() + value);
            vars.sync(player);
        });
        player.level().playSound(null, worldPosition, ModSounds.COIN_PICKUP_1.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
        player.sendSystemMessage(Component.translatable("msg.creraces.donation_box.collected", value)
                .withStyle(ChatFormatting.GOLD));
    }

    /** Tells the owner how the shrine is doing. */
    private void showStatus(ServerPlayer player) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        long today = Faith.today(player.server);
        List<Mob> believers = serverLevel.getEntitiesOfClass(Mob.class,
                new AABB(worldPosition).inflate(callingRadius(today)), this::isOwnBeliever);
        int prayed = 0;
        double conditions = 0;
        for (Mob mob : believers) {
            if (Believers.hasPrayedOn(mob, today)) {
                prayed++;
            }
            conditions += LivingConditions.score(mob);
        }
        player.sendSystemMessage(Component.translatable("msg.creraces.donation_box.status_believers",
                believers.size(), prayed).withStyle(ChatFormatting.YELLOW));
        if (!believers.isEmpty()) {
            player.sendSystemMessage(Component.translatable("msg.creraces.donation_box.status_conditions",
                    Math.round(conditions / believers.size() * 100)).withStyle(ChatFormatting.YELLOW));
        }
        int followers = FaithLedger.get(player.server).followers(owner);
        if (followers > 0) {
            player.sendSystemMessage(Component.translatable("msg.creraces.donation_box.status_followers", followers)
                    .withStyle(ChatFormatting.YELLOW));
        }
        keepMaiden(serverLevel);
        player.sendSystemMessage(maidenStatus(serverLevel, today).copy().withStyle(ChatFormatting.YELLOW));

        RaceFaith raceFaith = RaceFaith.of(player);
        if (raceFaith == null) {
            return;
        }
        double faith = DataUtils.getVariables(player).map(vars -> vars.getFaith()).orElse(0.0);
        String shown = String.valueOf((long) Math.floor(faith));
        Double next = raceFaith.nextMilestone(faith);
        Component faithLine = next != null
                ? Component.translatable("msg.creraces.donation_box.status_faith_next", shown, next.longValue())
                : Component.translatable("msg.creraces.donation_box.status_faith", shown);
        player.sendSystemMessage(faithLine.copy().withStyle(ChatFormatting.YELLOW));
        player.sendSystemMessage(Component.translatable("msg.creraces.donation_box.status_rank", Faith.rank(player))
                .withStyle(ChatFormatting.YELLOW));
    }

    private Component maidenStatus(ServerLevel level, long today) {
        if (maiden == null) {
            return Component.translatable("msg.creraces.donation_box.status_no_maiden");
        }
        Component name;
        if (maidenIsPlayer) {
            name = Component.literal(maidenName);
        } else if (level.getEntity(maiden) instanceof Villager villager && villager.hasCustomName()) {
            name = villager.getCustomName();
        } else {
            name = Component.translatable("msg.creraces.donation_box.maiden_villager");
        }
        return Component.translatable(maidenWorkedDay == today
                ? "msg.creraces.donation_box.status_maiden_worked" : "msg.creraces.donation_box.status_maiden",
                name, maidenLevel);
    }

    public void onBroken() {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        FaithLedger ledger = FaithLedger.get(serverLevel.getServer());
        if (owner != null) {
            ledger.removeBox(owner, jobSite());
        }
        // Villagers notice on their own that the job site is gone
        if (maiden != null && maidenIsPlayer && jobSite().equals(ledger.maidenBox(maiden))) {
            ledger.setMaidenBox(maiden, null);
        }
        for (ItemStack coins : coinsFor(storedValue)) {
            Block.popResource(level, worldPosition, coins);
        }
        storedValue = 0;
    }

    /** {@code value} in as few coins as possible. */
    private static List<ItemStack> coinsFor(int value) {
        List<ItemStack> stacks = new ArrayList<>();
        for (Item coin : List.of(ModItems.DIME.get(), ModItems.PENNY.get())) {
            int each = coinValue(coin);
            int count = value / each;
            value -= count * each;
            while (count > 0) {
                int stackSize = Math.min(count, coin.getDefaultMaxStackSize());
                stacks.add(new ItemStack(coin, stackSize));
                count -= stackSize;
            }
        }
        return stacks;
    }

    private static int coinValue(Item coin) {
        return coin instanceof CoinItem coinItem ? coinItem.value() : 1;
    }

    @Override
    protected void saveAdditional(@Nonnull CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (owner != null) {
            tag.putUUID("Owner", owner);
            tag.putString("OwnerName", ownerName);
        }
        tag.putInt("StoredValue", storedValue);
        tag.putLong("CountedDay", countedDay);
        tag.putInt("PrayersToday", prayersToday);
        CompoundTag donations = new CompoundTag();
        donationsToday.forEach((donor, count) -> donations.putInt(donor.toString(), count));
        tag.put("DonationsToday", donations);
        ListTag visitors = new ListTag();
        visitorsToday.forEach(visitor -> visitors.add(NbtUtils.createUUID(visitor)));
        tag.put("VisitorsToday", visitors);
        if (maiden != null) {
            tag.putUUID("Maiden", maiden);
            tag.putBoolean("MaidenIsPlayer", maidenIsPlayer);
            tag.putString("MaidenName", maidenName);
        }
        tag.putInt("MaidenLevel", maidenLevel);
        tag.putLong("MaidenWorkedDay", maidenWorkedDay);
        tag.putInt("ConversionsToday", conversionsToday);
    }

    @Override
    protected void loadAdditional(@Nonnull CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        ownerName = tag.getString("OwnerName");
        storedValue = tag.getInt("StoredValue");
        countedDay = tag.contains("CountedDay") ? tag.getLong("CountedDay") : -1;
        prayersToday = tag.getInt("PrayersToday");
        donationsToday.clear();
        CompoundTag donations = tag.getCompound("DonationsToday");
        for (String donor : donations.getAllKeys()) {
            donationsToday.put(UUID.fromString(donor), donations.getInt(donor));
        }
        visitorsToday.clear();
        for (Tag visitor : tag.getList("VisitorsToday", Tag.TAG_INT_ARRAY)) {
            visitorsToday.add(NbtUtils.loadUUID(visitor));
        }
        maiden = tag.hasUUID("Maiden") ? tag.getUUID("Maiden") : null;
        maidenIsPlayer = tag.getBoolean("MaidenIsPlayer");
        maidenName = tag.getString("MaidenName");
        maidenLevel = Math.max(1, tag.getInt("MaidenLevel"));
        maidenWorkedDay = tag.contains("MaidenWorkedDay") ? tag.getLong("MaidenWorkedDay") : -1;
        conversionsToday = tag.getInt("ConversionsToday");
    }
}
