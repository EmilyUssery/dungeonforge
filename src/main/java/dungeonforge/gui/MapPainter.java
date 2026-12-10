package dungeonforge.gui;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;

/**
 * WEEK 15 (US-12.5) -- draws a MapSnapshot onto a Canvas, and turns a click back into a square.
 *
 * The painter decides WHERE: how big a square is at this window size, where the grid sits, and
 * the corridors between rooms. HOW a square looks is the TileRenderer's job (US-12.6), so the
 * painter calls renderer.drawTile once per square and draws no glyphs itself.
 *
 * frameFor() and tileAt() are plain arithmetic, so the tests can check clicks without a window.
 */
public class MapPainter {

    /** Empty margin round the map, in pixels, so the corner of the canvas is always rock. */
    private static final double MARGIN = 12;

    /** Where the grid sits in a canvas of a given size: its top-left corner and the square size. */
    public record Frame(double left, double top, double size) { }

    private final Canvas canvas;
    private TileRenderer renderer = new TilesRenderer();

    public MapPainter(Canvas canvas) { this.canvas = canvas; }

    /** Swaps the look (US-12.6). The painter's own code does not change. */
    public void setRenderer(TileRenderer renderer) { this.renderer = renderer; }

    /** The largest square size that fits the whole level, centred in the canvas. */
    public static Frame frameFor(MapSnapshot map, double width, double height) {
        double size = Math.max(1, Math.min((width - 2 * MARGIN) / map.width(), (height - 2 * MARGIN) / map.height()));
        double left = (width - size * map.width()) / 2;
        double top = (height - size * map.height()) / 2;
        return new Frame(left, top, size);
    }

    /** The tile under the point (px, py), or null for solid rock. */
    public static MapSnapshot.Tile tileAt(MapSnapshot map, double width, double height, double px, double py) {
        if (map == null) return null;
        Frame f = frameFor(map, width, height);
        int col = (int) Math.floor((px - f.left()) / f.size());
        int row = (int) Math.floor((py - f.top()) / f.size());
        return map.at(col, row);
    }

    /** Clears the canvas and draws the whole level. */
    public void paint(MapSnapshot map) {
        GraphicsContext g = canvas.getGraphicsContext2D();
        double w = canvas.getWidth(), h = canvas.getHeight();
        g.setFill(Palette.ROCK);
        g.fillRect(0, 0, w, h);
        if (map == null || w < 1 || h < 1) return;
        Frame f = frameFor(map, w, h);

        // Corridors first, so the rooms sit on top of them. Only between squares the look reveals.
        g.setStroke(Palette.CORRIDOR);
        g.setLineWidth(Math.max(2, f.size() * 0.12));
        for (MapSnapshot.Link c : map.links()) {
            MapSnapshot.Tile a = map.at(c.x1(), c.y1()), b = map.at(c.x2(), c.y2());
            if (a == null || b == null || !renderer.reveals(a) || !renderer.reveals(b)) continue;
            g.strokeLine(f.left() + (c.x1() + 0.5) * f.size(), f.top() + (c.y1() + 0.5) * f.size(),
                         f.left() + (c.x2() + 0.5) * f.size(), f.top() + (c.y2() + 0.5) * f.size());
        }
        for (MapSnapshot.Tile t : map.tiles()) {
            if (!renderer.reveals(t)) continue;
            double x = f.left() + t.x() * f.size(), y = f.top() + t.y() * f.size();
            renderer.drawTile(g, t, x, y, f.size());
        }
    }

}
