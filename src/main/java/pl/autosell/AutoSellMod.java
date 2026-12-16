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
            client.player.sendMessage(Text.literal("AutoSell: " + (enabled ? "WLACZONY" : "WYLACZONY")), false);
        }
        keyWasDown = keyDown;

        if (!enabled || ++timer < DELAY_TICKS) return;
        timer = 0;

        // Nie ma czego sprzedawac - czekaj
        if (client.player.getInventory().count(SELL_ITEM) == 0) return;

        if (client.currentScreen == null) {
            step = 0;
            fails = 0;
            client.player.networkHandler.sendChatCommand("sklep");
            return;
        }

        if (!(client.currentScreen instanceof GenericContainerScreen screen)) return;
        if (!screen.getTitle().getString().toLowerCase().contains("sklep")) return;
        GenericContainerScreenHandler handler = screen.getScreenHandler();

        // Jesli arbuz jest widoczny w sklepie, sprzedaj (Shift + PPM)
        if (click(client, handler, SELL_ITEM, 1, SlotActionType.QUICK_MOVE)) {
            step = 2;
            fails = 0;
        } else if (step == 0 && click(client, handler, Items.WHEAT, 0, SlotActionType.PICKUP)) {
            step = 1;
            fails = 0;
        } else if (step == 1 && click(client, handler, Items.LIME_DYE, 0, SlotActionType.PICKUP)) {
            step = 2;
            fails = 0;
        } else if (++fails >= 5) {
            // Cos poszlo nie tak - zamknij i zacznij od nowa
            client.player.closeHandledScreen();
        }
    }

    private boolean click(MinecraftClient client, GenericContainerScreenHandler handler,
                          Item item, int button, SlotActionType type) {
        for (int i = 0; i < handler.getRows() * 9; i++) {
            if (handler.getSlot(i).getStack().isOf(item)) {
                client.interactionManager.clickSlot(handler.syncId, i, button, type, client.player);
                return true;
            }
        }
        return false;
    }
}
