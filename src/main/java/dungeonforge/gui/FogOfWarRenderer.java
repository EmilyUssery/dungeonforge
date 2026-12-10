package dungeonforge.gui;

import javafx.scene.canvas.GraphicsContext;

/**
 * WEEK 15 (US-12.6) -- a look that wraps another look (Decorator, Week 9, on a Strategy).
 *
 * It shows only where you are, where you have been, and the doors out of this room. Everything
 * else stays dark. It draws nothing itself: a revealed square is drawn by the look it wraps.
 */
public class FogOfWarRenderer implements TileRenderer {

    private final TileRenderer inner;

    public FogOfWarRenderer(TileRenderer inner) { this.inner = inner; }

    @Override public String name() { return "fog(" + inner.name() + ")"; }

    @Override
    public boolean reveals(MapSnapshot.Tile t) {
        return (t.here() || t.seen() || t.door() != null) && inner.reveals(t);
    }

    @Override
    public void drawTile(GraphicsContext g, MapSnapshot.Tile t, double x, double y, double size) {
        if (reveals(t)) inner.drawTile(g, t, x, y, size);
    }
}
