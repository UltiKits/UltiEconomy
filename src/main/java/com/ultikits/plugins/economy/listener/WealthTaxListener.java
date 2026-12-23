package com.ultikits.plugins.economy.listener;

import com.ultikits.plugins.economy.service.WealthTaxService;
import com.ultikits.ultitools.annotations.EventListener;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

@EventListener
public class WealthTaxListener implements Listener {

    private final WealthTaxService wealthTax;

    public WealthTaxListener(WealthTaxService wealthTax) {
        this.wealthTax = wealthTax;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        wealthTax.joined(event.getPlayer());
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        wealthTax.left(event.getPlayer());
    }
}
