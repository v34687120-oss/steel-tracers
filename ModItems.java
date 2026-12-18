package net.fpvdrone;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fpvdrone.item.DroneItem;
import net.fpvdrone.item.RemoteItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

import java.util.function.Function;

public final class ModItems {
	// Drone and remote do not stack, the warhead stacks to 64.
	public static final Item DRONE = register("drone", DroneItem::new, new Item.Settings().maxCount(1));
	public static final Item REMOTE = register("remote", RemoteItem::new, new Item.Settings().maxCount(1));
	public static final Item WARHEAD = register("warhead", Item::new, new Item.Settings());

	private ModItems() {}

	private static <T extends Item> T register(String name, Function<Item.Settings, T> factory, Item.Settings settings) {
		RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(FpvDrone.MOD_ID, name));
		return Registry.register(Registries.ITEM, key, factory.apply(settings.registryKey(key)));
	}

	public static void init() {
		ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries -> {
			entries.add(DRONE);
			entries.add(REMOTE);
			entries.add(WARHEAD);
		});
	}
}
