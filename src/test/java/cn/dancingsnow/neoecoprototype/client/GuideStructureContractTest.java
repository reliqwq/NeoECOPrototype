package cn.dancingsnow.neoecoprototype.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

final class GuideStructureContractTest {

    private static final Path GUIDE = Path.of("src/main/resources/assets/neoecoprototype/ae2guide");

    private static final Set<String> RETIRED = Set.of(
            "matrix_types.md", "small_bulk_matrices.md", "flux_storage.md", "singularity_cell.md",
            "kubejs.md", "energized_energy_cells.md", "processor_assembly_card.md",
            "energized_me_chest.md", "ae2_cpu_blocks.md", "superconductive_interface.md");

    private static final Set<String> KEPT = Set.of(
            "index.md", "storage_system.md", "processor_assembler.md",
            "ae2_upgrade_cards.md", "flash_ascension_drives.md", "computation_system.md",
            "crafting_system.md", "powered_interface.md", "subsystem_channel_module.md",
            "source_rock_resources.md");

    @Test
    void retiredPagesAreAbsentFromSourcesAndClasspath() throws Exception {
        for (String lang : new String[]{"neoecoprototype_intro", "_zh_cn/neoecoprototype_intro"}) {
            Path dir = GUIDE.resolve(lang);
            Set<String> onDisk;
            try (var stream = Files.list(dir)) {
                onDisk = stream.map(p -> p.getFileName().toString())
                        .filter(n -> n.endsWith(".md"))
                        .collect(Collectors.toSet());
            }
            assertEquals(KEPT, onDisk, lang + " must ship exactly the consolidated guide pages");
            String resRoot = "assets/neoecoprototype/ae2guide/" + lang + "/";
            for (String name : RETIRED) {
                assertFalse(Files.exists(dir.resolve(name)), "retired source page still on disk: " + name);
                assertNull(GuideStructureContractTest.class.getClassLoader().getResource(resRoot + name),
                        "retired guide page still packaged: " + name);
            }
        }
    }

    @Test
    void keptPagesHaveNoTablesAndEveryLocalLinkResolves() throws IOException {
        Pattern mdRef = Pattern.compile("(?<![:/\\w])([A-Za-z0-9_]+\\.md)");
        for (String lang : new String[]{"neoecoprototype_intro", "_zh_cn/neoecoprototype_intro"}) {
            for (String name : KEPT) {
                String text = Files.readString(GUIDE.resolve(lang).resolve(name));
                assertFalse(text.contains("|---") || Pattern.compile("(?m)^\\s*\\|").matcher(text).find(),
                        "markdown table left in " + lang + "/" + name);
                var refs = mdRef.matcher(text);
                while (refs.find()) {
                    assertTrue(KEPT.contains(refs.group(1)),
                            "dangling guide reference " + refs.group(1) + " in " + lang + "/" + name);
                }
            }
            String index = Files.readString(GUIDE.resolve(lang).resolve("index.md"));
            for (String name : KEPT) {
                if (!name.equals("index.md")) {
                    assertTrue(index.contains("](" + name + ")"),
                            "index.md does not link child page " + name + " in " + lang);
                }
            }
            String channel = Files.readString(GUIDE.resolve(lang).resolve("subsystem_channel_module.md"));
            assertTrue(Pattern.compile("(?m)^\\s*position:\\s*100\\s*$").matcher(channel).find(),
                    "subsystem_channel_module.md must keep position 100");
            String chest = Files.readString(GUIDE.resolve(lang).resolve("storage_system.md"));
            assertTrue(chest.contains("neoecoprototype:energized_me_chest")
                    && chest.contains("parent: neoecoprototype_intro/index.md"));
        }
    }

    @Test
    void matrixIntroIsCompactAndCardContentLivesInHostPagesWithoutOptionalModTags() throws IOException {
        for (String lang : new String[]{"neoecoprototype_intro", "_zh_cn/neoecoprototype_intro"}) {
            String storage = Files.readString(GUIDE.resolve(lang).resolve("storage_system.md"));
            String fm = storage.split("---", 3)[1];
            for (String id : List.of(
                    "neoecoprototype:simplify_item_storage_cell_1k",
                    "neoecoprototype:simplify_small_bulk_storage_cell",
                    "neoecoprototype:simplify_fe_storage_cell_1k",
                    "neoecoprototype:simplify_singularity_cell",
                    "neoecoprototype:simplify_sky_stone_dust_cell",
                    "neoecoprototype:energized_energy_cell_16g",
                    "neoecoprototype:energized_energy_cell_512g")) {
                assertTrue(fm.contains("- " + id), lang + " storage item_ids missing " + id);
            }
            assertFalse(storage.contains("### "), "matrix family sub-headings were cut in " + lang);
            int mStart = storage.indexOf("## \u88c5\u5165\u5b58\u50a8\u77e9\u9635");
            if (mStart < 0) {
                mStart = storage.indexOf("## Loading storage matrices");
            }
            assertTrue(mStart >= 0, "storage page must keep the matrix section in " + lang);
            int mEnd = storage.indexOf("\n## ", mStart + 4);
            String matrixSection = mEnd > mStart ? storage.substring(mStart, mEnd) : storage.substring(mStart);
            assertFalse(matrixSection.contains("<RecipeFor "),
                    "matrix intro section keeps no <RecipeFor> in " + lang);
            assertTrue(fm.contains("- neoecoprototype:l1_energy_cell"),
                    lang + " storage item_ids missing upstream l1_energy_cell");
            int upstreamIdx = storage.indexOf("<RecipeFor id=\"neoecoprototype:l1_energy_cell\"");
            int downstreamIdx = storage.indexOf("<RecipeFor id=\"neoecoprototype:simplify_energy_cell\"");
            assertTrue(upstreamIdx >= 0 && downstreamIdx > upstreamIdx,
                    "energy cell recipes must run upstream l1_energy_cell before downstream simplify_energy_cell in " + lang);
            for (String optionalTag : List.of(
                    "<ItemIcon id=\"neoecoprototype:simplify_fe_",
                    "<ItemLink id=\"neoecoprototype:simplify_fe_",
                    "<ItemIcon id=\"neoecoprototype:simplify_small_bulk_")) {
                assertFalse(storage.contains(optionalTag),
                        "optional-mod item tag renders red error text when mod is absent: " + optionalTag);
            }

            String assembler = Files.readString(GUIDE.resolve(lang).resolve("processor_assembler.md"));
            assertTrue(assembler.contains("<RecipeFor id=\"neoecoprototype:processor_assembly_workstation_card\" />"));
            assertTrue(assembler.split("---", 3)[1]
                    .contains("- neoecoprototype:processor_assembly_workstation_card"));
            String normAssembler = assembler.replace("\r\n", "\n");
            assertFalse(normAssembler.contains("l1_workstation_card.nbt"), "workstation card scene must not use ImportStructure");
            int sceneStart = normAssembler.indexOf("<GameScene interactive={true} zoom=\"3\">\n");
            assertTrue(sceneStart >= 0, "workstation preview must keep zoom=3 GameScene in " + lang);
            int sceneEnd = normAssembler.indexOf("</GameScene>", sceneStart) + "</GameScene>".length();
            String scene = normAssembler.substring(sceneStart, sceneEnd);
            assertTrue(scene.contains("  <Block id=\"neoecoprototype:workstation_preview\" p:body=\"true\" x=\"1\" y=\"1\" z=\"0\" />\n")
                    && scene.contains("  <IsometricCamera yaw=\"225\" pitch=\"30\" />\n"), "controller must sit at [1,1,0] facing camera yaw=225");
            long casingCount = scene.lines().filter(l -> l.startsWith("  <Block id=\"neoecoprototype:workstation_preview\" p:body=\"false\" ")).count();
            long blockCount = scene.lines().filter(l -> l.startsWith("  <Block ")).count();
            assertEquals(11, casingCount, "11 invisible workstation_preview body=false cells pad scene bounds");
            assertFalse(scene.contains("large_integrated_working_station_casing"), "solid casing blocks must not bury the preview body");
            assertEquals(12, blockCount, "3x2x2 scene needs exactly 12 filled cells");
            assertFalse(scene.contains("<BoxAnnotation"), "yellow BoxAnnotation must not be on the workstation preview");

            String computation = Files.readString(GUIDE.resolve(lang).resolve("computation_system.md")).replace("\r\n", "\n");
            String coreLabel = lang.startsWith("_zh_cn") ? "盈能强化计算机核心" : "Energized computation core";
            String threadLabel = lang.startsWith("_zh_cn") ? "盈能强化线程核心" : "Energized threading core";
            assertTrue(computation.contains("<BoxAnnotation min=\"1 1 4\" max=\"2 2 5\" color=\"#FFD700\" thickness=\"0.04\">\n"
                    + "    " + coreLabel + "\n  </BoxAnnotation>"), "energized computation core box missing in " + lang);
            assertTrue(computation.contains("<BoxAnnotation min=\"1 1 2\" max=\"2 2 3\" color=\"#FFD700\" thickness=\"0.04\">\n"
                    + "    " + threadLabel + "\n  </BoxAnnotation>"), "energized threading core box missing in " + lang);
        }
    }

    @Test
    void sourceRockPagePointsToEndCometsAndTheInfiniteCryotheumMatrix() throws IOException {
        for (String lang : new String[]{"neoecoprototype_intro", "_zh_cn/neoecoprototype_intro"}) {
            String page = Files.readString(GUIDE.resolve(lang).resolve("source_rock_resources.md"));
            String fm = page.split("---", 3)[1];
            assertTrue(fm.contains("icon: neoecoprototype:meteorite_core")
                    && fm.contains("position: 80")
                    && fm.contains("parent: neoecoprototype_intro/index.md"),
                    lang + " source rock page has the wrong navigation entry");
            assertTrue(page.contains("small_end_islands")
                    && page.contains("neoecoprototype:meteorite_core")
                    && page.contains("neoecoprototype:eco_infinite_cryotheum_solution_cell"),
                    lang + " source rock page must send players to the End comets for the cryotheum matrix");
            String harvestHeading = lang.startsWith("_zh_cn") ? "# \u6536\u83b7\u6bcd\u5ca9" : "# Harvesting the Source Rock";
            String row = page.substring(page.indexOf("<Row>"), page.indexOf("</Row>") + "</Row>".length());
            assertEquals(List.of("neoecoprototype:flawless_budding_grette",
                    "neoecoprototype:flawed_budding_grette",
                    "neoecoprototype:chipped_budding_grette",
                    "neoecoprototype:damaged_budding_grette"),
                    java.util.regex.Pattern.compile("<BlockImage id=\"([^\"]+)\"")
                            .matcher(row).results().map(m -> m.group(1)).toList(),
                    lang + " harvesting row must show the four budding-grette conditions in order");
            assertTrue(page.contains(harvestHeading)
                    && page.contains("neoecoprototype:grette_cluster")
                    && page.contains("neoecoprototype:grette_crystal"),
                    lang + " source rock page must include the harvesting section and crystal growth");
            assertFalse(page.contains("neoecoprototype:grette_crystal_block")
                    || page.contains("256 \u5929\u5916\u5BD2\u51B0")
                    || page.contains("256 Cryotheum Crystals"),
                    lang + " harvesting section must not repeat the matrix crafting recipe");
            for (String id : List.of("neoecoprototype:flawless_budding_grette",
                    "neoecoprototype:flawed_budding_grette", "neoecoprototype:chipped_budding_grette",
                    "neoecoprototype:damaged_budding_grette", "neoecoprototype:grette_cluster",
                    "neoecoprototype:grette_crystal", "neoecoprototype:meteorite_core",
                    "neoecoprototype:eco_infinite_cryotheum_solution_cell")) {
                assertTrue(fm.contains("- " + id), lang + " item_ids missing " + id);
            }
        }
    }

    @Test
    void everyItemLinkResolvesToAClaimedPageAndDrivesUseItemLinks() throws Exception {
        Set<String> externalClaimed = new java.util.HashSet<>();
        for (String jar : List.of("libs/ae2-19.2.17.jar", "neoecobeta/neoecoae-21.3.2.jar")) {
            try (var zip = new java.util.zip.ZipFile(jar)) {
                var entries = zip.entries();
                while (entries.hasMoreElements()) {
                    var entry = entries.nextElement();
                    if (!entry.getName().contains("/ae2guide/") || !entry.getName().endsWith(".md")) {
                        continue;
                    }
                    String text = new String(zip.getInputStream(entry).readAllBytes(), StandardCharsets.UTF_8);
                    if (!text.startsWith("---")) {
                        continue;
                    }
                    String fm = text.split("---", 3)[1];
                    boolean inIds = false;
                    for (String line : fm.split("\\R")) {
                        if (line.matches("^\\s*item_ids:\\s*$")) {
                            inIds = true;
                        } else if (inIds && line.matches("^\\s*-\\s+\\S+.*")) {
                            externalClaimed.add(line.trim().substring(2).trim());
                        } else if (inIds && !line.isBlank()) {
                            inIds = false;
                        }
                    }
                }
            }
        }
        Pattern linkTag = Pattern.compile("<ItemLink\\s+id=\"([^\"]+)\"");
        for (String lang : new String[]{"neoecoprototype_intro", "_zh_cn/neoecoprototype_intro"}) {
            Path dir = GUIDE.resolve(lang);
            Set<String> ownClaimed = new java.util.HashSet<>();
            for (String name : KEPT) {
                String md = Files.readString(dir.resolve(name));
                String fm = md.split("---", 3)[1];
                var m = Pattern.compile("(?m)^\\s+-\\s+([a-z0-9_:]+)\\s*$").matcher(fm);
                while (m.find()) {
                    ownClaimed.add(m.group(1));
                }
            }
            for (String name : KEPT) {
                String md = Files.readString(dir.resolve(name));
                var m = linkTag.matcher(md);
                while (m.find()) {
                    String id = m.group(1);
                    if (id.startsWith("neoecoprototype:")) {
                        assertTrue(ownClaimed.contains(id),
                                "No page found for item " + id + " (referenced in " + lang + "/" + name + ")");
                    } else {
                        assertTrue(externalClaimed.contains(id),
                                "external ItemLink target not claimed by its own guide: " + id);
                    }
                }
            }
            String flash = Files.readString(dir.resolve("flash_ascension_drives.md"));
            assertFalse(flash.contains("<ItemImage"), "drive list must use ItemLink chips, not scaled bare images");
            for (String drive : List.of("migration_drive_1_4", "migration_drive_4_6", "migration_drive_6_9", "migration_drive_creative")) {
                assertTrue(flash.contains("<ItemLink id=\"neoecoprototype:" + drive + "\" />"),
                        lang + " flash page missing ItemLink for " + drive);
            }
        }
    }
}
