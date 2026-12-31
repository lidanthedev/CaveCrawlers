package me.lidan.cavecrawlers.shop;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShopMenuPurchaseLimitTest {

    @Test
    void blocksPurchasesOverTheLimitUntilTheNextSecond() {
        UUID player = UUID.randomUUID();
        useAllPurchases(player);
        assertFalse(ShopMenu.tryCountPurchase(player, 4));

        ShopMenu.PURCHASE_WINDOW.resetCooldown(player);
        useAllPurchases(player);
        assertFalse(ShopMenu.tryCountPurchase(player, 4));
    }

    @Test
    void limitIsPerPlayer() {
        useAllPurchases(UUID.randomUUID());
        assertTrue(ShopMenu.tryCountPurchase(UUID.randomUUID(), 4));
    }

    @Test
    void zeroMeansNoLimit() {
        UUID player = UUID.randomUUID();
        for (int i = 0; i < 100; i++) {
            assertTrue(ShopMenu.tryCountPurchase(player, 0));
        }
    }

    private static void useAllPurchases(UUID player) {
        for (int i = 0; i < 4; i++) {
            assertTrue(ShopMenu.tryCountPurchase(player, 4));
        }
    }
}
