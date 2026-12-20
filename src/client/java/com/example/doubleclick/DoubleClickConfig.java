package com.example.doubleclick;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Конфиг: .minecraft/config/doubleclick.json
 * Файл перечитывается автоматически, если ты его изменил (перезапуск игры не нужен).
 */
public final class DoubleClickConfig {

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("doubleclick.json");

	private static DoubleClickConfig instance = new DoubleClickConfig();
	private static long lastModified = -1;

	/** true - задержка между кликами случайная (min..max), false - всегда fixedDelayMs. */
	public boolean randomizeDelay = true;
	/** Минимальная задержка между первым и вторым кликом, мс. */
	public int minDelayMs = 50;
	/** Максимальная задержка между первым и вторым кликом, мс. */
	public int maxDelayMs = 120;
	/** Фиксированная задержка, мс (когда randomizeDelay = false). */
	public int fixedDelayMs = 80;

	public long nextDelayMs() {
		if (!randomizeDelay) {
			return Math.max(0, fixedDelayMs);
		}
		int lo = Math.max(0, Math.min(minDelayMs, maxDelayMs));
		int hi = Math.max(0, Math.max(minDelayMs, maxDelayMs));
		return ThreadLocalRandom.current().nextInt(lo, hi + 1);
	}

	public static synchronized DoubleClickConfig get() {
		try {
			if (Files.exists(PATH)) {
				long modified = Files.getLastModifiedTime(PATH).toMillis();
				if (modified != lastModified) {
					try (Reader reader = Files.newBufferedReader(PATH)) {
						DoubleClickConfig loaded = GSON.fromJson(reader, DoubleClickConfig.class);
						if (loaded != null) {
							instance = loaded;
						}
					}
					lastModified = modified;
				}
			} else {
				instance.save();
			}
		} catch (Exception e) {
			DoubleClickClient.LOGGER.error("Не удалось прочитать конфиг, использую значения по умолчанию", e);
		}
		return instance;
	}

	public synchronized void save() {
		try {
			Files.createDirectories(PATH.getParent());
			Files.writeString(PATH, GSON.toJson(this));
			lastModified = Files.getLastModifiedTime(PATH).toMillis();
		} catch (Exception e) {
			DoubleClickClient.LOGGER.error("Не удалось сохранить конфиг", e);
		}
	}
}
