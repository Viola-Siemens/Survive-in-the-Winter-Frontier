package com.hexagram2021.misc_twf_adventure.common.menu;

import com.hexagram2021.misc_twf_adventure.common.menu.slot.BulletSlotItemHandler;
import com.tiviacz.travelersbackpack.inventory.BackpackWrapper;
import com.tiviacz.travelersbackpack.inventory.menu.AbstractBackpackMenu;
import com.tiviacz.travelersbackpack.inventory.menu.slot.DisabledSlot;
import com.tiviacz.travelersbackpack.util.Reference;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * 旅行背包 TAC 弹药槽菜单的抽象基类喵~
 *
 * <p>本菜单与原版旅行背包菜单的槽位布局并不相同：它只展示 9 格弹药槽与玩家物品栏
 * （对应 {@code travelers_backpack_tac_slot.png} 的 176x144 界面），不展示背包库存、
 * 工具与升级槽，因此不能继承 {@code BackpackBaseMenu}——那样会在构造时把整套背包槽位
 * 一并加进来，并且关闭界面时还会触发其 {@code removed} 里的合成槽/储罐槽清理逻辑喵~</p>
 *
 * <p>这里照 Travelers Backpack 自己的 {@code BackpackSettingsMenu} 的做法：继承
 * {@link AbstractBackpackMenu}，只重写 {@link #addSlots()} 来声明本界面真正需要的槽位喵~</p>
 *
 * @author liudongyu
 */
public abstract class AbstractTravelersBackpackTacMenu extends AbstractBackpackMenu {
	/** 弹药槽数量，与原版 TaC 背包弹药槽界面保持一致，为 9 格喵~ */
	public static final int AMMO_SLOT_COUNT = BackpackAmmoHandler.SLOTS;
	/** 槽位列的水平起始坐标喵~ */
	private static final int SLOT_START_X = 8;
	/** 弹药槽的纵坐标喵~ */
	private static final int AMMO_SLOT_Y = 17;
	/** 玩家物品栏第一行的纵坐标喵~ */
	private static final int PLAYER_INV_Y = 62;
	/** 玩家快捷栏的纵坐标喵~ */
	private static final int PLAYER_HOT_Y = 120;
	/** 单个槽位的边长（含间距）喵~ */
	private static final int SLOT_SIZE = 18;

	private final BackpackAmmoHandler ammoHandler;
	private int ammoStart;
	private int ammoEnd;

	protected AbstractTravelersBackpackTacMenu(MenuType<?> menuType, int id, Inventory inventory, BackpackWrapper wrapper) {
		super(menuType, id, inventory, wrapper);
		this.ammoHandler = new BackpackAmmoHandler(wrapper);
		// 父类不会调用 addSlots，槽位必须由本类在弹药处理器就绪后自行构建喵~
		this.addSlots();
		// 登记使用者，背包数据组件变化时 BackpackWrapper 才知道要同步给谁喵~
		this.wrapper.addUser(inventory.player);
	}

	/**
	 * 构建本菜单的槽位布局：先 9 格弹药槽，再玩家物品栏与快捷栏喵~
	 *
	 * <p>服务端与客户端都会走这个方法，因此不能在这里写任何只属于服务端的逻辑喵~</p>
	 */
	public void addSlots() {
		// 弹药槽：0 ~ 8，只接受 Superb Warfare 的弹药与弹药盒喵~
		this.ammoStart = this.slots.size();
		for(int i = 0; i < AMMO_SLOT_COUNT; i++) {
			this.addSlot(new BulletSlotItemHandler(this.ammoHandler, i, SLOT_START_X + i * SLOT_SIZE, AMMO_SLOT_Y));
		}
		this.ammoEnd = this.slots.size();

		// 玩家物品栏：9 ~ 35，快捷栏：36 ~ 44喵~
		this.PLAYER_INV_START = this.slots.size();
		this.addPlayerInventorySlots();
		this.PLAYER_HOT_END = this.slots.size();
	}

	/**
	 * 获取弹药槽处理器喵~
	 *
	 * @return 弹药槽处理器喵~
	 */
	public BackpackAmmoHandler getAmmoHandler() {
		return this.ammoHandler;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = this.getSlot(index);
		if(slot == null || !slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack result = stack.copy();
		if(index >= this.ammoStart && index < this.ammoEnd) {
			// 弹药槽 -> 玩家物品栏，从快捷栏往前塞，与原版行为一致喵~
			if(!this.moveItemStackTo(stack, this.PLAYER_INV_START, this.PLAYER_HOT_END, true)) {
				return ItemStack.EMPTY;
			}
		} else if(!this.moveItemStackTo(stack, this.ammoStart, this.ammoEnd, false)) {
			// 玩家物品栏 -> 弹药槽，弹药槽放不下就保持原样喵~
			return ItemStack.EMPTY;
		}
		if(stack.isEmpty()) {
			slot.set(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		if(stack.getCount() == result.getCount()) {
			return ItemStack.EMPTY;
		}
		slot.onTake(player, stack);
		return result;
	}

	@Override
	public void removed(Player player) {
		// 客户端同样会触发 removed，只需要维护服务端的「使用者」列表喵~
		if(player.level().isClientSide) {
			return;
		}
		this.wrapper.playersUsing.remove(player);
		super.removed(player);
	}

	@Override
	public boolean stillValid(Player player) {
		return true;
	}

	/**
	 * 添加玩家物品栏与快捷栏槽位喵~
	 *
	 * <p>背包本体所在的槽位会被禁用，避免背包在自己的界面打开期间被挪动，
	 * 导致 {@link BackpackWrapper#sendDataToClients} 按过期的槽位索引同步数据喵~</p>
	 */
	private void addPlayerInventorySlots() {
		int backpackSlotIndex = this.wrapper.getBackpackSlotIndex();
		for(int row = 0; row < 3; row++) {
			for(int column = 0; column < 9; column++) {
				this.addPlayerSlot(column + row * 9 + 9, backpackSlotIndex, column, PLAYER_INV_Y + row * SLOT_SIZE);
			}
		}
		for(int column = 0; column < 9; column++) {
			this.addPlayerSlot(column, backpackSlotIndex, column, PLAYER_HOT_Y);
		}
	}

	/**
	 * 添加单个玩家槽位，必要时替换为禁用槽位喵~
	 *
	 * @param index             玩家物品栏中的槽位索引喵~
	 * @param backpackSlotIndex 背包本体所在的槽位索引，{@code -1} 表示手持喵~
	 * @param column            列号喵~
	 * @param y                 纵坐标喵~
	 */
	private void addPlayerSlot(int index, int backpackSlotIndex, int column, int y) {
		int x = SLOT_START_X + column * SLOT_SIZE;
		if(this.wrapper.getScreenID() == Reference.ITEM_SCREEN_ID && index == backpackSlotIndex) {
			this.disabledSlotIndex = this.slots.size();
			this.addSlot(new DisabledSlot(this.inventory, index, x, y));
		} else {
			this.addSlot(new Slot(this.inventory, index, x, y));
		}
	}
}
