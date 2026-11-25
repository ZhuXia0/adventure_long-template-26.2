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
	private final SimpleContainer result = new SimpleContainer(1);
	private final ContainerData status = new SimpleContainerData(1);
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
			@Override public boolean mayPlace(ItemStack stack) { return stack.is(BandolierItem.TALISMANS); }
			@Override public int getMaxStackSize() { return 1; }
		});
		addSlot(new Slot(result, 0, 134, 35) {
			@Override public boolean mayPlace(ItemStack stack) { return false; }
			@Override public boolean mayPickup(Player player) { return TalismanWorkbenchMenu.this.canCombine(); }
			@Override public void onTake(Player player, ItemStack stack) {
				if (player.level().isClientSide() || !TalismanWorkbenchMenu.this.canCombine()) return;
				// Both inputs move to one output in the same server menu transaction.
				ItemStack shield = inputs.removeItemNoUpdate(0);
				ItemStack talisman = inputs.removeItemNoUpdate(1);
				// The preview contains no talisman. Move the actual input stack only after
				// vanilla has handed this result stack to the player.
				stack.set(ShieldComponents.BOUND_TALISMAN, talisman);
				shield.shrink(1);
				result.setItem(0, ItemStack.EMPTY);
				TalismanWorkbenchMenu.this.slotsChanged(inputs);
			}
		});
		addStandardInventorySlots(inventory, 8, 84);
		addDataSlots(status);
	}
	public int status() { return status.get(0); }
	private boolean canCombine() {
		ItemStack shield = inputs.getItem(0), talisman = inputs.getItem(1);
		return shield.is(LudwigShieldItem.ITEM) && shield.get(ShieldComponents.BOUND_TALISMAN) == null
			&& talisman.is(BandolierItem.TALISMANS)
			&& LudwigShieldItem.ALLOWED_TALISMANS.contains(talisman.getItem());
	}
	@Override public void slotsChanged(Container container) {
		if (closing) return;
		ItemStack shield = inputs.getItem(0), talisman = inputs.getItem(1);
		int reason = 0;
		if (!shield.isEmpty() && !shield.is(LudwigShieldItem.ITEM)) reason = 1;
		else if (!talisman.isEmpty() && !talisman.is(BandolierItem.TALISMANS)) reason = 2;
		else if (!shield.isEmpty() && shield.get(ShieldComponents.BOUND_TALISMAN) != null && !talisman.isEmpty()) reason = 3;
		else if (!talisman.isEmpty() && !LudwigShieldItem.ALLOWED_TALISMANS.contains(talisman.getItem())) reason = 4;
		status.set(0, reason);
		result.setItem(0, ItemStack.EMPTY);
		if (canCombine()) {
			result.setItem(0, shield.copy());
		}
		super.slotsChanged(container);
	}
	@Override public boolean clickMenuButton(Player player, int id) {
		if (id != 0 || player.level().isClientSide() || !stillValid(player)) return false;
		ItemStack shield = inputs.getItem(0);
		if (!shield.is(LudwigShieldItem.ITEM) || !inputs.getItem(1).isEmpty()) return false;
		ItemStack bound = shield.get(ShieldComponents.BOUND_TALISMAN);
		if (bound == null || bound.isEmpty()) return false;
		// Transfer the component stack into the right slot; keep the same shield in the left.
		shield.remove(ShieldComponents.BOUND_TALISMAN);
		inputs.setItem(1, bound);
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
		result.setItem(0, ItemStack.EMPTY);
	}
	public static void register() { }
	// TODO: 后续扩展其他符咒与盾牌组合
}
