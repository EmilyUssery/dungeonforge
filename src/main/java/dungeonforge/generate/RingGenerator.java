package dungeonforge.generate;

import dungeonforge.core.DungeonLevel;
import dungeonforge.core.Room;

import java.util.ArrayList;
import java.util.List;

/**
 * WEEK 15 (US-12.1): a closed loop round a rectangle, so a flat map can draw it. Up the left
 * side, along the top, down the right side and back along the bottom; the last step closes the
 * loop. With an odd number of rooms, the spare one hangs off the entrance as a dead end.
 */
public class RingGenerator extends LevelGenerator {
    @Override
    protected void connectRooms(DungeonLevel level) {
        List<Room> rooms = level.getRooms();
        int n = rooms.size();
        if (n < 2) return;

        int loop = (n % 2 == 0) ? n : n - 1;
        int tall = (loop / 2 + 3) / 2;
        int wide = loop / 2 + 2 - tall;

        List<String> path = new ArrayList<>();
        for (int i = 0; i < tall - 1; i++) path.add("north");
        for (int i = 0; i < wide - 1; i++) path.add("east");
        for (int i = 0; i < tall - 1; i++) path.add("south");
        for (int i = 0; i < wide - 1; i++) path.add("west");

        for (int r = 0; r < loop; r++) {
            Room from = rooms.get(r), to = rooms.get((r + 1) % loop);
            if (from.getExits().containsValue(to)) continue;   // a "loop" of two is one corridor
            connect(from, path.get(r), to);
        }
        if (loop < n) connect(rooms.get(0), "west", rooms.get(n - 1));
    }

    @Override
    public String shapeName() {
        return "ring";
    }
}
