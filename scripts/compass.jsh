// Week 15. Counts, over the dungeons from 50 seeds, the doors that do not come back the way they
// went, and the levels whose doors cannot all be drawn on one square grid.
var opp = java.util.Map.of("north","south","south","north","east","west","west","east");
var step = java.util.Map.of("north",new int[]{0,-1},"south",new int[]{0,1},"east",new int[]{1,0},"west",new int[]{-1,0});
int doors = 0, wrongWayBack = 0, levels = 0, undrawable = 0;
for (long seed = 1; seed <= 50; seed++) {
  dungeonforge.config.RandomSource.getInstance().reseed(seed);
  for (var level : dungeonforge.session.GameSession.buildWorldOnly("x").getLevels()) {
    levels++;
    var pos = new java.util.HashMap<dungeonforge.core.Room,String>(); var who = new java.util.HashMap<String,dungeonforge.core.Room>();
    var queue = new java.util.ArrayDeque<dungeonforge.core.Room>(); var first = level.getRooms().get(0);
    pos.put(first, "0,0"); who.put("0,0", first); queue.add(first); boolean bad = false;
    while (!queue.isEmpty()) {
      var r = queue.poll(); String[] p = pos.get(r).split(",");
      for (var e : r.getExits().entrySet()) {
        if (!opp.containsKey(e.getKey())) continue;
        doors++;
        if (e.getValue().getExit(opp.get(e.getKey())) != r) wrongWayBack++;
        int[] d = step.get(e.getKey());
        String there = (Integer.parseInt(p[0]) + d[0]) + "," + (Integer.parseInt(p[1]) + d[1]);
        var n = e.getValue();
        if (pos.containsKey(n)) { if (!pos.get(n).equals(there)) bad = true; continue; }
        if (who.containsKey(there)) bad = true;
        pos.put(n, there); who.put(there, n); queue.add(n);
      }
    }
    if (bad) undrawable++;
  }
}
System.out.println("doors " + doors + "   wrong-way-back " + wrongWayBack + "   levels " + levels + "   undrawable " + undrawable);
/exit
