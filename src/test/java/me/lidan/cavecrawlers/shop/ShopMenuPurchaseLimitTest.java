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
        assertFalse(ShopMenu.tryCountPurchase(player));

        ShopMenu.PURCHASE_WINDOW.resetCooldown(player);
        useAllPurchases(player);
        assertFalse(ShopMenu.tryCountPurchase(player));
    }

    @Test
    void limitIsPerPlayer() {
        useAllPurchases(UUID.randomUUID());
        assertTrue(ShopMenu.tryCountPurchase(UUID.randomUUID()));
    }

    private static void useAllPurchases(UUID player) {
        for (int i = 0; i < ShopMenu.MAX_PURCHASES_PER_SECOND; i++) {
            assertTrue(ShopMenu.tryCountPurchase(player));
        }
    }
}
