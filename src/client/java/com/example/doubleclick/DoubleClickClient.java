package com.example.doubleclick;

import com.example.doubleclick.mixin.client.MinecraftInvoker;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class DoubleClickClient implements ClientModInitializer {

	public static final String MOD_ID = "doubleclick";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static final ScheduledExecutorService SCHEDULER = Executors.newSingleThreadScheduledExecutor(runnable -> {
		Thread thread = new Thread(runnable, "doubleclick-scheduler");
		thread.setDaemon(true);
		return thread;
	});

	private static KeyMapping doubleLeftKey;
	private static KeyMapping doubleRightKey;

	@Override
	public void onInitializeClient() {
		DoubleClickConfig.get();

		KeyMapping.Category category = KeyMapping.Category.register(
				Identifier.fromNamespaceAndPath(MOD_ID, "main")
		);

		// Бинды меняются в Настройки -> Управление -> Привязки клавиш -> Double Click
		doubleLeftKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.doubleclick.double_left",
				InputConstants.Type.KEYSYM,
				InputConstants.KEY_Z,
				category
		));
		doubleRightKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.doubleclick.double_right",
				InputConstants.Type.KEYSYM,
				InputConstants.KEY_X,
				category
		));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (doubleLeftKey.consumeClick()) {
				trigger(client, true);
			}
			while (doubleRightKey.consumeClick()) {
				trigger(client, false);
			}
		});
	}

	private static void trigger(Minecraft mc, boolean left) {
		if (mc.player == null || mc.screen != null) {
			return;
		}

		// Первый клик сразу
		click(mc, left);

		// Второй клик через случайную задержку (в мс, не привязана к тикам)
		long delay = DoubleClickConfig.get().nextDelayMs();
		SCHEDULER.schedule(() -> mc.execute(() -> {
			if (mc.player != null && mc.screen == null) {
				click(mc, left);
			}
		}), delay, TimeUnit.MILLISECONDS);
	}

	private static void click(Minecraft mc, boolean left) {
		MinecraftInvoker invoker = (MinecraftInvoker) mc;
		if (left) {
			invoker.doubleclick$startAttack();
		} else {
			invoker.doubleclick$startUseItem();
		}
	}
}
