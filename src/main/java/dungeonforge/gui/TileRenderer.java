package dungeonforge.gui;

import javafx.scene.canvas.GraphicsContext;

/**
 * WEEK 15 (US-12.6) -- how one square looks, as a Strategy.
 *
 * MapPainter decides WHERE each square goes (the grid, the corridors, the window size); a
 * TileRenderer decides HOW the square is drawn. Swapping the look is swapping this object.
 */
public interface TileRenderer {

    String name();

    /** Draws one room in the box whose top-left corner is (x, y), size pixels on a side. */
    void drawTile(GraphicsContext g, MapSnapshot.Tile tile, double x, double y, double size);

    /** Whether this look shows the tile at all. Every plain look shows everything. */
    default boolean reveals(MapSnapshot.Tile tile) { return true; }
}
