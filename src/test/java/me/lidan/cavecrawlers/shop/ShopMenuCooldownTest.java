package me.lidan.cavecrawlers.shop;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShopMenuCooldownTest {

    @Test
    void secondPurchaseWithinOneSecondIsBlocked() {
        UUID player = UUID.randomUUID();
        assertTrue(ShopMenu.tryStartPurchaseCooldown(player));
        assertFalse(ShopMenu.tryStartPurchaseCooldown(player));
    }

    @Test
    void cooldownIsPerPlayer() {
        assertTrue(ShopMenu.tryStartPurchaseCooldown(UUID.randomUUID()));
        assertTrue(ShopMenu.tryStartPurchaseCooldown(UUID.randomUUID()));
    }
}
