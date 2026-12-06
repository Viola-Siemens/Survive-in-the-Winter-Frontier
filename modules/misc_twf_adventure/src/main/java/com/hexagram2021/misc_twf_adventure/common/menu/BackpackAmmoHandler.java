package com.hexagram2021.misc_twf_adventure.common.menu;

import com.hexagram2021.misc_twf_adventure.common.data_component.TravelersBackpackTacData;
import com.hexagram2021.misc_twf_adventure.common.register.MISCTWFDataComponentTypes;
import com.tiviacz.travelersbackpack.inventory.BackpackWrapper;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.List;

/**
 * 战术背包的弹药槽处理器喵~
 *
 * <p>1.21 的 Travelers Backpack 用 {@link BackpackWrapper} 统一持有背包状态，因此弹药槽改为
 * 直接读写背包物品上的 {@code TRAVELERS_BACKPACK_TAC_DATA} 数据组件：打开界面时装载，
 * 槽位变化时写回，避免为方块实体/容器各写一套 NBT mixin喵~</p>
 *
 * <p>写回必须走 {@link BackpackWrapper#setDataAndSync}，它同时负责方块实体标脏、
 * 手持/穿戴形态的数据组件同步，自行调用 {@code ItemStack#set} 会漏掉客户端同步喵~</p>
 *
 * @author liudongyu
 */
public final class BackpackAmmoHandler extends ItemStackHandler {
	/** 弹药槽数量喵~ */
	public static final int SLOTS = 9;

	private final BackpackWrapper wrapper;

	/**
	 * 构造弹药槽处理器喵~
	 *
	 * @param wrapper 背包状态喵~
	 */
	public BackpackAmmoHandler(BackpackWrapper wrapper) {
		super(SLOTS);
		this.wrapper = wrapper;
		List<ItemStack> stored = this.readData().ammoInventory();
		for(int i = 0; i < SLOTS; i++) {
			this.stacks.set(i, i < stored.size() ? stored.get(i).copy() : ItemStack.EMPTY);
		}
	}

	/**
	 * 判断该背包是否已升级为战术背包喵~
	 *
	 * @param wrapper 背包状态喵~
	 * @return 是否可存放弹药喵~
	 */
	public static boolean canStoreAmmo(BackpackWrapper wrapper) {
		return wrapper.getBackpackStack().getOrDefault(
				MISCTWFDataComponentTypes.TRAVELERS_BACKPACK_TAC_DATA.get(), TravelersBackpackTacData.EMPTY
		).upgradedToTac();
	}

	@Override
	protected void onContentsChanged(int slot) {
		TravelersBackpackTacData data = this.readData();
		// NonNullList.withSize 已经占好 9 个位置，只能用 set 覆盖，用 add 会变成 18 个元素喵~
		NonNullList<ItemStack> ammo = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
		for(int i = 0; i < SLOTS; i++) {
			ammo.set(i, this.getStackInSlot(i).copy());
		}
		this.wrapper.setDataAndSync(
				MISCTWFDataComponentTypes.TRAVELERS_BACKPACK_TAC_DATA.get(),
				new TravelersBackpackTacData(data.upgradedToTac(), ammo)
		);
	}

	private TravelersBackpackTacData readData() {
		return this.wrapper.getBackpackStack().getOrDefault(
				MISCTWFDataComponentTypes.TRAVELERS_BACKPACK_TAC_DATA.get(), TravelersBackpackTacData.EMPTY
		);
	}
}
