package com.starhaven.test;

import com.starhaven.config.StarhavenConfig;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.ServerOpListEntry;

/**
 * Stage 7B: the server rules a player can see in the Starhaven settings screen are only changed through
 * {@link StarhavenConfig#edit}, which checks the sender's permission, the key and the range. A player who is not an
 * operator changes nothing; a key that is not editable in game is refused; an operator's value is clamped to the range
 * and its step, and saved. The original value is put back at the end.
 */
public class SettingsGameTests implements FabricGameTest {

    private static final String KEY = "travel.time_percent";

    @GameTest(template = EMPTY_STRUCTURE)
    public void serverRulesOnlyForOperatorsAndInRange(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        int before = StarhavenConfig.value(KEY);
        try {
            // not an operator (and not a single-player host): refused
            if (StarhavenConfig.mayEdit(p)) throw new GameTestAssertException("a mock player should not be an operator");
            StarhavenConfig.edit(p, KEY, before == 50 ? 60 : 50);
            if (StarhavenConfig.value(KEY) != before) throw new GameTestAssertException("a non-operator changed " + KEY);
            // operator: allowed, clamped to 10..400 in steps of 5
            // (the GameTest server gives /op level 0, so the entry carries level 4 itself, as a real server's ops.json does)
            p.server.getPlayerList().getOps().add(new ServerOpListEntry(p.getGameProfile(), 4, false));
            if (!StarhavenConfig.mayEdit(p)) throw new GameTestAssertException("an operator may not edit");
            StarhavenConfig.edit(p, KEY, 9999);
            if (StarhavenConfig.value(KEY) != 400) throw new GameTestAssertException("not clamped to 400: " + StarhavenConfig.value(KEY));
            StarhavenConfig.edit(p, KEY, 77);
            if (StarhavenConfig.value(KEY) != 75 && StarhavenConfig.value(KEY) != 80) {
                throw new GameTestAssertException("not on a step of 5: " + StarhavenConfig.value(KEY));
            }
            // a key that is not editable in game: refused even for an operator
            int suit = StarhavenConfig.value("oxygen.suit.basic");
            StarhavenConfig.edit(p, "oxygen.suit.basic", suit + 100);
            if (StarhavenConfig.value("oxygen.suit.basic") != suit) throw new GameTestAssertException("a file-only key was changed in game");
            StarhavenConfig.edit(p, KEY, before);
            if (StarhavenConfig.value(KEY) != before) throw new GameTestAssertException("could not restore " + KEY);
        } finally {
            p.server.getPlayerList().getOps().remove(p.getGameProfile());
        }
        h.succeed();
    }
}
