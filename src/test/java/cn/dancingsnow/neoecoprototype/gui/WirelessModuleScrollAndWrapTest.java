package cn.dancingsnow.neoecoprototype.gui;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The communication core's tree behaves like a web page: the wheel scrolls a row at a time over the display
 * box, the framed thumb's height tracks the visible share of the tree, and dragging it sends continuous C2S
 * row requests. Long device names wrap onto a second line instead of running over the xN count.
 */
class WirelessModuleScrollAndWrapTest {
    private static final Path UI = Path.of(
            "src/main/java/cn/dancingsnow/neoecoprototype/items/WirelessChannelModuleUI.java");

    @Test
    void theWheelAndTheFramedThumbDriveOneClampedRowOffsetOnTheServer() throws Exception {
        String source = Files.readString(UI);
        assertTrue(source.contains("DataBindingBuilder.intValC2S(this::scrollTo).build()"),
                "wheel and drag gestures must reach the server through a C2S binding");
        assertTrue(source.contains("treeScroll = Math.min(treeScroll, Math.max(0, tree.size() - TREE_ROWS))"),
                "the tree must scroll one row at a time, not snap to whole pages");
        assertTrue(source.contains("int next = Math.max(0, Math.min(maxScroll, requested))"),
                "a client request must be clamped to the current tree range");
        assertTrue(source.contains("addEventListener(UIEvents.MOUSE_WHEEL, event -> wheel(event.deltaY))"),
                "the scrollbar must answer mouse wheel events");
        assertTrue(source.contains("row.addEventListener(UIEvents.MOUSE_WHEEL,"),
                "the wheel must also work over the display box's rows");
        assertTrue(source.contains("addEventListener(UIEvents.MOUSE_DOWN, this::onMouseDown)"),
                "pressing the thumb or groove must start a drag or a jump");
        assertTrue(source.contains("root.addEventListener(UIEvents.MOUSE_MOVE, scrollBar::onMouseMove)"),
                "dragging must keep tracking after the pointer leaves the narrow groove");
        assertTrue(source.contains("root.addEventListener(UIEvents.MOUSE_UP, scrollBar::onMouseUp)"),
                "releasing the pointer must end the drag");
        assertTrue(source.contains("Math.min(THUMB_MAX_H, Math.max(THUMB_H, share))"),
                "the thumb must follow the tree's visible share but stop at half the track");
        assertTrue(source.contains("THUMB_MAX_H = SCROLL_TRACK_HEIGHT / 2"),
                "the thumb caps at half the track, so a tree that fits still leaves a groove to see");
        assertTrue(source.contains(".setSprite(SCROLL_THUMB_X, SCROLL_Y, THUMB_W, THUMB_TOP_H)"),
                "the groove must be stretched from the plate's cap row, not its own track colour");
        assertTrue(source.contains("context.drawTexture(TRACK_BODY_TEXTURE,")
                        && source.contains("context.drawTexture(THUMB_TOP_TEXTURE,")
                        && source.contains("context.drawTexture(THUMB_MIDDLE_TEXTURE,")
                        && source.contains("context.drawTexture(THUMB_FOOT_TEXTURE,"),
                "the scrollbar must flatten the baked cap and draw the framed 5x15 thumb in three slices");
        assertTrue(source.contains("preview = row;") && source.contains("request.request(row);"),
                "a gesture must preview locally and send the same row offset to the server");
        assertTrue(source.contains("if (preview > maxScroll)") && source.contains("Math.min(maxScroll, row)"),
                "a preview or drag must stay inside the track when the tree shrinks");
    }

    @Test
    void longTreeNamesWrapInsideTheRow() throws Exception {
        String source = Files.readString(UI);
        int start = source.indexOf("private UIElement treeRow(int slot)");
        int end = source.indexOf("private ScrollBar scrollBar()", start);
        assertTrue(start > 0 && end > start, "the panel no longer builds tree rows");
        String body = source.substring(start, end);
        assertTrue(body.contains("TREE_NAME_X, 2, TREE_NAME_WIDTH, TREE_ROW_HEIGHT - 4"),
                "the name box must span two lines inside the row");
        assertTrue(body.contains("COLOR, TREE_FONT, TextWrap.WRAP)"),
                "a long device name must wrap onto a second line");
        assertTrue(body.contains("name.textStyle(style -> style.lineSpacing(0))"),
                "two wrapped lines must stay inside the 20-pixel row");
        assertEquals(7, Integer.parseInt(group(source, "TITLE_FONT\\s*=\\s*(\\d+)")),
                "the title must fit inside the plate's top band on one line");
    }

    private static String group(String source, String regex) {
        var matcher = java.util.regex.Pattern.compile(regex, java.util.regex.Pattern.DOTALL).matcher(source);
        assertTrue(matcher.find(), "the UI source no longer contains " + regex);
        return matcher.group(1);
    }
}
