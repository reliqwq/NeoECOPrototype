package cn.dancingsnow.neoecoprototype.event;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A refused wireless bind has to reach the player, not just the log, and only in one short line.
 *
 * <p>{@code cedddbd05} dropped {@code player.sendSystemMessage(report.asComponent())} from the link card
 * while keeping the comment that says the key "goes out unrendered". Every refusal from then on went to the
 * server log only, and the auto-connect path discarded {@code bindReply}'s return entirely. A player wiring
 * a row of devices through a marked card got no line when the fifth one was refused, so the only way to
 * notice a limit was to count how many devices had joined - the report this guard is written for.
 *
 * <p>The split introduced later: {@link WirelessLinks.Reply#diagnostic} keeps the exact gate for tests and
 * debugging, while {@link WirelessLinks.Reply#linkFailed} is the only text a player or the server log sees
 * on a failed link. A diagnostic must never be rendered to a client, and both bind paths must send the one
 * short line. The sending half is read off the source because neither path is reachable without a live AE2
 * grid and a server player, and reverting either one must turn this red.
 */
final class WirelessRefusalFeedbackTest {

    private static final Path CARD = Path.of(
            "src/main/java/cn/dancingsnow/neoecoprototype/items/WirelessLinkCardItem.java");
    private static final Path LINKS = Path.of(
            "src/main/java/cn/dancingsnow/neoecoprototype/event/WirelessLinks.java");

    @Test
    void refusalsAreSeparatedFromTheQuietOutcomesAndDiagnosticsNeverRender() {
        assertTrue(WirelessLinks.Reply.diagnostic("at its link limit", true).isRefusal(),
                "a gate that refused the link must be marked as a refusal");
        assertFalse(WirelessLinks.Reply.diagnostic("linked", false).isRefusal(),
                "a successful link must not be treated as a refusal");
        assertTrue(WirelessLinks.Reply.linkFailed().isRefusal(),
                "the one player-facing failure line must count as a refusal");
        assertThrows(IllegalStateException.class,
                () -> WirelessLinks.Reply.diagnostic("at its link limit", true).asComponent(),
                "an internal diagnostic leaked to a client as a raw English line");
        assertTrue(WirelessLinks.Reply.linkFailed().asComponent() != null);
    }

    @Test
    void theCardSendsEveryReplyToThePlayer() throws Exception {
        String source = Files.readString(CARD);
        int log = source.indexOf("LOGGER.info(\"wireless link card: link failed\")");
        assertTrue(log >= 0, "the card no longer logs a failed link");
        String afterLog = source.substring(log, Math.min(source.length(), log + 300));
        assertTrue(afterLog.contains("player.sendSystemMessage(WirelessLinks.Reply.linkFailed().asComponent())"),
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
        assertTrue(after.contains("player.sendSystemMessage(Reply.linkFailed().asComponent())"),
                "auto-connect computes the refusal but never sends it to the player");
    }
}
