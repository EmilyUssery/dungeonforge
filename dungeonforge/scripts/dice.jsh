// Week 15. What attack does the adapter give the two monsters the CSV rolls with two dice?
var defs = new dungeonforge.legacy.LegacyBestiaryAdapter(new dungeonforge.legacy.LegacyBestiary("bestiary.csv"), "x").definitions();
for (var d : defs) if (d.id.equals("crypt_warden") || d.id.equals("hoarfrost_elk")) System.out.println(d.id + " attack " + d.attack);
/exit
