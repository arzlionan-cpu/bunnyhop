package com.example.bunnyhop;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.Locale;

public class BunnyHopClient implements ClientModInitializer {
	private static final String MOD_ID = "bunnyhop";

	/** Distance from the bottom of the screen in GUI pixels: puts the counter above the hotbar, XP bar and hearts. */
	private static final int COUNTER_BOTTOM_OFFSET = 66;

	private final KeyMapping.Category category = KeyMapping.Category.register(
			Identifier.fromNamespaceAndPath(MOD_ID, "controls"));

	/** Default key is B. Can be changed in Options > Controls > Key Binds. */
	private final KeyMapping toggleKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.bunnyhop.toggle",
			InputConstants.Type.KEYSYM,
			InputConstants.KEY_B,
			category
	));

	@Override
	public void onInitializeClient() {
		ClientTickEvents.END_CLIENT_TICK.register(this::onEndClientTick);

		HudElementRegistry.attachElementBefore(
				VanillaHudElements.CHAT,
				Identifier.fromNamespaceAndPath(MOD_ID, "hop_counter"),
				BunnyHopClient::renderHopCounter
		);
	}

	private void onEndClientTick(Minecraft client) {
		while (toggleKey.consumeClick()) {
			boolean enabled = BunnyHopState.toggle();
			if (client.player != null) {
				client.player.displayClientMessage(
						Component.literal(enabled ? "Bunnyhop: ВКЛ" : "Bunnyhop: ВЫКЛ"), true);
			}
		}
		BunnyHopState.onClientTickEnd(client.player);
	}

	/**
	 * Draws the hop counter and the speed multiplier (current speed / sprint speed).
	 * Draws nothing while the mode is off, so the HUD looks exactly like vanilla.
	 */
	private static void renderHopCounter(GuiGraphics graphics, DeltaTracker tickCounter) {
		if (!BunnyHopState.isEnabled()) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();
		double speed = minecraft.player == null
				? 0.0
				: BunnyHopPhysics.horizontalSpeed(minecraft.player.getDeltaMovement());
		String multiplier = String.format(Locale.ROOT, "%.1f", speed / BunnyHopPhysics.SPRINT_SPEED);
		String text = "Удачные бхопы: " + BunnyHopState.getSuccessfulHops()
				+ "  |  Ускорение: " + multiplier + "×";
		int x = (minecraft.getWindow().getGuiScaledWidth() - minecraft.font.width(text)) / 2;
		int y = minecraft.getWindow().getGuiScaledHeight() - COUNTER_BOTTOM_OFFSET;
		graphics.drawString(minecraft.font, text, x, y, 0xFFFFFFFF, true);
	}
}
