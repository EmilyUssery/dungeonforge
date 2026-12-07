package dungeonforge.commands;

import dungeonforge.events.GameEvent;
import dungeonforge.items.Item;

/** WEEK 7 -- COMMAND. Picks an item off the floor or out of a chest. */
public class TakeCommand extends AbstractCommand {

    public TakeCommand(GameContext ctx, String itemName) { super(ctx, itemName); }

    @Override
    protected boolean doExecute() {
        Item found = null;
        java.util.Iterator<Item> it = room().contents();
        while (it.hasNext()) {
            Item candidate = it.next();
            if (matches(candidate)) {
                found = candidate;
                break;
            }
        }

        if (found == null) {
            bus().message("There is nothing like that here.");
            return false;
        }
        if (!player().canCarry(found)) {
            bus().message(String.format("The %s weighs %.1fkg and you are already carrying %.1f of %.1fkg.",
                    found.getName(), found.getWeight(),
                    player().carriedWeight(), player().carryCapacity()));
            return false;
        }
        // US-10.4. Remove it only now that we know it has somewhere to go. Sprint 10 removed it
        // first, so an item too heavy to carry left the room and arrived nowhere.
        it.remove();
        player().addItem(found);
        bus().publish(GameEvent.message("You take " + found.getName() + "."));
        return true;
    }

    private boolean matches(Item i) {
        return args.isBlank() || i.getName().toLowerCase().contains(args.toLowerCase());
    }

    @Override public String getDescription() { return ("take " + args).trim(); }
}
