package com.adventure_long;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class BandolierMenu extends AbstractContainerMenu {
	public record OpenData(ItemStack bandolier) {
		public static final StreamCodec<RegistryFriendlyByteBuf, OpenData> CODEC = StreamCodec.of(
			(buf, data) -> ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, data.bandolier),
			buf -> new OpenData(ItemStack.OPTIONAL_STREAM_CODEC.decode(buf)));
	}

	public static final MenuType<BandolierMenu> TYPE = Registry.register(BuiltInRegistries.MENU,
		Adventure_long.id("talisman_bandolier"), new ExtendedMenuType<>(BandolierMenu::new, OpenData.CODEC));

	private final Player player;
	private final ItemStack bandolier;
	private final BandolierContainer container;
	private final ContainerData data;
	private boolean clientAnimationComplete = true;

	public static ExtendedMenuProvider<OpenData> provider(ServerPlayer wearer) {
		return new ExtendedMenuProvider<>() {
			@Override public OpenData getScreenOpeningData(ServerPlayer player) {
				return new OpenData(wearer.getItemBySlot(EquipmentSlot.CHEST).copy());
			}
			@Override public Component getDisplayName() {
				return Component.translatable("container.adventure_long.talisman_bandolier");
			}
			@Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
				return new BandolierMenu(id, inventory, wearer.getItemBySlot(EquipmentSlot.CHEST));
			}
		};
	}

	public BandolierMenu(int id, Inventory inventory, OpenData payload) {
		this(id, inventory, payload.bandolier());
	}

	private BandolierMenu(int id, Inventory inventory, ItemStack bandolier) {
		super(TYPE, id);
		this.player = inventory.player;
		this.bandolier = bandolier;
		this.container = new BandolierContainer();
		this.data = player.level().isClientSide() ? new SimpleContainerData(3) : new ContainerData() {
			@Override public int get(int index) {
				return switch (index) {
					case 0 -> container.unlocked() ? 1 : 0;
					case 1 -> TalismanClaims.get(((ServerPlayer) player).level().getServer()).mask();
					case 2 -> TalismanConfig.huntClues ? 1 : 0;
					default -> 0;
				};
			}
			@Override public void set(int index, int value) { }
			@Override public int getCount() { return 3; }
		};
		for (int i = 0; i < 12; i++) {
			final int slot = i;
			int x = i < 4 ? 62 + i * 18 : 26 + (i - 4) * 18;
			int y = i < 4 ? 30 : 57;
			addSlot(new Slot(container, i, x, y) {
				@Override public boolean mayPlace(ItemStack stack) {
					return BandolierItem.isTalisman(stack) && (slot < 4 || (data.get(0) == 1 && clientAnimationComplete));
				}
				@Override public boolean mayPickup(Player player) {
					return slot < 4 || (data.get(0) == 1 && clientAnimationComplete);
				}
				@Override public int getMaxStackSize() { return 1; }
			});
		}
		addStandardInventorySlots(inventory, 8, 105);
		addDataSlots(data);
	}

	public boolean unlocked() { return data.get(0) == 1; }
	public boolean showsClues() { return data.get(2) == 1; }
	public boolean talismanClaimed(int slot) { return (data.get(1) & (1 << slot)) != 0; }
	public void setClientAnimationComplete(boolean complete) { clientAnimationComplete = complete; }

	@Override public boolean stillValid(Player player) {
		return player.getItemBySlot(EquipmentSlot.CHEST).is(BandolierItem.ITEM)
			&& (player.level().isClientSide() || player.getItemBySlot(EquipmentSlot.CHEST) == bandolier);
	}

	@Override public ItemStack quickMoveStack(Player player, int index) {
		if (!stillValid(player)) return ItemStack.EMPTY;
		if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
		Slot slot = slots.get(index);
		if (!slot.hasItem()) return ItemStack.EMPTY;
		ItemStack moving = slot.getItem();
		ItemStack original = moving.copy();
		if (index < 12) {
			if (!slot.mayPickup(player) || !moveItemStackTo(moving, 12, slots.size(), true)) return ItemStack.EMPTY;
		} else {
			if (!BandolierItem.isTalisman(moving)) return ItemStack.EMPTY;
			int limit = unlocked() && clientAnimationComplete ? 12 : 4;
			if (!moveItemStackTo(moving, 0, limit, false)) return ItemStack.EMPTY;
		}
		if (moving.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
		return original;
	}

	@Override public void clicked(int slotId, int button, ContainerInput input, Player player) {
		if (!stillValid(player)) {
			if (player instanceof ServerPlayer serverPlayer) serverPlayer.closeContainer();
			return;
		}
		super.clicked(slotId, button, input, player);
	}

	public static void register() { }

	private final class BandolierContainer implements Container {
		private final NonNullList<ItemStack> items = BandolierItem.contents(bandolier);

		boolean unlocked() {
			return BandolierItem.unlocked(items);
		}
		@Override public int getContainerSize() { return 12; }
		@Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
		@Override public ItemStack getItem(int slot) { return items.get(slot); }
		@Override public ItemStack removeItem(int slot, int amount) {
			if (slot >= 4 && !unlocked()) return ItemStack.EMPTY;
			ItemStack taken = items.get(slot).split(amount);
			setChanged();
			return taken;
		}
		@Override public ItemStack removeItemNoUpdate(int slot) {
			if (slot >= 4 && !unlocked()) return ItemStack.EMPTY;
			ItemStack taken = items.get(slot);
			items.set(slot, ItemStack.EMPTY);
			setChanged();
			return taken;
		}
		@Override public void setItem(int slot, ItemStack stack) {
			if (!player.level().isClientSide() && !stack.isEmpty()
				&& (!BandolierItem.isTalisman(stack) || stack.getCount() > 1 || (slot >= 4 && !unlocked()))) return;
			items.set(slot, stack);
			setChanged();
		}
		@Override public void setChanged() {
			if (player.level().isClientSide()) return;
			BandolierItem.relockIfNeeded(items, player);
			BandolierItem.save(bandolier, items);
			player.getInventory().setChanged();
			broadcastChanges();
		}
		@Override public boolean stillValid(Player player) { return BandolierMenu.this.stillValid(player); }
		@Override public void clearContent() {
			if (!player.level().isClientSide()) {
				for (int i = 0; i < 12; i++) {
					ItemStack stack = items.get(i);
					items.set(i, ItemStack.EMPTY);
					if (!stack.isEmpty() && !player.getInventory().add(stack) && !stack.isEmpty()) player.drop(stack, false);
				}
			} else {
				for (int i = 0; i < 12; i++) items.set(i, ItemStack.EMPTY);
			}
			setChanged();
		}
	}
}
