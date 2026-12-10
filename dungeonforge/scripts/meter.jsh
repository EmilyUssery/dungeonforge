// Week 15. Four hits: low, still low, recovered, low again. How many DANGER warnings?
var p = new dungeonforge.core.Player("x");
var bus = new dungeonforge.events.EventBus();
int[] warned = {0};
bus.subscribe(e -> { if (String.valueOf(e.get("text")).contains("DANGER")) warned[0]++; });
bus.subscribe(new dungeonforge.events.DamageMeter(bus, p, 0.25));
for (int hp : new int[] {18, 17, 75, 18}) { p.setHp(hp); bus.publish(dungeonforge.events.GameEvent.of(dungeonforge.events.EventType.DAMAGE_TAKEN, "amount", 1)); }
System.out.println("warnings " + warned[0]);
/exit
