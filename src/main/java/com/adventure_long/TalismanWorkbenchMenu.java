package com.adventure_long;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class TalismanWorkbenchMenu extends AbstractContainerMenu {
	public record OpenData(BlockPos pos) {
		public static final StreamCodec<RegistryFriendlyByteBuf, OpenData> CODEC = StreamCodec.of(
			(buf, data) -> buf.writeBlockPos(data.pos()), buf -> new OpenData(buf.readBlockPos()));
	}
	public static final MenuType<TalismanWorkbenchMenu> TYPE = Registry.register(BuiltInRegistries.MENU,
		Adventure_long.id("talisman_workbench"), new ExtendedMenuType<>(TalismanWorkbenchMenu::new, OpenData.CODEC));
	private final BlockPos pos;
	private final SimpleContainer inputs = new SimpleContainer(2) {
		@Override public void setChanged() { TalismanWorkbenchMenu.this.slotsChanged(this); }
	};
	private final SimpleContainer result = new SimpleContainer(2);
	private final ContainerData state = new SimpleContainerData(2);
	private boolean closing;

	public static ExtendedMenuProvider<OpenData> provider(BlockPos pos) {
		return new ExtendedMenuProvider<>() {
			@Override public OpenData getScreenOpeningData(ServerPlayer player) { return new OpenData(pos); }
			@Override public Component getDisplayName() {
				return Component.translatable("container.adventure_long.talisman_workbench");
			}
			@Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
				return new TalismanWorkbenchMenu(id, inventory, pos);
			}
		};
	}
	public TalismanWorkbenchMenu(int id, Inventory inventory, OpenData data) { this(id, inventory, data.pos()); }
	private TalismanWorkbenchMenu(int id, Inventory inventory, BlockPos pos) {
		super(TYPE, id);
		this.pos = pos;
		addSlot(new Slot(inputs, 0, 44, 35) {
			@Override public boolean mayPlace(ItemStack stack) { return stack.is(LudwigShieldItem.ITEM); }
			@Override public int getMaxStackSize() { return 1; }
		});
		addSlot(new Slot(inputs, 1, 80, 35) {
			@Override public boolean isActive() { return mode() == 0; }
			@Override public boolean mayPlace(ItemStack stack) { return mode() == 0 && stack.is(BandolierItem.TALISMANS); }
			@Override public int getMaxStackSize() { return 1; }
		});
		addSlot(new Slot(result, 0, 134, 35) {
			@Override public boolean mayPlace(ItemStack stack) { return false; }
			@Override public boolean isActive() { return mode() == 0 || mode() == 1; }
			@Override public boolean mayPickup(Player player) { return mode() == 0 ? canCombine() : canDisassemble(); }
			@Override public void onTake(Player player, ItemStack stack) {
				if (player.level().isClientSide()) return;
				if (mode() == 0 && canCombine()) {
					ItemStack shield = inputs.removeItemNoUpdate(0);
					ItemStack talisman = inputs.removeItemNoUpdate(1);
					stack.set(ShieldComponents.BOUND_TALISMAN, talisman);
					shield.shrink(1);
					result.clearContent();
					slotsChanged(inputs);
				} else if (mode() == 1 && canDisassemble()) {
					finishDisassembly(player, 0);
				}
			}
		});
		addSlot(new Slot(result, 1, 98, 35) {
			@Override public boolean mayPlace(ItemStack stack) { return false; }
			@Override public boolean isActive() { return mode() == 1; }
			@Override public boolean mayPickup(Player player) { return mode() == 1 && canDisassemble(); }
			@Override public void onTake(Player player, ItemStack stack) {
				if (!player.level().isClientSide() && mode() == 1 && canDisassemble()) finishDisassembly(player, 1);
			}
		});
		addStandardInventorySlots(inventory, 8, 84);
		addDataSlots(state);
	}
	public int status() { return state.get(1); }
	public int mode() { return state.get(0); }
	private boolean canCombine() {
		ItemStack shield = inputs.getItem(0), talisman = inputs.getItem(1);
		return shield.is(LudwigShieldItem.ITEM) && shield.get(ShieldComponents.BOUND_TALISMAN) == null
			&& talisman.is(BandolierItem.TALISMANS)
			&& LudwigShieldItem.ALLOWED_TALISMANS.contains(talisman.getItem());
	}
	private boolean canDisassemble() {
		ItemStack shield = inputs.getItem(0);
		return shield.is(LudwigShieldItem.ITEM)
			&& shield.get(ShieldComponents.BOUND_TALISMAN) instanceof ItemStack bound
			&& !bound.isEmpty();
	}
	private void finishDisassembly(Player player, int takenSlot) {
		ItemStack bound = inputs.getItem(0).get(ShieldComponents.BOUND_TALISMAN);
		if (!(bound instanceof ItemStack talisman) || talisman.isEmpty()) return;
		ItemStack other = result.getItem(1 - takenSlot).copy();
		inputs.removeItemNoUpdate(0);
		result.clearContent();
		if (!other.isEmpty() && !player.getInventory().add(other) && !other.isEmpty()) player.drop(other, false);
		slotsChanged(inputs);
	}
	@Override public void slotsChanged(Container container) {
		if (closing) return;
		ItemStack shield = inputs.getItem(0), talisman = inputs.getItem(1);
		int reason = 0;
		if (!shield.isEmpty() && !shield.is(LudwigShieldItem.ITEM)) reason = 1;
		else if (mode() == 0 && !talisman.isEmpty() && !talisman.is(BandolierItem.TALISMANS)) reason = 2;
		else if (mode() == 0 && !shield.isEmpty() && shield.get(ShieldComponents.BOUND_TALISMAN) != null && !talisman.isEmpty()) reason = 3;
		else if (mode() == 0 && !talisman.isEmpty() && !LudwigShieldItem.ALLOWED_TALISMANS.contains(talisman.getItem())) reason = 4;
		else if (mode() == 1 && !shield.isEmpty() && !canDisassemble()) reason = 5;
		state.set(1, reason);
		result.clearContent();
		if (mode() == 0 && canCombine()) {
			ItemStack assembled = shield.copy();
			assembled.set(ShieldComponents.BOUND_TALISMAN, talisman.copy());
			result.setItem(0, assembled);
		} else if (mode() == 1 && canDisassemble()) {
			ItemStack unbound = shield.copy();
			unbound.remove(ShieldComponents.BOUND_TALISMAN);
			result.setItem(0, unbound);
			result.setItem(1, shield.get(ShieldComponents.BOUND_TALISMAN).copy());
		}
		super.slotsChanged(container);
	}
	@Override public boolean clickMenuButton(Player player, int id) {
		if ((id != 0 && id != 1) || player.level().isClientSide() || !stillValid(player)) return false;
		if (mode() == id) return true;
		state.set(0, id);
		ItemStack hiddenTalisman = inputs.getItem(1);
		if (!hiddenTalisman.isEmpty() && !player.getInventory().add(hiddenTalisman.copy())
			&& !hiddenTalisman.isEmpty()) player.drop(hiddenTalisman.copy(), false);
		inputs.setItem(1, ItemStack.EMPTY);
		slotsChanged(inputs);
		return true;
	}
	@Override public ItemStack quickMoveStack(Player player, int index) {
		// Explicit slot actions avoid a second output transfer by shift clicking.
		return ItemStack.EMPTY;
	}
	@Override public boolean stillValid(Player player) {
		return player.level().getBlockState(pos).is(TalismanWorkbenchBlock.BLOCK)
			&& player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64;
	}
	@Override public void removed(Player player) {
		super.removed(player);
		if (player.level().isClientSide()) return;
		closing = true;
		for (int slot = 0; slot < 2; slot++) {
			ItemStack stack = inputs.removeItemNoUpdate(slot);
			if (!stack.isEmpty() && !player.getInventory().add(stack) && !stack.isEmpty()) player.drop(stack, false);
		}
		result.clearContent();
	}
	public static void register() { }
	// TODO: 后续扩展其他符咒与盾牌组合
}
