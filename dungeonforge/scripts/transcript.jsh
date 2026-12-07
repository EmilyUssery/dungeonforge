// Week 15. Plays walkthrough15 and counts transcript lines that repeat the line before them.
var s = dungeonforge.session.GameSession.start("Delver");
for (String line : java.nio.file.Files.readAllLines(java.nio.file.Path.of("scripts/walkthrough15.txt"))) { if (!s.isRunning()) break; s.runLine(line); }
var t = s.transcript(); int dup = 0; for (int i = 1; i < t.size(); i++) if (t.get(i).equals(t.get(i-1))) dup++;
System.out.println("transcript lines " + t.size() + "   repeated-in-a-row " + dup);
/exit
