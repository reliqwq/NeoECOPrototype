package cn.dancingsnow.neoecoprototype.items;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

final class ChargedNaturalOverloadDustTest {

    private static final Path ITEM = Path.of(
            "src/main/java/cn/dancingsnow/neoecoprototype/items/ChargedGreenCrystalMatrixItem.java");

    @Test
    void dustIsGrantedOnlyInTheNaturalBranch() throws IOException {
        String source = Files.readString(ITEM);
        int boltCall = source.indexOf("summonBolt(serverLevel, player, natural);");
        int naturalGuard = source.indexOf("if (natural) {", boltCall);
        int grant = source.indexOf("grantNaturalOverloadDust(player);", naturalGuard);
        assertTrue(boltCall >= 0, "bolt branch must pass the natural flag to summonBolt");
        assertTrue(naturalGuard > boltCall, "natural check must follow the natural bolt summon");
        assertTrue(grant > naturalGuard, "overload dust grant must sit inside the natural branch");
    }

    @Test
    void dustGrantIsGatedByModListAndUsesRegistryLookup() throws IOException {
        String source = Files.readString(ITEM);
        int method = source.indexOf("boolean grantNaturalOverloadDust(");
        int modGate = source.indexOf("isLoaded(\"ae2lt\")", method);
        int lookup = source.indexOf("\"overload_crystal_dust\"", method);
        int addItem = source.indexOf("player.addItem(", method);
        assertTrue(method >= 0 && modGate > method && lookup > modGate && addItem > lookup,
                "overload dust must be gated by ModList ae2lt before registry lookup and inventory grant");
        assertTrue(!source.contains("com.moakiee"),
                "charged lattice item must not hard-link ae2lt classes");
    }
}
