package dungeonforge.gui;

import dungeonforge.core.Player;
import dungeonforge.items.Item;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * WEEK 15 (US-12.4) -- the pack as a tree of labels, for a TreeView.
 *
 * Built by walking Item.children(), the Composite from Week 13. A locked chest answers with no
 * children (the Proxy from Week 14), so it shows as a leaf, and this class never needs to know why.
 */
public record PackNode(String label, List<PackNode> children) {

    public PackNode {
        children = List.copyOf(children);
    }

    public boolean isLeaf() { return children.isEmpty(); }

    /** The whole pack: a root, one child per carried item. */
    public static PackNode of(Player player) {
        List<PackNode> top = new ArrayList<>();
        for (Item item : player.getInventory()) {
            String mark = "";
            if (item == player.getEquippedWeapon()) mark = " (wielded)";
            else if (item == player.getWornArmor()) mark = " (worn)";
            top.add(of(item, mark));
        }
        return new PackNode("Pack (" + player.getInventory().size() + ")", top);
    }

    private static PackNode of(Item item, String mark) {
        List<PackNode> kids = new ArrayList<>();
        for (Iterator<Item> it = item.children(); it.hasNext(); ) kids.add(of(it.next(), ""));
        return new PackNode(item.describe() + mark, kids);
    }

    @Override public String toString() { return label; }
}
