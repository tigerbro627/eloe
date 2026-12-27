package com.example.smartspawner;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;

import java.util.ArrayList;
import java.util.List;

/** A vanilla 6-row chest screen, so players don't need the mod on their client. */
public class SpawnerMenu extends ChestMenu {
	private static final int XP = 53;

	private final SimpleContainer view;
	private final SpawnerBlockEntity be;

	public SpawnerMenu(int id, Inventory inventory, SpawnerBlockEntity be) {
		this(id, inventory, be, new SimpleContainer(54));
	}

	private SpawnerMenu(int id, Inventory inventory, SpawnerBlockEntity be, SimpleContainer view) {
		super(MenuType.GENERIC_9x6, id, inventory, view, 6);
		this.be = be;
		this.view = view;
		refresh();
	}

	private void refresh() {
		SpawnerData data = SpawnerLogic.data(be);
		for (int i = 0; i < 54; i++) view.setItem(i, ItemStack.EMPTY);
		for (int i = 0; i < data.items().size() && i < SpawnerLogic.SLOTS; i++) {
			view.setItem(i, data.items().get(i).copy());
		}
		view.setItem(XP, button(Items.EXPERIENCE_BOTTLE, "Collect " + data.xp() + " XP"));
	}

	private static ItemStack button(Item item, String name) {
		ItemStack stack = new ItemStack(item);
		stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
		return stack;
	}

	@Override
	public void clicked(int slotId, int button, ContainerInput input, Player player) {
		// super is never called: nothing can be moved in or dragged out by hand.
		if (!(player instanceof ServerPlayer) || !stillValid(player)) return;

		SpawnerData data = SpawnerLogic.data(be);
		List<ItemStack> items = new ArrayList<>();
		data.items().forEach(s -> items.add(s.copy()));
		int xp = data.xp();

		if (slotId >= 0 && slotId < items.size()) {
			player.getInventory().add(items.get(slotId)); // shrinks the stack by what fit
		} else if (slotId == XP && xp > 0) {
			player.giveExperiencePoints(xp);
			xp = 0;
		}
		items.removeIf(ItemStack::isEmpty);

		SpawnerLogic.save(be, new SpawnerData(xp, items));
		refresh();
		sendAllDataToRemote();
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean stillValid(Player player) {
		return !be.isRemoved()
				&& player.level() instanceof ServerLevel level
				&& level == be.getLevel()
				&& player.distanceToSqr(be.getBlockPos().getX() + 0.5, be.getBlockPos().getY() + 0.5, be.getBlockPos().getZ() + 0.5) <= 64;
	}
}
