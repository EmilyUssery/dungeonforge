package dungeonforge.gui;

import dungeonforge.commands.GameContext;
import dungeonforge.core.DungeonLevel;
import dungeonforge.core.Monster;
import dungeonforge.core.Room;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * WEEK 15 (US-12.4) -- what the map shows, as plain values.
 *
 * A snapshot, not a live view: the painter never touches a Room, so it cannot change one. Two
 * snapshots of the same picture are equal (records compare their parts), which is how the view
 * model knows when the map really changed and when it can skip the redraw.
 *
 * Squares are numbered from (0,0) at the top left. The grid from US-12.1 can go negative, so
 * every room is shifted by the smallest x and y on the level.
 */
public record MapSnapshot(List<Tile> tiles, int width, int height, Tile here, List<Link> links) {

    /** What is in a square, in the order a player cares: a fight first, then the way down, then loot. */
    public enum Kind { EMPTY, MONSTER, STAIRS, LOOT }

    /**
     * One room on the map. {@code door} is the direction word that walks there from here, or null
     * when it is not a neighbour or the current State does not allow that direction.
     */
    public record Tile(int x, int y, String roomId, String door, boolean seen, boolean here,
                       Kind kind, double monsterHealth) { }

    /** One corridor between two squares, counted once. */
    public record Link(int x1, int y1, int x2, int y2) { }

    private static final List<String> COMPASS = List.of("north", "south", "east", "west");

    public MapSnapshot {
        tiles = List.copyOf(tiles);          // read-only: the view cannot rearrange the dungeon
        links = List.copyOf(links);
    }

    /** The tile on square (x, y), or null for solid rock. */
    public Tile at(int x, int y) {
        for (Tile t : tiles) if (t.x() == x && t.y() == y) return t;
        return null;
    }

    /** Reads the current level of the game into a snapshot. Reads only; changes nothing. */
    public static MapSnapshot of(GameContext ctx, Set<String> seenRooms) {
        Room current = ctx.getCurrentRoom();
        DungeonLevel level = ctx.getWorld().levelContaining(current);
        List<Room> rooms = level.getRooms();

        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE;
        for (Room r : rooms) {
            minX = Math.min(minX, r.getX()); maxX = Math.max(maxX, r.getX());
            minY = Math.min(minY, r.getY()); maxY = Math.max(maxY, r.getY());
        }

        List<String> allowed = ctx.allowedVerbs();
        List<Tile> tiles = new ArrayList<>();
        List<Link> links = new ArrayList<>();
        Tile here = null;
        for (Room r : rooms) {
            String door = null;
            for (String dir : COMPASS) {
                if (current.getExit(dir) == r && allowed.contains(dir)) door = dir;
            }
            boolean isHere = r == current;
            Monster m = r.firstLivingIn();
            Kind kind = m != null ? Kind.MONSTER
                      : r.getExit("down") != null ? Kind.STAIRS
                      : !r.getFloorItems().isEmpty() ? Kind.LOOT
                      : Kind.EMPTY;
            Tile t = new Tile(r.getX() - minX, r.getY() - minY, r.getId(), door,
                    seenRooms.contains(r.getId()), isHere, kind, m == null ? 0.0 : m.hpFraction());
            tiles.add(t);
            if (isHere) here = t;

            // Each passage once: only from a room to its east and south neighbours.
            for (String dir : List.of("east", "south")) {
                Room to = r.getExit(dir);
                if (to != null && rooms.contains(to)) {
                    links.add(new Link(r.getX() - minX, r.getY() - minY, to.getX() - minX, to.getY() - minY));
                }
            }
        }
        return new MapSnapshot(tiles, maxX - minX + 1, maxY - minY + 1, here, links);
    }
}
