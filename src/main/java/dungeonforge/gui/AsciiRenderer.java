package dungeonforge.gui;

import javafx.geometry.VPos;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;

/** WEEK 15 (US-12.6) -- the roguelike look: one glyph per room and nothing else. */
public class AsciiRenderer implements TileRenderer {

    @Override public String name() { return "ascii"; }

    @Override
    public void drawTile(GraphicsContext g, MapSnapshot.Tile t, double x, double y, double size) {
        String glyph = t.here() ? "@" : switch (t.kind()) {
            case MONSTER -> "!";
            case STAIRS  -> ">";
            case LOOT    -> "$";
            case EMPTY   -> t.seen() ? "." : "?";
        };
        g.setFill(t.door() != null ? Palette.DOOR : Palette.GLYPH);
        g.setFont(Font.font("Monospaced", size * 0.6));
        g.setTextAlign(TextAlignment.CENTER);
        g.setTextBaseline(VPos.CENTER);
        g.fillText(glyph, x + size / 2, y + size / 2);
    }
}
