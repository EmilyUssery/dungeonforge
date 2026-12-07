package dungeonforge.states;

import dungeonforge.commands.GameContext;

import java.util.List;

public class GameOverState implements GameState {
    private final static List<String> VERBS = List.of(
            "quests", "history", "status", "quit");


    @Override
    public void onEnter(GameContext ctx) {
        // WEEK 15 (US-12.3): won is asked first, because a winner is also alive.
        String ending;
        if (ctx.isWon())                    ending = "=== VICTORY === The Tyrant's hoard is yours. 'quests' for your record, or 'quit'.";
        else if (ctx.getPlayer().isAlive()) ending = "=== YOU leave the dungeon behind === 'quests' for your record, or 'quit'.";
        else                                ending = "=== YOU DIED === 'quests' to see how far you got, or 'quit'.";
        ctx.getBus().message(ending);
    }

    @Override public List<String> availableCommands() { return VERBS; }
    @Override public String name() { return "Game Over"; }
    @Override public boolean isTerminal() { return true; }
}
