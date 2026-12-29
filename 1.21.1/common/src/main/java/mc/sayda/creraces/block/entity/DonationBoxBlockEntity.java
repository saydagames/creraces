package mc.sayda.creraces.block.entity;

import mc.sayda.creraces.block.DonationBoxBlock;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.faith.Believers;
import mc.sayda.creraces.faith.Blessings;
import mc.sayda.creraces.faith.Faith;
import mc.sayda.creraces.faith.FaithLedger;
import mc.sayda.creraces.faith.LivingConditions;
import mc.sayda.creraces.item.currency.CoinItem;
import mc.sayda.creraces.race.RaceFaith;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.registry.ModItems;
import mc.sayda.creraces.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;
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
 * owner faith and leaves a coin. Other players can donate for a blessing.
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

    @Nullable
    private UUID owner;
    private String ownerName = "";
    private int storedValue;

    // Saved, or reloading the chunk would reset them
    private long countedDay = -1;
    private int prayersToday;
    private final Map<UUID, Integer> donationsToday = new HashMap<>();
    private final Set<UUID> visitorsToday = new HashSet<>();

    // Not saved, walks start over after a reload
    private final Map<UUID, Pilgrim> pilgrims = new HashMap<>();
    private final Map<UUID, Long> resting = new HashMap<>();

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

    public static void serverTick(Level level, BlockPos pos, BlockState state, DonationBoxBlockEntity box) {
        // Spreads the boxes over different ticks
        long phase = level.getGameTime() + pos.hashCode();
        if (level instanceof ServerLevel serverLevel && Math.floorMod(phase, 5) == 0) {
            box.tickPilgrimages(serverLevel, Math.floorMod(phase, 20) == 0);
        }
    }

    private void tickPilgrimages(ServerLevel level, boolean callMore) {
        ServerPlayer ownerPlayer = activeOwner(level.getServer());
        long timeOfDay = Math.floorMod(level.getDayTime(), Level.TICKS_PER_DAY);
        if (ownerPlayer == null || timeOfDay < PRAYER_START || timeOfDay >= PRAYER_END) {
            pilgrims.clear();
            return;
        }
        long today = Faith.today(level.getServer());
        startDay(today);
        walkPilgrims(level, today);
        if (callMore) {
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

        List<Mob> believers = level.getEntitiesOfClass(Mob.class,
                new AABB(worldPosition).inflate(CreRacesConfig.FAITH_SHRINE_RADIUS.get()),
                mob -> isOwnBeliever(mob) && !Believers.hasPrayedOn(mob, today) && !pilgrims.containsKey(mob.getUUID())
                        && !resting.containsKey(mob.getUUID()) && !mob.isSleeping() && !isBusy(mob));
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
        Faith.kanakoGatherFaith(ownerPlayer, conditions * Believers.devotion(mob, owner));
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

    /** The owner empties the box, others donate or pray. A sneak-click shows the believers. */
    public void use(ServerPlayer player, ItemStack held) {
        startDay(Faith.today(player.server));
        if (owner != null && player.isShiftKeyDown()) {
            revealBelievers(player);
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

    /** Makes the owner's believers glow, as far as the spacing between boxes. */
    private void revealBelievers(ServerPlayer player) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        UUID believedIn = owner;
        List<Mob> believers = serverLevel.getEntitiesOfClass(Mob.class,
                new AABB(worldPosition).inflate(CreRacesConfig.FAITH_SHRINE_SPACING.get()),
                mob -> believedIn.equals(Believers.ownerOf(mob)));
        for (Mob mob : believers) {
            mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, REVEAL_TICKS, 0, false, false));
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
                new AABB(worldPosition).inflate(CreRacesConfig.FAITH_SHRINE_RADIUS.get()), this::isOwnBeliever);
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

    public void onBroken() {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (owner != null) {
            FaithLedger.get(serverLevel.getServer()).removeBox(owner, GlobalPos.of(level.dimension(), worldPosition));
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
    }
}
