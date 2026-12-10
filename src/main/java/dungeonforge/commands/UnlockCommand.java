package dungeonforge.commands;

import dungeonforge.factory.BossRoomPopulator;
import dungeonforge.items.Item;
import dungeonforge.items.Key;
import dungeonforge.items.LockedChest;

/** WEEK 14 -- tries every key you carry on the first locked chest here that matches. */
public class UnlockCommand extends AbstractCommand {

    public UnlockCommand(GameContext ctx, String args) { super(ctx, args); }

    @Override
    protected boolean doExecute() {
        // WEEK 15 (US-12.3): the floor first, then the pack, so a hoard carried off still locked
        // can be opened where you stand.
        LockedChest target = firstLockedMatch(room().getFloorItems());
        if (target == null) target = firstLockedMatch(player().getInventory());
        if (target == null) {
            bus().message("There is nothing locked here.");
            return false;
        }
        for (Item i : player().getInventory()) {
            if (i instanceof Key k && target.unlock(k)) {
                bus().message("The " + k.getName() + " turns. " + target.getName() + " opens.");
                if (BossRoomPopulator.HOARD_LOCK.equals(k.opens())) ctx.claimVictory(target.getValue());
                return true;
            }
        }
        bus().message("You have no key that fits the " + target.getName() + ".");
        return false;
    }

    private LockedChest firstLockedMatch(java.util.List<Item> items) {
        for (Item i : items) {
            if (i instanceof LockedChest lc && lc.isLocked() && matches(lc)) return lc;
        }
        return null;
    }

    private boolean matches(Item i) {
        return args.isBlank() || i.getName().toLowerCase().contains(args.toLowerCase());
    }

    @Override public String getDescription() { return ("unlock " + args).trim(); }
}
