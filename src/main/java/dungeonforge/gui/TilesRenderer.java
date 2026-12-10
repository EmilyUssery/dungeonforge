package dungeonforge.gui;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

/**
 * WEEK 15 (US-12.6) -- the default look: coloured squares, the clickable door outlined, a dot
 * for you, and a health bar over a fight. (This is the square drawing that used to live in
 * MapPainter, moved here unchanged.)
 */
public class TilesRenderer implements TileRenderer {

    @Override public String name() { return "tiles"; }

    @Override
    public void drawTile(GraphicsContext g, MapSnapshot.Tile t, double x, double y, double size) {
        double pad = size * 0.12, box = size - 2 * pad, arc = size * 0.15;
        Color fill = switch (t.kind()) {
            case MONSTER -> Palette.MONSTER;
            case STAIRS  -> Palette.STAIRS;
            case LOOT    -> Palette.LOOT;
            case EMPTY   -> t.seen() ? Palette.SEEN : Palette.UNSEEN;
        };
        g.setFill(fill);
        g.fillRoundRect(x + pad, y + pad, box, box, arc, arc);

        if (t.door() != null) {                       // a square you can click to walk into
            g.setStroke(Palette.DOOR);
            g.setLineWidth(Math.max(1, size * 0.04));
            g.strokeRoundRect(x + pad, y + pad, box, box, arc, arc);
        }
        if (t.here()) {                               // you
            g.setFill(Palette.PLAYER);
            double r = box * 0.35;
            g.fillOval(x + size / 2 - r / 2, y + size / 2 - r / 2, r, r);
        }
        if (t.kind() == MapSnapshot.Kind.MONSTER) {   // the monster's health, under the square
            double barH = Math.max(3, size * 0.08);
            g.setFill(Palette.BAR_BACK);
            g.fillRect(x + pad, y + size - pad - barH, box, barH);
            g.setFill(Palette.BAR);
            g.fillRect(x + pad, y + size - pad - barH, box * t.monsterHealth(), barH);
        }
    }
}
