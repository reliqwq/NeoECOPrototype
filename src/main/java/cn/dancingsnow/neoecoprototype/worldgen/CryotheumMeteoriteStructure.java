package cn.dancingsnow.neoecoprototype.worldgen;

import cn.dancingsnow.neoecoprototype.registration.ModRegistration;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

import java.util.Optional;

/**
 * A rock that floats in the void between the End's islands, with cryotheum ore mixed into its sky stone.
 *
 * <p>It is our own structure rather than a hook into AE2's meteorite on purpose: AE2 builds its rock from
 * code, so adding blocks to it would mean copying its block-entity setup and breaking whenever it changes.
 * Owning the structure also means the placement is not a feature at all - the piece decides every block, so
 * no custom placement modifier is needed.
 */
public class CryotheumMeteoriteStructure extends Structure {
    public static final MapCodec<CryotheumMeteoriteStructure> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    com.mojang.serialization.Codec.intRange(3, 10).fieldOf("radius")
                            .forGetter(structure -> structure.radius),
                    com.mojang.serialization.Codec.intRange(0, 200).fieldOf("center_y")
                            .forGetter(structure -> structure.centerY),
                    settingsCodec(instance))
                    .apply(instance, (radius, centerY, settings) ->
                            new CryotheumMeteoriteStructure(settings, radius, centerY)));

    private final int radius;
    private final int centerY;

    public CryotheumMeteoriteStructure(StructureSettings settings, int radius, int centerY) {
        super(settings);
        this.radius = radius;
        this.centerY = centerY;
    }

    @Override
    public StructureType<?> type() {
        return ModWorldgen.CRYOTHEUM_METEORITE.get();
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        ChunkPos chunk = context.chunkPos();
        if (!MeteoritePlacement.wantsComet(cn.dancingsnow.neoecoprototype.config
                        .NeoECOPrototypeServerConfig.CRYOTHEUM_METEORITE_ENABLED.get(),
                radius, centerY,
                context.heightAccessor().getMinBuildHeight(), context.heightAccessor().getMaxBuildHeight())) {
            return Optional.empty();
        }
        var center = new BlockPos(chunk.getMiddleBlockX(), centerY, chunk.getMiddleBlockZ());
        return Optional.of(new GenerationStub(center, builder -> builder.addPiece(
                new MeteoritePiece(center, radius))));
    }

    /**
     * The comet itself: an ellipsoid head of sky stone with banded ore inside, a hollow cell-sized room at its
     * centre whose floor is the mother rock, and a tail of ice that leaves the head at about thirty degrees.
     * The rock's face on the tail side is frosted too, so the tail does not start out of thin air.
     */
    public static class MeteoritePiece extends net.minecraft.world.level.levelgen.structure.StructurePiece {
        /** How far the tail reaches past the head's own surface. Measured from the surface, not from the
         * centre: measured from the centre, most of the tail is inside the rock and the part that gets out has
         * already tapered to nothing. */
        private static final double TAIL_PAST_HEAD = 108.0;
        /** AE2's own base radius factor, applied to the head's radius in the direction the tail points. */
        private static final double TAIL_BASE_FACTOR = 0.8;
        /** The frosted patch on the rock, as a multiple of the tail's own base radius. At 1.3 the whole
         * tail-facing side turns to ice, which is not "mostly rock with a little ice"; 0.8 frosts about
         * a third of that side and keeps the join continuous with the icy mantle. */
        private static final double CAP_WIDTH_FACTOR = 0.8;
        /** Ice density at the head, and how fast it thins out toward the tip. */
        private static final double FROST_DENSITY = 0.25;
        private static final double FROST_FADE_POWER = 0.9;
        /** The cone's width falls as fade^TAIL_TAPER_POWER; below 1 the tail stays wider for longer instead of
         *  pinching in straight away. */
        private static final double TAIL_TAPER_POWER = 0.65;
        /** Past this point the density stops falling. The cone is almost nothing at the tip, so a chance that
         *  keeps fading there leaves no visible end to the tail at all. */
        private static final double TIP_FADE = 0.4;
        private static final double TIP_DENSITY_FLOOR = 0.12;
        /** The cells that bridge the tail to the rock: sparse enough that the joint reads as embedded crystals
         *  rather than a solid plug. */
        private static final double ROOT_DENSITY = 0.07;
        /** How much of the tail's icy core carries crystal blocks, and how fast that share thins toward the
         *  tip. Measured over 2 random centres: 203 crystal blocks against the old 303, so adding grette does
         *  not raise the total. */
        private static final double CRYSTAL_SHARE = 0.04;
        private static final double CRYSTAL_FADE_POWER = 0.8;
        /** The three crystal blocks' shares at the head and at the tip: grette dominates next to the rock and
         *  gives way to certus quartz, while energized certus holds a fixed middle share. */
        private static final double GRETTE_NEAR_WEIGHT = 0.72;
        private static final double GRETTE_FAR_WEIGHT = 0.05;
        private static final double ENERGIZED_WEIGHT = 0.22;
        /** Concentric envelopes outside the core cone, so the tail has a soft coma instead of a hard edge: each
         * layer adds this much of the core's radius and keeps this fraction of its density. Three layers make
         * the coma 2.35 times as wide as the cone. */
        private static final int ENVELOPE_LAYERS = 3;
        private static final double ENVELOPE_STEP = 0.45;
        private static final double ENVELOPE_THINNING = 0.45;
        /** The ice mantle wrapping the rock all the way around, with a soft silhouette rather than a hard
         * ellipsoid edge. The old flat 0.5 chance left holes right against the sky stone, so the head read as
         * loose blue gravel; a 4-cell crust then wrapped it but ended too abruptly. Now the first layer is
         * near-continuous ice (0.72-0.96), fading over {@link #COMA_LEAD_SPAN} cells on the face the comet
         * dives with and {@link #COMA_SHELL} on the tail side, where it joins the tail. The colour steps
         * outward from blue/packed ice at the rock to pale packed and translucent ice in the wisps, so the
         * head reads as a dense core dissolving into a soft coma. Around a radius-10 rock that is ~5640 ice
         * cells, ~2410 of them in the inner 1.5 cells. */
        private static final int COMA_SHELL = 7;
        private static final double COMA_LEAD_SPAN = 4.5;
        private static final double COMA_DENSITY = 0.96;
        private static final double COMA_FADE_POWER = 1.4;
        /** Fifteen degrees, and always pointing up: a tail behind and above the rock is what makes the rock
         * read as diving. A random pitch made half the comets in the End look like they were climbing away. */
        private static final double TAIL_SINE = 0.2588190451;
        private static final double TAIL_COSINE = Math.sqrt(1.0 - TAIL_SINE * TAIL_SINE);
        /** Every roll in the piece is seeded from the block position, because a structure is written one chunk
         * at a time and a roll taken from a shared stream would answer differently in every chunk. These keep
         * the passes independent of each other: the same cell is asked twice by some of them, and the same
         * seed would give the same answer. */
        private static final long SALT_DIRECTION = 4242L;
        private static final long SALT_TAIL = 777L;
        private static final long SALT_CAP = 1234L;
        private static final long SALT_COMA = 555L;
        private static final long SALT_FLOOR = 981234567L;
        private final BlockPos center;
        private final int radius;
        private final Tail tail;
        /** The blocks that come from mods we depend on, resolved once per piece. {@link #state} builds a
         * ResourceLocation and walks the block registry, and the rock is several thousand cells wide. */
        private final BlockState shell;
        private final BlockState cryotheumOre;
        private final BlockState energizedBlock;
        private final BlockState gretteBlock;
        private final BlockState quartzBlock;
        /** The room's five floor picks and the three buds that can sit on them, in AE2's order: index 0 of the
         * floor is the block that grows nothing. */
        private final Block[] floor;
        private final Block[] buds;

        MeteoritePiece(BlockPos center, int radius) {
            this(ModWorldgen.METEORITE_PIECE.get(), center, radius, cometBox(center, radius));
        }

        MeteoritePiece(net.minecraft.nbt.CompoundTag tag) {
            this(new BlockPos(tag.getInt("Cx"), tag.getInt("Cy"), tag.getInt("Cz")), tag.getInt("Radius"));
        }

        private MeteoritePiece(StructurePieceType type, BlockPos center, int radius, BoundingBox box) {
            super(type, 0, box);
            this.center = center;
            this.radius = radius;
            this.tail = tailDirection(center);
            // Resolved here rather than in a static field: this class is initialized as soon as the piece type
            // is registered, and the block registry is not guaranteed to be filled at that moment.
            this.shell = state("ae2", "sky_stone_block", Blocks.END_STONE);
            this.cryotheumOre = ModRegistration.SKY_STONE_CRYOTHEUM_ORE_BLOCK.get().defaultBlockState();
            this.energizedBlock = state("neoecoae", "energized_crystal_block", Blocks.END_STONE);
            this.gretteBlock = ModRegistration.GRETTE_CRYSTAL_BLOCK.get().defaultBlockState();
            this.quartzBlock = state("ae2", "quartz_block", Blocks.BLUE_ICE);
            this.floor = new Block[]{ModRegistration.GRETTE_CRYSTAL_BLOCK.get(),
                    ModRegistration.DAMAGED_BUDDING_GRETTE.get(), ModRegistration.CHIPPED_BUDDING_GRETTE.get(),
                    ModRegistration.FLAWED_BUDDING_GRETTE.get(), ModRegistration.FLAWLESS_BUDDING_GRETTE.get()};
            this.buds = new Block[]{ModRegistration.SMALL_GRETTE_BUD.get(), ModRegistration.MEDIUM_GRETTE_BUD.get(),
                    ModRegistration.LARGE_GRETTE_BUD.get()};
        }

        @Override
        protected void addAdditionalSaveData(
                net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext context,
                net.minecraft.nbt.CompoundTag tag) {
            tag.putInt("Cx", center.getX());
            tag.putInt("Cy", center.getY());
            tag.putInt("Cz", center.getZ());
            tag.putInt("Radius", radius);
        }

        /**
         * One of the four horizontal azimuths, drawn from a seed of the centre so every chunk that writes this
         * rock points its tail the same way. The pitch is not random: see {@link #TAIL_SINE}.
         */
        private static Tail tailDirection(BlockPos center) {
            var rolls = RandomSource.create(Mth.getSeed(center) + SALT_DIRECTION);
            int spin = rolls.nextInt(4);
            double ax = switch (spin) {
                case 0 -> 1.0;
                case 2 -> -1.0;
                default -> 0.0;
            };
            double az = switch (spin) {
                case 1 -> 1.0;
                case 3 -> -1.0;
                default -> 0.0;
            };
            return new Tail(ax * TAIL_COSINE, TAIL_SINE, az * TAIL_COSINE);
        }

        /** How far the ellipsoid reaches along an axis whose weight is this: 0.7 sideways, 1.4 above, 0.8 below. */
        private static double headExtent(int radius, double weight) {
            return radius / Math.sqrt(weight);
        }

        /** The same quadratic form AE2's shape test uses: its value is r² on the surface, so a bigger radius is
         * the same shape grown by that much - which is how the coma shell around the rock is tested. */
        private static double shapeValue(int dx, int dy, int dz) {
            return dx * dx * 0.7 + dy * dy * (dy > 0 ? 1.4 : 0.8) + dz * dz * 0.7;
        }

        /** AE2's own shape test: a dome, flattened on top of the centre and slightly deeper below it. */
        private static boolean insideRock(int dx, int dy, int dz, int radius) {
            return shapeValue(dx, dy, dz) < (double) radius * radius;
        }

        /**
         * A unit vector, plus the two projections the tail and the frost cap are measured on. The tail is no
         * longer a lattice direction, so everything about it is dot products rather than axis steps.
         */
        record Tail(double x, double y, double z) {
            /** Solve the head's ellipsoid for this ray, using the same weights as the shape test. */
            double headExtent(int radius) {
                return radius / Math.sqrt(x * x * 0.7 + z * z * 0.7 + y * y * (y > 0 ? 1.4 : 0.8));
            }

            double along(int dx, int dy, int dz) {
                return dx * x + dy * y + dz * z;
            }

            double acrossSquared(int dx, int dy, int dz) {
                double t = along(dx, dy, dz);
                return dx * dx + dy * dy + dz * dz - t * t;
            }

            /** The nearest whole-block steps outward: the horizontal one and the pitched one both count. */
            int outwardX() {
                return (int) Math.signum(x);
            }

            int outwardY() {
                return (int) Math.signum(y);
            }

            int outwardZ() {
                return (int) Math.signum(z);
            }
        }

        /** The core cone's radius where it leaves the head. */
        private static double tailBase(int radius, Tail tail) {
            return TAIL_BASE_FACTOR * tail.headExtent(radius);
        }

        /** How far out the last envelope reaches: the box has to cover it or the coma gets clipped. */
        private static double comaRadius(int radius, Tail tail) {
            return tailBase(radius, tail) * (1.0 + ENVELOPE_LAYERS * ENVELOPE_STEP);
        }

        /** Low/high per axis: the comet is wide only around its head and long only along its own tail. */
        private static int[] extents(int radius, Tail tail) {
            double base = comaRadius(radius, tail);
            double end = tail.headExtent(radius) + TAIL_PAST_HEAD;
            // The coma wraps the rock on the sides and behind it too, so the box has to reach past the stone.
            int lateral = (int) Math.ceil(headExtent(radius, 0.7)) + COMA_SHELL;
            int[] extents = new int[6];
            extents[0] = -(tail.x() >= 0 ? lateral : (int) Math.ceil(end * Math.abs(tail.x()) + base));
            extents[1] = tail.x() >= 0 ? (int) Math.ceil(end * Math.abs(tail.x()) + base) : lateral;
            extents[2] = -(tail.y() >= 0 ? lateral : (int) Math.ceil(end * Math.abs(tail.y()) + base));
            extents[3] = tail.y() >= 0 ? (int) Math.ceil(end * Math.abs(tail.y()) + base) : lateral;
            extents[4] = -(tail.z() >= 0 ? lateral : (int) Math.ceil(end * Math.abs(tail.z()) + base));
            extents[5] = tail.z() >= 0 ? (int) Math.ceil(end * Math.abs(tail.z()) + base) : lateral;
            return extents;
        }

        private static BoundingBox cometBox(BlockPos center, int radius) {
            int[] e = extents(radius, tailDirection(center));
            return BoundingBox.fromCorners(
                    center.offset(e[0], e[2], e[4]), center.offset(e[1], e[3], e[5]));
        }

        @Override
        public void postProcess(WorldGenLevel level, net.minecraft.world.level.StructureManager manager,
                                net.minecraft.world.level.chunk.ChunkGenerator generator, RandomSource random,
                                BoundingBox restriction, ChunkPos chunkPos, BlockPos pivot) {
            placeHead(level, restriction);
            placeTail(level, restriction);
            placeComa(level, restriction);
            // Last, so nothing that runs after it can bury the one block a player came for.
            placeCore(center, (pos, state) -> put(level, restriction, pos, state));
        }

        /**
         * The cell at the heart of every comet: the meteorite core, and the only thing a dissociation table
         * takes as input. Reached through a sink rather than a level so the suite can ask where it lands
         * without generating an End island - the piece itself only ever runs in the End.
         */
        public static void placeCore(BlockPos center,
                              java.util.function.BiConsumer<BlockPos, BlockState> put) {
            put.accept(center, ModRegistration.METEORITE_CORE.get().defaultBlockState());
        }

        /**
         * The chance the ice mantle puts a block in an exterior cell. Cells inside the rock are excluded:
         * the central room is hollow air around the mother rock floor, buds and core, and once the crust
         * became near-solid the old pass filled that room solid with ice (chance above 1 at negative depth).
         *
         * <p>{@code sqrt(shape) - radius} is how far a cell sits outside the rock in the dome's own units.
         * The mantle is thin on the leading face and thickens toward the tail so the sky stone still shows
         * from the front while the back of the head merges into the tail.
         */
        static double comaChance(int dx, int dy, int dz, int radius, Tail tail) {
            double shape = shapeValue(dx, dy, dz);
            if (insideRock(dx, dy, dz, radius)
                    || shape >= (double) (radius + COMA_SHELL) * (radius + COMA_SHELL)) {
                return 0.0;
            }
            double depth = Math.sqrt(shape) - radius;
            double facing = Mth.clamp(tail.along(dx, dy, dz) / radius, -1.0, 1.0);
            double span = COMA_LEAD_SPAN + (COMA_SHELL - COMA_LEAD_SPAN) * (0.5 + 0.5 * facing);
            return COMA_DENSITY * Math.pow(Math.max(0.0, 1.0 - depth / span), COMA_FADE_POWER);
        }

        /**
         * The coma that wraps the rock itself: a shell a few blocks thick hugging the same dome the meteorite
         * uses, thinning outward. It never overwrites anything - the head, the tail and the frost on the join are
         * all laid before it runs, and it only fills cells the world has nothing in.
         */
        private void placeComa(WorldGenLevel level, BoundingBox restriction) {
            int reach = (int) Math.ceil(headExtent(radius, 0.7)) + COMA_SHELL;
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dy = -reach; dy <= reach; dy++) {
                    for (int dz = -reach; dz <= reach; dz++) {
                        var pos = center.offset(dx, dy, dz);
                        if (!restriction.isInside(pos) || !level.isEmptyBlock(pos)) {
                            continue;
                        }
                        double chance = comaChance(dx, dy, dz, radius, tail);
                        if (chance <= 0.0) {
                            continue;
                        }
                        var rolls = RandomSource.create(Mth.getSeed(pos) + SALT_COMA);
                        if (rolls.nextDouble() > chance) {
                            continue;
                        }
                        // Blue and packed ice against the rock, pale packed ice in the middle, translucent
                        // plain ice in the outer wisps: the colour softens outward along with the density.
                        double depth = Math.sqrt(shapeValue(dx, dy, dz)) - radius;
                        BlockState ice = depth < 0.8 ? frostOf(rolls)
                                : depth < 2.5 && rolls.nextBoolean()
                                        ? Blocks.PACKED_ICE.defaultBlockState()
                                        : Blocks.ICE.defaultBlockState();
                        put(level, restriction, pos, ice);
                    }
                }
            }
        }

        private void placeHead(WorldGenLevel level, BoundingBox restriction) {
            int lateral = (int) Math.ceil(headExtent(radius, 0.7));
            for (int dx = -lateral; dx <= lateral; dx++) {
                for (int dy = -lateral; dy <= lateral; dy++) {
                    for (int dz = -lateral; dz <= lateral; dz++) {
                        if (!insideRock(dx, dy, dz, radius)) {
                            continue;
                        }
                        if (Math.abs(dx) <= 1 && Math.abs(dy) <= 1 && Math.abs(dz) <= 1) {
                            // The room is only its floor: AE2 never writes the other cells, and neither do we -
                            // the End's void is already air, and writing air here would clobber the bud that
                            // the row below just hung one cell up.
                            if (dy == -1) {
                                placeFloorCell(level, restriction, dx, dy, dz);
                            }
                            continue;
                        }
                        // Ore never shows on the outside: the outermost layer is shell whatever the band says,
                        // and that includes the walls of the centre room, which are one cell from the void too.
                        var rock = isSkin(dx, dy, dz, radius) ? shell : stateFor(dx, dy, dz);
                        var frost = rock.getBlock() == shell.getBlock() ? surfaceFrostAt(dx, dy, dz) : null;
                        put(level, restriction, center.offset(dx, dy, dz), frost == null ? rock : frost);
                    }
                }
            }
        }

        /** The outermost layer of the rock: any cell with a neighbour that is not rock. */
        private static boolean isSkin(int dx, int dy, int dz, int radius) {
            return !insideRock(dx + 1, dy, dz, radius) || !insideRock(dx - 1, dy, dz, radius)
                    || !insideRock(dx, dy + 1, dz, radius) || !insideRock(dx, dy - 1, dz, radius)
                    || !insideRock(dx, dy, dz + 1, radius) || !insideRock(dx, dy, dz - 1, radius);
        }

        /**
         * The tail is a projection test now, not a walk: its pitch is not a lattice direction.
         *
         * <p>It reaches back toward the centre rather than starting at the ellipsoid's skin - the cells between
         * the two are what would otherwise read as a gap between rock and tail, and they take the same sparse
         * crystal mix as the tail's root, dominated by grette. Nothing is filled solid: the same chance decides
         * every cell, and the rock wins wherever the two overlap, which is what stops the extension at the
         * meteorite's surface instead of tunnelling in.
         */
        private void placeTail(WorldGenLevel level, BoundingBox restriction) {
            int[] e = extents(radius, tail);
            double start = tail.headExtent(radius);
            double base = TAIL_BASE_FACTOR * start;
            for (int dx = e[0]; dx <= e[1]; dx++) {
                for (int dy = e[2]; dy <= e[3]; dy++) {
                    for (int dz = e[4]; dz <= e[5]; dz++) {
                        double along = tail.along(dx, dy, dz);
                        if (along <= 0.0 || along > start + TAIL_PAST_HEAD) {
                            continue;
                        }
                        if (insideRock(dx, dy, dz, radius)) {
                            continue;
                        }
                        // Capped at 1: short of the head's own radius the cone would otherwise be wider than
                        // its base and the chance would exceed a certainty.
                        double fade = Math.min(1.0, 1.0 - (along - start) / TAIL_PAST_HEAD);
                        int layer = envelopeLayer(tail.acrossSquared(dx, dy, dz),
                                base * Math.pow(fade, TAIL_TAPER_POWER));
                        if (layer < 0) {
                            continue;
                        }
                        var pos = center.offset(dx, dy, dz);
                        var rolls = RandomSource.create(Mth.getSeed(pos) + SALT_TAIL);
                        double chance = along < start ? ROOT_DENSITY
                                : FROST_DENSITY * Math.pow(fade, FROST_FADE_POWER);
                        if (along >= start && fade <= TIP_FADE) {
                            chance = Math.max(chance, TIP_DENSITY_FLOOR);
                        }
                        if (layer > 0) {
                            chance *= Math.pow(ENVELOPE_THINNING, layer);
                        }
                        if (rolls.nextDouble() > chance) {
                            continue;
                        }
                        // The core keeps the ice and sparse crystal mix; the coma around it is plain ice, the
                        // soft translucent one, so the edge reads as glow rather than as stacked blocks.
                        put(level, restriction, pos, layer > 0 ? Blocks.ICE.defaultBlockState()
                                : along < start ? tailCrystal(rolls, 1.0) : tailBlock(rolls, fade));
                    }
                }
            }
        }

        /**
         * Which ring of the coma a cell falls in: 0 is the tail's own cone, higher numbers are the envelopes
         * outside it, and -1 is past the last of them.
         */
        private static int envelopeLayer(double acrossSquared, double coreWidth) {
            for (int layer = 0; layer <= ENVELOPE_LAYERS; layer++) {
                double edge = coreWidth * (1.0 + layer * ENVELOPE_STEP);
                if (acrossSquared <= edge * edge) {
                    return layer;
                }
            }
            return -1;
        }

        /** What the tail's core is made of at this point along it: mostly the three ices with crystal blocks
         * embedded sparsely, thinning out toward the tip. */
        private BlockState tailBlock(RandomSource rolls, double fade) {
            if (rolls.nextDouble() < CRYSTAL_SHARE * Math.pow(fade, CRYSTAL_FADE_POWER)) {
                return tailCrystal(rolls, fade);
            }
            return frostOf(rolls);
        }

        /** One of the three crystal blocks. Grette takes most of the share near the meteorite and drops off
         * toward the tip, energized certus stays a fixed middle share, and certus quartz takes the rest. */
        private BlockState tailCrystal(RandomSource rolls, double fade) {
            double grette = GRETTE_FAR_WEIGHT + (GRETTE_NEAR_WEIGHT - GRETTE_FAR_WEIGHT) * fade;
            double pick = rolls.nextDouble();
            if (pick < grette) {
                return gretteBlock;
            }
            return pick < grette + ENERGIZED_WEIGHT ? energizedBlock : quartzBlock;
        }

        /**
         * Frost on the face of the rock the tail leaves from, so the join reads as one object: every rock cell
         * within most of the tail's own width whose outward step leaves the rock turns to ice. Only the shell
         * is replaced, so the rest of the face stays meteorite and the ore pockets still show through.
         */
        private BlockState surfaceFrostAt(int dx, int dy, int dz) {
            if (tail.along(dx, dy, dz) <= 0.0) {
                return null;
            }
            double cap = TAIL_BASE_FACTOR * tail.headExtent(radius) * CAP_WIDTH_FACTOR;
            if (tail.acrossSquared(dx, dy, dz) > cap * cap) {
                return null;
            }
            // Both whole-block steps that lean toward the tail count as outward, because the tail's own
            // direction is not one of them: the patch then wraps the join instead of sitting on the equator.
            if (insideRock(dx + tail.outwardX(), dy, dz, radius)
                    && insideRock(dx, dy + tail.outwardY(), dz, radius)
                    && insideRock(dx, dy, dz + tail.outwardZ(), radius)) {
                return null;
            }
            return frostOf(RandomSource.create(Mth.getSeed(center.offset(dx, dy, dz)) + SALT_CAP));
        }

        /** The three ices the tail is made of: 20% plain ice, 25% packed ice, the rest blue ice. */
        private static BlockState frostOf(RandomSource rolls) {
            int pick = rolls.nextInt(100);
            if (pick < 20) {
                return Blocks.ICE.defaultBlockState();
            }
            return pick < 45 ? Blocks.PACKED_ICE.defaultBlockState() : Blocks.BLUE_ICE.defaultBlockState();
        }

        /**
         * One cell of the room's floor, plus the bud it grows upward when it is a mother rock.
         *
         * <p>Both rolls come from a seed of this position rather than from the shared worldgen random, because
         * a structure is written one chunk at a time: a roll taken from a stream would give every chunk a
         * different answer for the same cell. The dead centre gets its floor block but no bud - that is the
         * column AE2 keeps clear for its mysterious cube, and here it stays the one place in the room where
         * nothing sits at head height.
         */
        private void placeFloorCell(WorldGenLevel level, BoundingBox restriction, int dx, int dy, int dz) {
            var rolls = RandomSource.create(Mth.getSeed(center.offset(dx, dy, dz)) + SALT_FLOOR);
            int index = rolls.nextInt(floor.length);
            put(level, restriction, center.offset(dx, dy, dz), floor[index].defaultBlockState());
            if (index == 0 || (dx == 0 && dz == 0) || rolls.nextFloat() > 0.7f) {
                return;
            }
            var bud = buds[rolls.nextInt(buds.length)].defaultBlockState()
                    .setValue(net.minecraft.world.level.block.AmethystClusterBlock.FACING, Direction.UP);
            put(level, restriction, center.offset(dx, dy + 1, dz), bud);
        }

        private static void put(WorldGenLevel level, BoundingBox restriction, BlockPos pos, BlockState state) {
            if (restriction.isInside(pos)) {
                level.setBlock(pos, state, Block.UPDATE_KNOWN_SHAPE);
            }
        }

        /**
         * The bands are a function of the world position, not of the shared worldgen random: a structure is
         * written one chunk at a time, and anything random per call would come out different in every chunk.
         *
         * <p>Only the meteorite's own cryotheum ore is mixed in - the sky-stone host keeps the rock one
         * material instead of turning the comet into an ore bag of eco tungsten, aluminum and End stone.
         * The slow band places where ore may appear and a lower-frequency grain breaks it into veins
         * embedded in the sky stone. Over 40 random centres that leaves about 15% of the interior as ore
         * in pockets averaging ~41 blocks rather than ~9-block speckles, so the blue reads as crystal
         * inside a solid rock instead of an even dusting. Only the interior ever shows ore;
         * {@link #isSkin} covers the outer layer with sky stone.
         *
         * <p>The shell is AE2's sky stone rather than end stone because a floating End rock made of the
         * End's own ground reads as a piece of scenery that was always there; sky stone is what tells the
         * player this fell in from somewhere else.
         */
        private BlockState stateFor(int dx, int dy, int dz) {
            double band = Math.sin(dx * 0.78 + center.getX() * 0.11)
                    + Math.cos(dz * 0.71 + center.getZ() * 0.13)
                    + Math.sin(dy * 0.9);
            double grain = Math.sin(dx * 1.15 + dy * 0.85 + center.getX() * 0.07)
                    + Math.cos(dz * 1.05 - dy * 0.75 + center.getZ() * 0.09);
            return band < -0.9 && grain > -0.15 ? cryotheumOre : shell;
        }

        /** A block from a mod we depend on; end stone stands in if the id is ever gone. */
        private static BlockState state(String namespace, String path, Block fallback) {
            Block found = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(namespace, path));
            return (found == null || found == Blocks.AIR ? fallback : found).defaultBlockState();
        }
    }
}
