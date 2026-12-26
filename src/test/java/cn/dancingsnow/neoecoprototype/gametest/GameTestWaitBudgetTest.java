package cn.dancingsnow.neoecoprototype.gametest;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * A game test whose waits can outlive its own {@code timeoutTicks} cannot say why it failed: the framework
 * kills it with "Didn't succeed or fail within N ticks" and the sentence the author wrote is never printed.
 * Three wireless guards lived like that for weeks - each needed more ticks than it was allowed, so a slow
 * run reported a timeout instead of a diagnosis.
 *
 * <p>The check is a source scan because the budgets are literals: {@code waitUntil} spends ten ticks per
 * poll, {@code waitUpTo} and {@code waitWireless} are handed their ticks directly, and one method may chain
 * several waits. Chained waits are summed, which is what the worst case actually is.
 */
class GameTestWaitBudgetTest {
    private static final Path SOURCE =
            Path.of("src/main/java/cn/dancingsnow/neoecoprototype/gametest/NeoECOPrototypeGameTests.java");
    private static final Pattern WAIT_UNTIL = Pattern.compile("waitUntil\\(helper, (\\d+)");
    private static final Pattern WAIT_TICKS = Pattern.compile("wait(?:UpTo|Wireless)\\(helper, (?:level, )?(\\d+)");
    private static final Pattern TIMEOUT = Pattern.compile("timeoutTicks = (\\d+)");

    @Test
    void everyGameTestCanOutliveItsOwnWaits() throws IOException {
        List<String> lines = Files.readAllLines(SOURCE);
        List<String> complaints = new ArrayList<>();
        int checked = 0;

        for (int n = 0; n < lines.size(); n++) {
            if (!lines.get(n).contains("@GameTest(")) {
                continue;
            }
            int annotationEnd = n;
            while (annotationEnd < lines.size() && !lines.get(annotationEnd).contains(")")) {
                annotationEnd++;
            }
            StringBuilder header = new StringBuilder();
            for (int k = n; k <= annotationEnd && k < lines.size(); k++) {
                header.append(lines.get(k));
            }
            Matcher timeout = TIMEOUT.matcher(header);
            if (!timeout.find()) {
                continue;
            }
            int allowed = Integer.parseInt(timeout.group(1));

            int declaration = annotationEnd + 1;
            while (declaration < lines.size() && !lines.get(declaration).contains("public static void")) {
                declaration++;
            }
            if (declaration >= lines.size()) {
                continue;
            }
            int bodyEnd = declaration;
            while (bodyEnd < lines.size() && !lines.get(bodyEnd).equals("    }")) {
                bodyEnd++;
            }
            String body = String.join("\n", lines.subList(declaration, Math.min(bodyEnd, lines.size())));

            checked++;
            int spent = sumTicks(body);
            if (spent > allowed) {
                String name = lines.get(declaration).split("public static void")[1].split("\\(")[0].trim();
                complaints.add(name + " waits up to " + spent + " ticks but timeoutTicks = " + allowed);
            }
            n = bodyEnd;
        }

        assertTrue(checked > 100,
                "the scan matched only " + checked + " guards, so it is reading the file wrong rather than"
                        + " proving the budgets fit");
        assertTrue(complaints.isEmpty(),
                "these guards can be killed by the framework before they can state their own reason: "
                        + complaints);
    }

    private static int sumTicks(String body) {
        int spent = 0;
        Matcher until = WAIT_UNTIL.matcher(body);
        while (until.find()) {
            spent += Integer.parseInt(until.group(1)) * 10;
        }
        Matcher ticks = WAIT_TICKS.matcher(body);
        while (ticks.find()) {
            spent += Integer.parseInt(ticks.group(1));
        }
        return spent;
    }
}
