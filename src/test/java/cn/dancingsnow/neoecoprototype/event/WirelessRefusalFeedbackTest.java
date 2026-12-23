package cn.dancingsnow.neoecoprototype.event;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A refused wireless bind has to reach the player, not just the log.
 *
 * <p>{@code cedddbd05} dropped {@code player.sendSystemMessage(report.asComponent())} from the link card
 * while keeping the comment that says the key "goes out unrendered". Every refusal from then on went to the
 * server log only, and the auto-connect path discarded {@code bindReply}'s return entirely. A player wiring
 * a row of devices through a marked card got no line when the fifth one was refused, so the only way to
 * notice a limit was to count how many devices had joined - the report this guard is written for.
 *
 * <p>Two halves: {@link #isRefusal} has to separate the quiet outcomes from the refusals (so auto-connect
 * can stay silent on success and speak on failure), and both bind paths have to actually send the line.
 * The sending half is read off the source because neither path is reachable without a live AE2 grid and a
 * server player, and reverting either one must turn this red.
 */
final class WirelessRefusalFeedbackTest {

    private static final Path CARD = Path.of(
            "src/main/java/cn/dancingsnow/neoecoprototype/items/WirelessLinkCardItem.java");
    private static final Path LINKS = Path.of(
            "src/main/java/cn/dancingsnow/neoecoprototype/event/WirelessLinks.java");

    @Test
    void refusalsAreSeparatedFromTheQuietOutcomes() {
        for (String refusal : new String[]{"at_limit", "endpoint_full", "no_free_port", "starvation",
                "not_a_device", "module_to_module", "out_of_range", "same_block", "wired_already",
                "tower_not_formed", "cross_dim_off"}) {
            assertTrue(WirelessLinks.Reply.of(refusal, "x").isRefusal(),
                    refusal + " is a reason a link was not made; auto-connect must tell the player");
        }
        for (String quiet : new String[]{"linked", "recorded_no_edge", "recorded_no_node", "no_node_yet",
                "already_linked", "one_network"}) {
            assertFalse(WirelessLinks.Reply.of(quiet, "x").isRefusal(),
                    quiet + " is a success or an already-there state; placing a row of devices must not spam it");
        }
    }

    @Test
    void theCardSendsEveryReplyToThePlayer() throws Exception {
        String source = Files.readString(CARD);
        int log = source.lastIndexOf("LOGGER.info(\"wireless link card: {}");
        assertTrue(log >= 0, "the card no longer logs the outcome at all");
        String afterLog = source.substring(log);
        assertTrue(afterLog.contains("player.sendSystemMessage(report.asComponent())"),
                "the card logs the refusal but never sends it to the player - the exact regression cedddbd05"
                        + " introduced, where a refused fifth link produced no message at all");
    }

    @Test
    void autoConnectSendsRefusalsToThePlayer() throws Exception {
        String source = Files.readString(LINKS);
        int auto = source.indexOf("public static void processAutoConnect");
        assertTrue(auto >= 0, "the auto-connect path is gone");
        String after = source.substring(auto, Math.min(source.length(), auto + 4000));
        assertTrue(after.contains("bindReply(acting, type, pending.marked(), placed, pending.group())"),
                "auto-connect no longer binds through bindReply");
        assertTrue(after.contains("reply.isRefusal()"),
                "auto-connect discards bindReply's answer again - a refused link stays silent");
        assertTrue(after.contains("player.sendSystemMessage(reply.asComponent())"),
                "auto-connect computes the refusal but never sends it to the player");
    }
}
