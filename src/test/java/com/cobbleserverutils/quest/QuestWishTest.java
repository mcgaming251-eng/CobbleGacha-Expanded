package com.cobbleserverutils.quest;

import static org.junit.jupiter.api.Assertions.*;

import com.cobbleserverutils.economy.ShopModel67;
import com.cobbleserverutils.economy.WishKind27;
import java.util.Set;
import org.junit.jupiter.api.Test;

class QuestWishTest {
    @Test void severalReceiptsAreSavedTogetherOrNotAtAll() {
        var wallet = new ShopModel67.Wallet();
        int[] saves = {0};
        assertTrue(QuestWish52.commit(wallet, "a\nb\nc", 3, 0, 0, 0, WishKind27.GACHA, w -> saves[0]++));
        assertEquals(3, wallet.wishes);
        assertEquals(1, saves[0]);
        assertEquals(Set.of("a", "b", "c"), wallet.questReceipts);
        assertFalse(QuestWish52.commit(wallet, "d\nb", 2, 0, 0, 0, WishKind27.GACHA, w -> saves[0]++));
        assertFalse(QuestWish52.commit(wallet, "b", 1, 0, 0, 0, WishKind27.GACHA, w -> saves[0]++));
        assertThrows(IllegalStateException.class, () -> QuestWish52.commit(wallet, "d\ne", 2, 0, 0, 0, WishKind27.GACHA, w -> { throw new IllegalStateException(); }));
        assertEquals(3, wallet.wishes);
        assertEquals(1, saves[0]);
        assertEquals(Set.of("a", "b", "c"), wallet.questReceipts);
    }
}
