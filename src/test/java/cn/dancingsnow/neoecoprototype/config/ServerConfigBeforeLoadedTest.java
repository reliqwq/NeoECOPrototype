package cn.dancingsnow.neoecoprototype.config;

import cn.dancingsnow.neoecoprototype.blockentity.wireless.WirelessChannelModuleBlockEntity;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A player who has this addon on the client and joins a server without it never receives the SERVER config:
 * NeoForge only fills the loaded handle from the server's {@code ConfigSync} task, so {@code get()} throws
 * {@code IllegalStateException: Cannot get config value before config is loaded} from whatever runs next. The
 * 1.4.3 report put the throw inside {@code LevelTickEvent.Post} and {@code ClientChunkCache
 * .replaceWithPacketData}, which killed the client on joining.
 *
 * <p>A plain JVM is exactly that state - nothing here registers the spec - so the crash condition reproduces
 * as a unit test instead of needing a second-hand server.</p>
 */
class ServerConfigBeforeLoadedTest {

    /** Files whose every read sits behind a {@code ServerLevel} parameter or a client-side early return. */
    private static final Set<String> SERVER_ONLY_BY_CONSTRUCTION = Set.of(
            "config/NeoECOPrototypeServerConfig.java",          // the definitions themselves
            "event/WirelessLinks.java",                          // every method takes ServerLevel
            "items/SimplifyStructureExpansionCardItem.java",     // handOverTicket(ServerLevel, ...)
            "blockentity/crafting/SimplifyCraftingSystemBlockEntity.java", // applyMindMood returns early on client
            "worldgen/ConfigGatedOreFeature.java",               // feature runs during generation
            "worldgen/CryotheumMeteoriteStructure.java",         // structure enable check, server side
            "gametest/NeoECOPrototypeGameTests.java");          // the suite asserts the loaded values

    @Test
    void rawReadBeforeLoadThrowsTheUpstreamMessage() {
        assertFalse(NeoECOPrototypeServerConfig.SPEC.isLoaded(),
                "expected an unloaded spec in a plain JVM - that is the joining-a-foreign-server state");
        IllegalStateException failure = assertThrows(IllegalStateException.class,
                NeoECOPrototypeServerConfig.WIRELESS_LINKS::get);
        assertTrue(failure.getMessage().contains("before config is loaded"),
                () -> "expected the upstream precondition message, got: " + failure.getMessage());
    }

    @Test
    void currentAnswersTheShippedDefaultInsteadOfThrowing() {
        assertEquals(NeoECOPrototypeServerConfig.WIRELESS_LINKS.getDefault(),
                NeoECOPrototypeServerConfig.current(NeoECOPrototypeServerConfig.WIRELESS_LINKS),
                "a boolean key must answer its own default while unloaded");
        assertEquals(NeoECOPrototypeServerConfig.CRYOTHEUM_ORE_FREEZE_TICKS.getDefault(),
                NeoECOPrototypeServerConfig.current(NeoECOPrototypeServerConfig.CRYOTHEUM_ORE_FREEZE_TICKS),
                "an int key must answer its own default while unloaded");
        assertEquals(NeoECOPrototypeServerConfig.L1_CPU_TOTAL_BYTES.getDefault(),
                NeoECOPrototypeServerConfig.current(NeoECOPrototypeServerConfig.L1_CPU_TOTAL_BYTES),
                "a long key must answer its own default while unloaded");
    }

    @Test
    void theEnergizedCellShipsAtTwelveMiB() {
        assertEquals(12L << 20, NeoECOPrototypeServerConfig.ENERGIZED_CELL_TOTAL_BYTES.getDefault(),
                "CE1R ships at 12 MiB, not the previous 5 MiB plus 30%");
        assertEquals(12L << 20, NeoECOPrototypeServerConfig.current(
                        NeoECOPrototypeServerConfig.ENERGIZED_CELL_TOTAL_BYTES),
                "an unloaded SERVER config has to answer the shipped 12 MiB default");
    }

    /**
     * The charged lattice ships at 80% direct hurt and 20% bolt: both paths cost five health, so only the
     * visual changes. The key's own default and the unloaded {@code current(...)} read have to agree with
     * the shipped constant, or a client joining a server without the addon would answer the old 90%.
     */
    @Test
    void theChargedLatticeDischargeShipsAtEightTenths() {
        assertEquals(8, NeoECOPrototypeServerConfig.DISCHARGE_INJURY_CHANCE_DEFAULT,
                "the discharge ships at 8/10 direct hurt, not the earlier 9/10");
        assertEquals(8, NeoECOPrototypeServerConfig.DISCHARGE_INJURY_CHANCE.getDefault(),
                "the key's own default has to match the constant the jar ships with");
        assertEquals(8, NeoECOPrototypeServerConfig.current(
                        NeoECOPrototypeServerConfig.DISCHARGE_INJURY_CHANCE),
                "an unloaded SERVER config has to answer 8/10 instead of throwing");
    }

    /**
     * The migration-drive refund switch ships in the state the design asks for: the blocks a swap replaces
     * are not handed back (the disk is the whole price). It is read through {@code current(...)} so a client
     * that never received the server's copy still answers that number instead of throwing.
     */
    @Test
    void theMigrationDriveRefundSwitchShipsOff() {
        assertFalse(NeoECOPrototypeServerConfig.MIGRATION_DRIVE_REFUND_BLOCKS_DEFAULT,
                "the refund ships off: a disk is the whole price of the rung it buys");
        assertFalse(NeoECOPrototypeServerConfig.MIGRATION_DRIVE_REFUND_BLOCKS.getDefault(),
                "the refund key's own default has to match the constant the pack ships with");
        assertEquals(NeoECOPrototypeServerConfig.MIGRATION_DRIVE_REFUND_BLOCKS.getDefault(),
                NeoECOPrototypeServerConfig.current(
                        NeoECOPrototypeServerConfig.MIGRATION_DRIVE_REFUND_BLOCKS),
                "an unloaded SERVER config has to answer the shipped refund default, not throw");
    }

    /**
     * The assembler's per-cycle batch ceiling ships at 64 runs: one full stack of a one-per-craft
     * processor, which is exactly what a single cycle ejects without routing anything into the network.
     * A pack that wants the wider batch raises it, up to the recipes' own ceiling of 192 runs; one that
     * wants the machine stricter turns it down, as far as one run. Matching eco's batched push at 128 was
     * tried and reverted -- that path's five-tick throttle made throughput worse, not better.
     */
    @Test
    void theAssemblerBatchCeilingShipsAtOneOutputStack() {
        assertEquals(64, NeoECOPrototypeServerConfig.PROCESSOR_ASSEMBLER_MAX_RUNS_PER_CYCLE_DEFAULT,
                "the ceiling ships at 64 runs - one full stack of a one-per-craft processor");
        assertEquals(192, NeoECOPrototypeServerConfig.PROCESSOR_ASSEMBLER_MAX_RUNS_PER_CYCLE_LIMIT,
                "the range top is what the recipes themselves allow: 576 items in the grid / 3 per run");
        assertTrue(NeoECOPrototypeServerConfig.PROCESSOR_ASSEMBLER_MAX_RUNS_PER_CYCLE_DEFAULT
                        <= NeoECOPrototypeServerConfig.PROCESSOR_ASSEMBLER_MAX_RUNS_PER_CYCLE_LIMIT,
                "the shipped default has to sit inside the range the key accepts");
        assertEquals(NeoECOPrototypeServerConfig.PROCESSOR_ASSEMBLER_MAX_RUNS_PER_CYCLE_DEFAULT,
                NeoECOPrototypeServerConfig.PROCESSOR_ASSEMBLER_MAX_RUNS_PER_CYCLE.getDefault(),
                "the key's own default has to match the constant the jar ships with");
    }

    /**
     * Both interfaces' FE payouts ship at their tier's number and floor at zero when a pack turns them
     * negative. They are free sources on top of the AE generation, so the defaults are price signals, not
     * measurements; the getters, not the specs, apply the floor and answer the shipped default before load.
     */
    @Test
    void theInterfaceFePayoutsShipAtTheirTierNumbers() {
        assertEquals(180, NeoECOPrototypeServerConfig.POWERED_INTERFACE_FE_GENERATION_RATE_DEFAULT,
                "the L1 FE payout ships at 180 - a top-up, not a replacement for real FE infrastructure");
        assertEquals(NeoECOPrototypeServerConfig.POWERED_INTERFACE_FE_GENERATION_RATE_DEFAULT,
                NeoECOPrototypeServerConfig.POWERED_INTERFACE_FE_GENERATION_RATE.getDefault(),
                "the L1 key's own default has to match the constant the jar ships with");
        assertEquals(180, NeoECOPrototypeServerConfig.poweredInterfaceFePerTick(),
                "an unloaded config reads the shipped L1 default, never throws");
        assertEquals(4800, NeoECOPrototypeServerConfig.SUPERCONDUCTIVE_FE_GENERATION_RATE_DEFAULT,
                "the higher tier ships at 4.8k FE/t");
        assertEquals(NeoECOPrototypeServerConfig.SUPERCONDUCTIVE_FE_GENERATION_RATE_DEFAULT,
                NeoECOPrototypeServerConfig.SUPERCONDUCTIVE_FE_GENERATION_RATE.getDefault(),
                "the higher-tier key's own default has to match the constant the jar ships with");
        assertEquals(4800, NeoECOPrototypeServerConfig.superconductiveInterfaceFePerTick(),
                "an unloaded config reads the shipped higher-tier default, never throws");
    }

    /**
     * The bind range a player gets with no booster installed is the number the guide and the config comment
     * both name, and the four rungs above it are that number doubled three times and then lifted. The ladder
     * is arithmetic on this default, so the default and the arithmetic are pinned together - and so is the
     * spelling of "no limit": 1.4.11 moved it from 0 to 100000 because a 0 in an existing file cannot be read
     * as an author's choice (that release shipped the switch off, with no wireless recipe and no module).
     */
    @Test
    void theBindRangeShipsAtFiftyBlocksAndTheLadderDoublesIt() {
        assertEquals(50, NeoECOPrototypeServerConfig.WIRELESS_MAX_RANGE_BLOCKS.getDefault(),
                "the range ships at 50 blocks; 100000 is the no-limit spelling and 0 follows the default");
        assertEquals(50, WirelessChannelModuleBlockEntity.rangeWithBoosters(50, 0), "no card is no change");
        assertEquals(100, WirelessChannelModuleBlockEntity.rangeWithBoosters(50, 1), "one card doubles it");
        assertEquals(200, WirelessChannelModuleBlockEntity.rangeWithBoosters(50, 2), "two cards double it again");
        assertEquals(400, WirelessChannelModuleBlockEntity.rangeWithBoosters(50, 3), "three cards is the last"
                + " rung that still names a distance");
        assertEquals(0, WirelessChannelModuleBlockEntity.rangeWithBoosters(50, 4), "four cards lift the gate"
                + " rather than raising the number");
        assertEquals(50, WirelessChannelModuleBlockEntity.rangeWithBoosters(0, 0), "a leftover 0 from a"
                + " 1.4.10-era file follows the default instead of lifting the gate");
        assertEquals(200, WirelessChannelModuleBlockEntity.rangeWithBoosters(0, 2), "and the ladder still"
                + " multiplies what the default resolved to");
        assertEquals(0, WirelessChannelModuleBlockEntity.rangeWithBoosters(100000, 0), "the top of the"
                + " declared range is the explicit no limit");
    }

    /**
     * The textual half of the fix: a client-reachable file must not read a raw value. Scanning the source
     * rather than the bytecode because the property is "which file is this line in", and the read is legal
     * the moment the enclosing method takes a ServerLevel.
     */
    @Test
    void noClientReachableFileReadsARawServerConfigValue() throws IOException {
        Path sourceRoot = mainSourceRoot();
        Pattern raw = Pattern.compile(
                "NeoECOPrototypeServerConfig\\s*\\n?\\s*\\.\\s*([A-Z0-9_]+)\\s*\\.\\s*get\\s*\\(\\s*\\)");
        List<String> offenders = new ArrayList<>();
        List<String> scanned = new ArrayList<>();
        try (var paths = Files.walk(sourceRoot)) {
            for (Path path : paths.filter(p -> p.toString().endsWith(".java")).toList()) {
                String relative = sourceRoot.relativize(path).toString()
                        .replace(java.io.File.separatorChar, '/');
                scanned.add(relative);
                boolean serverOnly = SERVER_ONLY_BY_CONSTRUCTION.stream().anyMatch(relative::endsWith);
                if (serverOnly) {
                    continue;
                }
                Matcher matcher = raw.matcher(Files.readString(path));
                while (matcher.find()) {
                    offenders.add(relative + " -> " + matcher.group(1));
                }
            }
        }
        assertTrue(scanned.size() > 100,
                () -> "the scan found only " + scanned.size() + " java files - wrong source root, so this "
                        + "guard proves nothing: " + sourceRoot);
        assertEquals(List.of(), offenders,
                () -> "these client-reachable files still read a raw SERVER value and will throw for a player "
                        + "who joins a server without this addon, expected NeoECOPrototypeServerConfig.current(...): "
                        + offenders);
    }

    private static Path mainSourceRoot() {
        Path cursor = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        for (int depth = 0; depth < 4 && cursor != null; depth++, cursor = cursor.getParent()) {
            Path candidate = cursor.resolve("src").resolve("main").resolve("java");
            if (Files.isDirectory(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("no src/main/java under " + System.getProperty("user.dir")
                + " - the guard cannot scan, so it must fail rather than pass quietly");
    }
}
