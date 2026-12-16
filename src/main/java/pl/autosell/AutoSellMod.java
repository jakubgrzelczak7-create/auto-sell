package pl.autosell;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.Set;

public class AutoSellMod implements ClientModInitializer {
    // Co sprzedawac - dodaj lub usun przedmioty wedlug uznania
    private static final Set<Item> ITEMS = Set.of(
            Items.MELON_SLICE, Items.CARROT, Items.POTATO,
            Items.PUMPKIN, Items.SWEET_BERRIES);

    private static final int DELAY_TICKS = 10; // 20 tickow = 1 sekunda
    private static final int TOGGLE_KEY = GLFW.GLFW_KEY_F8;

    private boolean enabled = false;
    private boolean keyWasDown = false;
    private int timer = 0;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(MinecraftClient client) {
        if (client.player == null || client.interactionManager == null) {
            enabled = false;
            return;
        }

        // Odczyt klawisza bezposrednio, zeby dzialal tez przy otwartym sklepie
        boolean keyDown = InputUtil.isKeyPressed(client.getWindow().getHandle(), TOGGLE_KEY);
        if (keyDown && !keyWasDown) {
            enabled = !enabled;
            client.player.sendMessage(Text.literal("AutoSell: " + (enabled ? "WLACZONY" : "WYLACZONY")), false);
        }
        keyWasDown = keyDown;

        if (!enabled || ++timer < DELAY_TICKS) return;
        timer = 0;

        if (!(client.currentScreen instanceof GenericContainerScreen screen)) return;
        if (!screen.getTitle().getString().toLowerCase().contains("sklep")) return;

        GenericContainerScreenHandler handler = screen.getScreenHandler();
        int shopSize = handler.getRows() * 9;

        for (int i = 0; i < shopSize; i++) {
            Item item = handler.getSlot(i).getStack().getItem();
            if (ITEMS.contains(item) && playerHas(handler, shopSize, item)) {
                // button 1 + QUICK_MOVE = Shift + PPM
                client.interactionManager.clickSlot(handler.syncId, i, 1,
                        SlotActionType.QUICK_MOVE, client.player);
                return;
            }
        }
    }

    private boolean playerHas(GenericContainerScreenHandler handler, int shopSize, Item item) {
        for (int i = shopSize; i < handler.slots.size(); i++) {
            Slot slot = handler.getSlot(i);
            if (slot.getStack().isOf(item)) return true;
        }
        return false;
    }
}
package pl.autosell;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class AutoSellMod implements ClientModInitializer {
    private static final Item SELL_ITEM = Items.MELON_SLICE;
    private static final int DELAY_TICKS = 20; // 1 sekunda miedzy akcjami

    private boolean enabled = false;
    private boolean keyWasDown = false;
    private int timer = 0;
    private int step = 0; // 0 = zboze, 1 = nastepna strona, 2 = sprzedaz
    private int fails = 0;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(MinecraftClient client) {
        if (client.player == null || client.interactionManager == null) {
            enabled = false;
            return;
        }

        boolean keyDown = InputUtil.isKeyPressed(client.getWindow().getHandle(), GLFW.GLFW_KEY_F8);
        if (keyDown && !keyWasDown) {
            enabled = !enabled;
            step = 0;
            fails = 0;
