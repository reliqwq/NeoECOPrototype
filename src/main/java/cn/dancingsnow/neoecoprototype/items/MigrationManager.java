package cn.dancingsnow.neoecoprototype.items;

import appeng.api.orientation.IOrientationStrategy;
import appeng.api.orientation.RelativeSide;
import com.lowdragmc.lowdraglib2.syncdata.storage.FieldManagedStorage;
import cn.dancingsnow.neoecoae.blocks.ECOMachineCasing;
import cn.dancingsnow.neoecoae.blocks.NEBlock;
import cn.dancingsnow.neoecoae.blocks.entity.NEBlockEntity;
import cn.dancingsnow.neoecoae.blocks.entity.computation.ECOComputationDriveBlockEntity;
import cn.dancingsnow.neoecoae.blocks.entity.computation.ECOComputationTransmitterBlockEntity;
import cn.dancingsnow.neoecoae.api.IECOTier;
import cn.dancingsnow.neoecoae.api.multiblock.ECOMultiblockReplacement;
import cn.dancingsnow.neoecoae.multiblock.placement.MultiBlockBuildController;
import cn.dancingsnow.neoecoae.multiblock.placement.WorldPlannedBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class MigrationManager {
    static final int DURATION_TICKS = 40;
    private static final String DATA_NAME = "neoecoprototype_migrations";
    private static final TicketType<ChunkPos> CHUNK_TICKET = TicketType.create(
            "neoecoprototype_migration", Comparator.comparingLong(ChunkPos::toLong), 200);
    private static final SavedData.Factory<MigrationData> FACTORY =
            new SavedData.Factory<>(MigrationData::new, MigrationData::load);

    // Session is per-run and must survive a SavedData reload mid-migration, so it lives beside the
    // SavedData instead of inside MigrationTask. The outer table follows eco's replacement service:
    // keyed by the level instance, cleared per level on unload and wholesale on server stop. A bare
    // BlockPos key collided when two dimensions migrated at the same coordinate.
    private static final Map<ServerLevel, Map<BlockPos, ECOMultiblockReplacement.Session>> SESSIONS =
            new java.util.concurrent.ConcurrentHashMap<>();

    private MigrationManager() {
    }

    /**
     * eco already releases its active sessions on server stop. Drop our references too, so a second save
     * opened in the same client process cannot inherit a session bound to the previous level.
     */
    public static void clearSessions() {
        SESSIONS.clear();
    }

    /** Called on level unload; a session bound to a dying level must not survive into the next one. */
    public static void discard(ServerLevel level) {
        SESSIONS.remove(level);
    }

    private static Map<BlockPos, ECOMultiblockReplacement.Session> sessionsFor(ServerLevel level) {
        return SESSIONS.computeIfAbsent(level,
                ignored -> new java.util.concurrent.ConcurrentHashMap<>());
    }

    private static void requireServerThread(ServerLevel level) {
        if (!level.getServer().isSameThread()) {
            throw new IllegalStateException("Migration replacement requires the server thread");
        }
    }

    static void start(ServerLevel level, BlockPos anchor, BlockState anchorState,
                      List<WorldPlannedBlock> moved, List<WorldPlannedBlock> shape,
                      Map<BlockPos, List<ItemStack>> contents,
                      List<ItemStack> refunds, SimplifyStructureExpansionCardItem.Owed owed,
                      ServerPlayer player, int particleColour,
                      String upgradedKey, String targetLabel) {
        requireServerThread(level);
        MigrationData data = data(level, true);
        if (data != null && data.has(anchor)) {
            return;
        }
        List<Step> ordered = new ArrayList<>(moved.size());
        for (WorldPlannedBlock block : moved) {
            ordered.add(new Step(block.worldPos(), block.targetState()));
        }
        ordered.sort(Comparator.comparingDouble((Step step) -> step.pos.distSqr(anchor))
                .thenComparing(step -> step.pos.getX())
                .thenComparing(step -> step.pos.getY())
                .thenComparing(step -> step.pos.getZ()));
        List<BlockPos> displayed = new ArrayList<>(shape.size() + 1);
        displayed.add(anchor.immutable());
        for (WorldPlannedBlock block : shape) {
            displayed.add(block.worldPos().immutable());
        }
        MigrationData created = data == null ? data(level, true) : data;
        MigrationTask createdTask = new MigrationTask(anchor, anchorState, ordered, displayed, contents, refunds,
                owed, player.getUUID(), particleColour, upgradedKey, targetLabel);
        created.tasks.add(createdTask);
        created.setDirty();
        // begin() requires an idle host and destroys its cluster itself. Call it before locking the
        // host, and reserve the whole displayed footprint so eco's in-tree isActive guards cover
        // every part we are about to rewrite. An overlap or a busy host must not strand a player who
        // already paid: fall back to the pre-API manual detach in that case.
        List<BlockPos> footprint = new ArrayList<>(displayed);
        for (Step step : ordered) {
            footprint.add(step.pos());
        }
        boolean reserved = false;
        try {
            sessionsFor(level).put(anchor.immutable(),
                    ECOMultiblockReplacement.begin(level, anchor, footprint, DURATION_TICKS + 60));
            reserved = true;
        } catch (IllegalStateException | IllegalArgumentException failure) {
            cn.dancingsnow.neoecoprototype.NeoECOPrototype.LOGGER.warn(
                    "ECO replacement session unavailable at {}: {}; using manual detach",
                    anchor, failure.toString());
        }
        if (!reserved && level.getBlockEntity(anchor) instanceof NEBlockEntity<?, ?> entity
                && entity.getCluster() != null) {
            entity.getCluster().destroy();
        }
        if (level.getBlockEntity(anchor) instanceof MultiBlockBuildController.Host host) {
            host.setBuildInProgress(true);
        }
        for (BlockPos pos : displayed) {
            createdTask.showComputationConnection(level, pos, null);
        }
    }

    public static boolean isMigrating(Level level, BlockPos pos) {
        MigrationData data = data(level, false);
        return data != null && data.has(pos);
    }

    public static boolean isMigratingBlock(Level level, BlockPos pos) {
        MigrationData data = data(level, false);
        return data != null && data.covers(pos);
    }

    /**
     * Rewrites one block through the eco session while it is alive. A reload mid-migration leaves the
     * SavedData task intact but the in-memory session is gone; fall back to a plain setBlock in that case
     * so the wave can still finish. eco's isActive guards are inert for that remainder, which the API
     * explicitly allows for resume: the host was already detached when the session began.
     */
    private static void replace(ServerLevel level, BlockPos anchor, BlockPos pos,
                                BlockState expected, BlockState replacement, int flags) {
        requireServerThread(level);
        Map<BlockPos, ECOMultiblockReplacement.Session> sessions = SESSIONS.get(level);
        ECOMultiblockReplacement.Session session = sessions == null ? null : sessions.get(anchor);
        if (session != null && session.isOpen() && session.replace(pos, expected, replacement)) {
            return;
        }
        level.setBlock(pos, replacement, flags);
    }

    static BlockState migrationState(BlockState state) {
        return state.hasProperty(NEBlock.FORMED) ? state.setValue(NEBlock.FORMED, true) : state;
    }

    private static BlockState migrationState(BlockState current, BlockState target) {
        BlockState displayed = migrationState(target);
        if (current.hasProperty(ECOMachineCasing.INVISIBLE)
                && displayed.hasProperty(ECOMachineCasing.INVISIBLE)) {
            displayed = displayed.setValue(ECOMachineCasing.INVISIBLE,
                    current.getValue(ECOMachineCasing.INVISIBLE));
        }
        if (current.hasProperty(ECOMachineCasing.CLASSIC_VISIBLE)
                && displayed.hasProperty(ECOMachineCasing.CLASSIC_VISIBLE)) {
            displayed = displayed.setValue(ECOMachineCasing.CLASSIC_VISIBLE,
                    current.getValue(ECOMachineCasing.CLASSIC_VISIBLE));
        }
        return displayed;
    }

    static Component completionMessage(String upgradedKey, int tierColour) {
        int colour = tierColour;
        if (tierColour == 0xFF80AEFF) {
            colour = 0xFF3B7CFF;
        } else if (tierColour == 0xFFE57E39) {
            colour = 0xFFD65A12;
        } else if (tierColour == 0xFFB379E0) {
            colour = 0xFF8E42D4;
        }
        return Component.translatable(upgradedKey).withStyle(
                Style.EMPTY.withColor(colour).withBold(true));
    }

    static Vec3 frontParticlePosition(BlockPos anchor, BlockPos replaced, Direction front,
                                      Direction up, Direction right) {
        Vec3 frontNormal = vector(front);
        Vec3 upVector = vector(up);
        Vec3 rightVector = vector(right);
        Vec3 frontCenter = Vec3.atCenterOf(anchor).add(frontNormal.scale(1.55D));
        Vec3 offset = Vec3.atCenterOf(replaced).subtract(frontCenter);
        double lateral = Math.max(-0.72D, Math.min(0.72D, offset.dot(rightVector)));
        double vertical = Math.max(-0.72D, Math.min(0.72D, offset.dot(upVector)));
        return frontCenter.add(rightVector.scale(lateral)).add(upVector.scale(vertical));
    }

    private static Vec3 vector(Direction direction) {
        return new Vec3(direction.getStepX(), direction.getStepY(), direction.getStepZ());
    }

    public static void tick(ServerLevel level) {
        tick(level, null);
    }

    /** Uses an explicit same-UUID recipient when the player is in the level but not the server player list. */
    public static void tick(ServerLevel level, @Nullable ServerPlayer recipient) {
        MigrationData data = data(level, false);
        if (data == null || data.tasks.isEmpty()) {
            return;
        }
        Iterator<MigrationTask> iterator = data.tasks.iterator();
        while (iterator.hasNext()) {
            MigrationTask task = iterator.next();
            task.tick(level, recipient != null && recipient.getUUID().equals(task.playerId)
                    ? recipient : null);
            data.setDirty();
            if (task.finished) {
                task.releaseChunks(level);
                iterator.remove();
                data.setDirty();
            }
        }
    }

    private static MigrationData data(Level level, boolean create) {
        if (!(level instanceof ServerLevel server)) {
            return null;
        }
        return create ? server.getDataStorage().computeIfAbsent(FACTORY, DATA_NAME)
                : server.getDataStorage().get(FACTORY, DATA_NAME);
    }

    static final class MigrationData extends SavedData {
        private final List<MigrationTask> tasks = new ArrayList<>();

        static MigrationData load(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
            MigrationData data = new MigrationData();
            ListTag list = tag.getList("tasks", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                data.tasks.add(MigrationTask.load(list.getCompound(i), registries));
            }
            return data;
        }

        static MigrationData create() {
            return new MigrationData();
        }

        boolean has(BlockPos anchor) {
            for (MigrationTask task : tasks) {
                if (!task.finished && task.anchor.equals(anchor)) {
                    return true;
                }
            }
            return false;
        }

        boolean covers(BlockPos pos) {
            for (MigrationTask task : tasks) {
                if (!task.finished && task.covers(pos)) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public CompoundTag save(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
            ListTag list = new ListTag();
            for (MigrationTask task : tasks) {
                list.add(task.save(registries));
            }
            tag.put("tasks", list);
            return tag;
        }
    }

    private static final class MigrationTask {
        private final BlockPos anchor;
        private final BlockState anchorState;
        private final List<Step> steps;
        private final List<BlockPos> displayed;
        private final Map<BlockPos, List<ItemStack>> contents = new LinkedHashMap<>();
        private final List<ItemStack> refunds = new ArrayList<>();
        private final UUID playerId;
        private final int nameColour;
        private final boolean paid;
        private final List<ItemStack> owedStacks = new ArrayList<>();
        private final String upgradedKey;
        private final String targetLabel;
        private final int particleColour;
        private final Set<ChunkPos> chunks = new HashSet<>();
        // Not saved: re-running the sweep after a reload only rewrites the same tier.
        private final Set<BlockPos> tierMatched = new HashSet<>();
        private int next;
        private int age;
        private boolean finished;

        private MigrationTask(BlockPos anchor, BlockState anchorState, List<Step> steps,
                              List<BlockPos> displayed, Map<BlockPos, List<ItemStack>> contents,
                              List<ItemStack> refunds,
                              SimplifyStructureExpansionCardItem.Owed owed, UUID playerId, int particleColour,
                              String upgradedKey, String targetLabel) {
            this.anchor = anchor.immutable();
            this.anchorState = anchorState;
            this.steps = List.copyOf(steps);
            this.displayed = List.copyOf(displayed);
            contents.forEach((pos, stacks) -> this.contents.put(pos.immutable(), copies(stacks)));
            copies(refunds).forEach(this.refunds::add);
            owed.snapshot().stacks().forEach(stack -> this.owedStacks.add(stack.copy()));
            this.playerId = playerId;
            this.nameColour = owed.snapshot().colour();
            this.paid = owed.snapshot().paid();
            this.upgradedKey = upgradedKey;
            this.targetLabel = targetLabel;
            this.particleColour = particleColour;
            rememberChunks();
        }

        private MigrationTask(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
            anchor = readPos(tag.getCompound("anchor"));
            anchorState = NbtUtils.readBlockState(registries.lookupOrThrow(net.minecraft.core.registries.Registries.BLOCK),
                    tag.getCompound("state"));
            ListTag stepList = tag.getList("steps", Tag.TAG_COMPOUND);
            List<Step> loaded = new ArrayList<>(stepList.size());
            for (int i = 0; i < stepList.size(); i++) {
                loaded.add(Step.load(stepList.getCompound(i), registries));
            }
            steps = List.copyOf(loaded);
            ListTag displayList = tag.getList("display", Tag.TAG_COMPOUND);
            List<BlockPos> displayed = new ArrayList<>(displayList.size());
            for (int i = 0; i < displayList.size(); i++) {
                displayed.add(readPos(displayList.getCompound(i)));
            }
            if (displayed.isEmpty()) {
                displayed.add(anchor);
                loaded.forEach(step -> displayed.add(step.pos));
            }
            this.displayed = List.copyOf(displayed);
            ListTag contentList = tag.getList("contents", Tag.TAG_COMPOUND);
            for (int i = 0; i < contentList.size(); i++) {
                CompoundTag entry = contentList.getCompound(i);
                contents.put(readPos(entry.getCompound("pos")), readStacks(entry.getList("items", Tag.TAG_COMPOUND), registries));
            }
            refunds.addAll(readStacks(tag.getList("refunds", Tag.TAG_COMPOUND), registries));
            owedStacks.addAll(readStacks(tag.getList("owed", Tag.TAG_COMPOUND), registries));
            playerId = tag.getUUID("player");
            nameColour = tag.getInt("colour");
            paid = tag.getBoolean("paid");
            upgradedKey = tag.getString("message");
            targetLabel = tag.getString("tier");
            particleColour = tag.getInt("particle_colour");
            next = tag.getInt("next");
            age = tag.getInt("age");
            rememberChunks();
        }

        static MigrationTask load(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
            return new MigrationTask(tag, registries);
        }

        private void rememberChunks() {
            chunks.add(new ChunkPos(anchor));
            for (BlockPos pos : displayed) {
                chunks.add(new ChunkPos(pos));
            }
        }

        private boolean covers(BlockPos pos) {
            for (BlockPos displayed : this.displayed) {
                if (displayed.equals(pos)) {
                    return true;
                }
            }
            return false;
        }

        private void tick(ServerLevel level, @Nullable ServerPlayer recipient) {
            forceChunks(level);
            lockHost(level);
            BlockState displayedAnchor = migrationState(anchorState);
            boolean anchorReplaced = false;
            if (age == 0 && !level.getBlockState(anchor).equals(displayedAnchor)) {
                BlockState previous = level.getBlockState(anchor);
                anchorReplaced = previous.getBlock() != displayedAnchor.getBlock();
                if (anchorReplaced) {
                    SimplifyStructureExpansionCardItem.removeContents(level, anchor);
                }
                replace(level, anchor, anchor, previous, displayedAnchor, Block.UPDATE_CLIENTS);
                particles(level, anchor, 28);
                lockHost(level);
            }
            if (age == 0) {
                for (BlockPos pos : displayed) {
                    BlockState state = level.getBlockState(pos);
                    BlockState complete = migrationState(state);
                    if (!state.equals(complete)) {
                        replace(level, anchor, pos, state, complete, 2);
                    }
                }
                if (anchorReplaced) {
                    restoreContents(level, anchor);
                }
                for (BlockPos pos : displayed) {
                    showComputationConnection(level, pos, null);
                }
            }
            age++;
            while (next < steps.size() && dueTick(next) <= age) {
                Step step = steps.get(next);
                BlockState previous = level.getBlockState(step.pos);
                BlockState displayed = migrationState(previous, step.state);
                boolean replaced = previous.getBlock() != displayed.getBlock();
                if (!previous.equals(displayed)) {
                    if (replaced) {
                        SimplifyStructureExpansionCardItem.removeContents(level, step.pos);
                    }
                    replace(level, anchor, step.pos, previous, displayed, Block.UPDATE_CLIENTS);
                    particles(level, step.pos, 5);
                }
                if (replaced) {
                    restoreContents(level, step.pos);
                }
                showComputationConnection(level, step.pos, null);
                matchTierUpTo(level, step.pos.distSqr(anchor));
                next++;
            }
            if (age >= DURATION_TICKS && next == steps.size()) {
                finish(level, recipient);
            }
        }

        private int dueTick(int index) {
            if (steps.size() == 1) {
                return DURATION_TICKS;
            }
            return 1 + index * (DURATION_TICKS - 1) / (steps.size() - 1);
        }

        private void lockHost(ServerLevel level) {
            if (level.getBlockEntity(anchor) instanceof MultiBlockBuildController.Host host) {
                host.setBuildInProgress(true);
                if (host instanceof NEBlockEntity<?, ?> entity) {
                    entity.setFormed(false);
                }
                BlockState state = level.getBlockState(anchor);
                BlockState displayed = migrationState(state);
                if (!state.equals(displayed)) {
                    replace(level, anchor, anchor, state, displayed, 2);
                }
            }
        }

        private void restoreContents(ServerLevel level, BlockPos pos) {
            List<ItemStack> stacks = contents.remove(pos);
            if (stacks == null) {
                return;
            }
            List<ItemStack> remaining = SimplifyStructureExpansionCardItem.restoreContents(level, pos, stacks);
            if (!remaining.isEmpty()) {
                contents.put(pos, remaining);
            }
        }

        /**
         * A tier swap keeps the same drive block (classify's reusedAsIs branch), so the drive is never a
         * step of its own. Match it when the wave front reaches its distance from the anchor instead -
         * otherwise the cell would only match at the final rebuild, which is not what following the
         * extension looks like.
         */
        private void matchTierUpTo(ServerLevel level, double reachedDistance) {
            IECOTier tier = targetTier();
            if (tier == null) {
                return;
            }
            for (BlockPos pos : displayed) {
                if (tierMatched.contains(pos) || pos.distSqr(anchor) > reachedDistance) {
                    continue;
                }
                if (level.getBlockEntity(pos) instanceof ECOComputationDriveBlockEntity) {
                    showComputationConnection(level, pos, tier);
                    tierMatched.add(pos);
                }
            }
        }

        /**
         * @param matchTier non-null only when the wave front has reached this cell. The initial sweep keeps
         *                  formed on for #21 but leaves the tier alone, so the display follows the
         *                  extension instead of jumping on the click.
         */
        private void showComputationConnection(ServerLevel level, BlockPos pos, @Nullable IECOTier matchTier) {
            if (level.getBlockEntity(pos) instanceof ECOComputationDriveBlockEntity drive) {
                if (matchTier != null) {
                    drive.setTier(matchTier);
                } else if (drive.getTier() == null) {
                    // The renderer only draws the connected cable when the drive has a tier. An eco
                    // drive that replaced our L1 BE starts null, and updateState is frozen by the
                    // replacement session, so the upper rung would sit with a grey cable until the
                    // wave front finally reaches it. Seed the old L1 tier as a placeholder: the
                    // cable stays lit, and matchTierUpTo still swaps in the real tier as the wave
                    // reaches each cell. L1 is never a target rung, so the "no jump on click" guard
                    // in the wave test still holds.
                    drive.setTier(cn.dancingsnow.neoecoprototype.api.SimplifyTier.L1);
                }
                drive.setLowerDrive(!(level.getBlockState(pos.below()).getBlock()
                        instanceof cn.dancingsnow.neoecoae.blocks.computation.ECOComputationTransmitter
                        || level.getBlockState(pos.below()).getBlock()
                        instanceof cn.dancingsnow.neoecoprototype.block.computation.SimplifyComputationTransmitterBlock));
                drive.setFormed(true);
                markDriveAppearanceDirty(drive.getSyncStorage());
                drive.setChanged();
                drive.markForUpdate();
            } else if (level.getBlockEntity(pos) instanceof ECOComputationTransmitterBlockEntity transmitter) {
                transmitter.setFormed(true);
                transmitter.setChanged();
                transmitter.markForUpdate();
            }
        }

        private @Nullable IECOTier targetTier() {
            var block = anchorState.getBlock();
            if (block == cn.dancingsnow.neoecoae.all.NEBlocks.COMPUTATION_SYSTEM_L4.get()) {
                return cn.dancingsnow.neoecoae.api.ECOTier.L4;
            }
            if (block == cn.dancingsnow.neoecoae.all.NEBlocks.COMPUTATION_SYSTEM_L6.get()) {
                return cn.dancingsnow.neoecoae.api.ECOTier.L6;
            }
            if (block == cn.dancingsnow.neoecoae.all.NEBlocks.COMPUTATION_SYSTEM_L9.get()) {
                return cn.dancingsnow.neoecoae.api.ECOTier.L9;
            }
            return null;
        }

        private void finish(ServerLevel level, @Nullable ServerPlayer recipient) {
            requireServerThread(level);
            finished = true;
            Map<BlockPos, ECOMultiblockReplacement.Session> sessions = SESSIONS.get(level);
            ECOMultiblockReplacement.Session session = sessions == null ? null : sessions.get(anchor);
            if (session != null) {
                // Two-argument remove, as eco's Session.release does: never take a newer session
                // registered at this anchor while we were closing the one we actually own.
                sessions.remove(anchor, session);
                // close() reconciles the host (rebuildAfterBuild + buildStateChanged) and every detached
                // member. If a reload already dropped the session, do the host half here so a finished
                // migration still leaves a formed, unlocked host.
                session.close();
            } else if (level.getBlockEntity(anchor) instanceof MultiBlockBuildController.Host host) {
                host.rebuildAfterBuild();
            }
            ServerPlayer player = recipient != null ? recipient
                    : level.getServer().getPlayerList().getPlayer(playerId);
            SimplifyStructureExpansionCardItem.Owed owed = SimplifyStructureExpansionCardItem.Owed.restore(
                    player, playerId, nameColour, paid, owedStacks);
            SimplifyStructureExpansionCardItem.returnContents(level, contents, owed);
            owed.bagAll(refunds);
            owed.seal(level, anchor);
            if (player != null) {
                player.displayClientMessage(completionMessage(upgradedKey, particleColour), true);
            }
            if (level.getBlockEntity(anchor) instanceof MultiBlockBuildController.Host host) {
                host.setBuildInProgress(false);
                host.buildStateChanged();
            }
        }

        private void forceChunks(ServerLevel level) {
            ServerChunkCache chunks = level.getChunkSource();
            for (ChunkPos chunk : this.chunks) {
                chunks.addRegionTicket(CHUNK_TICKET, chunk, 31, chunk);
            }
        }

        private void releaseChunks(ServerLevel level) {
            ServerChunkCache chunks = level.getChunkSource();
            for (ChunkPos chunk : this.chunks) {
                chunks.removeRegionTicket(CHUNK_TICKET, chunk, 31, chunk);
            }
        }

        private void particles(ServerLevel level, BlockPos pos, int count) {
            int rgb = particleColour == 0 ? 0x79D9FF : particleColour;
            var options = new cn.dancingsnow.neoecoprototype.particle.MigrationParticleOptions(
                    new Vector3f(
                            ((rgb >> 16) & 255) / 255.0F,
                            ((rgb >> 8) & 255) / 255.0F,
                            (rgb & 255) / 255.0F), 1.0F);
            level.sendParticles(options, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                    count, 0.35D, 0.35D, 0.35D, 0.12D);
            BlockState hostState = level.getBlockState(anchor);
            var orientation = IOrientationStrategy.get(hostState);
            Vec3 front = frontParticlePosition(anchor, pos,
                    orientation.getSide(hostState, RelativeSide.FRONT),
                    orientation.getSide(hostState, RelativeSide.TOP),
                    orientation.getSide(hostState, RelativeSide.RIGHT));
            level.sendParticles(options, front.x, front.y, front.z, Math.max(2, count / 3),
                    0.22D, 0.22D, 0.22D, 0.08D);
        }

        private CompoundTag save(net.minecraft.core.HolderLookup.Provider registries) {
            CompoundTag tag = new CompoundTag();
            tag.put("anchor", writePos(anchor));
            tag.put("state", NbtUtils.writeBlockState(anchorState));
            ListTag displayList = new ListTag();
            for (BlockPos pos : displayed) {
                displayList.add(writePos(pos));
            }
            tag.put("display", displayList);
            ListTag stepList = new ListTag();
            for (Step step : steps) {
                stepList.add(step.save(registries));
            }
            tag.put("steps", stepList);
            ListTag contentList = new ListTag();
            contents.forEach((pos, stacks) -> {
                CompoundTag entry = new CompoundTag();
                entry.put("pos", writePos(pos));
                entry.put("items", writeStacks(stacks, registries));
                contentList.add(entry);
            });
            tag.put("contents", contentList);
            tag.put("refunds", writeStacks(refunds, registries));
            tag.put("owed", writeStacks(owedStacks, registries));
            tag.putUUID("player", playerId);
            tag.putInt("colour", nameColour);
            tag.putBoolean("paid", paid);
            tag.putString("message", upgradedKey);
            tag.putString("tier", targetLabel);
            tag.putInt("particle_colour", particleColour);
            tag.putInt("next", next);
            tag.putInt("age", age);
            return tag;
        }
    }

    static void markDriveAppearanceDirty(FieldManagedStorage storage) {
        int marked = 0;
        for (var field : storage.getSyncFields()) {
            String name = field.getKey().getName();
            if (name.equals("formedState") || name.equals("tier") || name.equals("isLowerDrive")) {
                field.markAsDirty();
                marked++;
            }
        }
        if (marked != 3) {
            throw new IllegalStateException("Missing computation drive appearance fields: marked " + marked + "/3");
        }
    }

    private record Step(BlockPos pos, BlockState state) {
        CompoundTag save(net.minecraft.core.HolderLookup.Provider registries) {
            CompoundTag tag = new CompoundTag();
            tag.put("pos", writePos(pos));
            tag.put("state", NbtUtils.writeBlockState(state));
            return tag;
        }

        static Step load(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
            return new Step(readPos(tag.getCompound("pos")),
                    NbtUtils.readBlockState(registries.lookupOrThrow(net.minecraft.core.registries.Registries.BLOCK),
                            tag.getCompound("state")));
        }
    }

    private static CompoundTag writePos(BlockPos pos) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("x", pos.getX());
        tag.putInt("y", pos.getY());
        tag.putInt("z", pos.getZ());
        return tag;
    }

    private static BlockPos readPos(CompoundTag tag) {
        return new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z"));
    }

    private static ListTag writeStacks(List<ItemStack> stacks, net.minecraft.core.HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (ItemStack stack : stacks) {
            if (!stack.isEmpty()) {
                list.add(stack.save(registries));
            }
        }
        return list;
    }

    private static List<ItemStack> readStacks(ListTag list, net.minecraft.core.HolderLookup.Provider registries) {
        List<ItemStack> stacks = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) {
            ItemStack.parse(registries, list.get(i)).ifPresent(stacks::add);
        }
        return stacks;
    }

    private static List<ItemStack> copies(List<ItemStack> stacks) {
        return stacks.stream().filter(stack -> !stack.isEmpty()).map(ItemStack::copy).toList();
    }
}
