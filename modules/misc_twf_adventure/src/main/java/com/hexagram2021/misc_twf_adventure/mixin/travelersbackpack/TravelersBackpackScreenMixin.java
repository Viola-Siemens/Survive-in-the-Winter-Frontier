package com.hexagram2021.misc_twf_adventure.mixin.travelersbackpack;

import com.hexagram2021.misc_twf_adventure.client.screen.TacButton;
import com.tiviacz.travelersbackpack.TravelersBackpack;
import com.tiviacz.travelersbackpack.client.screens.BackpackScreen;
import com.tiviacz.travelersbackpack.client.screens.buttons.IButton;
import com.tiviacz.travelersbackpack.common.BackpackAbilities;
import com.tiviacz.travelersbackpack.config.TravelersBackpackConfig;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * 在旅行背包界面初始化按钮时追加 TAC 弹药槽按钮喵~
 *
 * @author liudongyu
 */
@Mixin(BackpackScreen.class)
public class TravelersBackpackScreenMixin {
	@Shadow(remap = false)
	public List<IButton> buttons;

	@Inject(method = "initButtons", at = @At(value = "TAIL"), remap = false)
	private void misc_twf$addTACButton(CallbackInfo ci) {
		BackpackScreen self = (BackpackScreen) (Object) this;
		this.buttons.add(new TacButton(self, misc_twf$getXOffset(self.getWrapper().getScreenID(), self.getWrapper().getBackpackStack())));
	}

	@Unique
	private static int misc_twf$getXOffset(int screenId, ItemStack backpackStack) {
		int xOffset = 0;
		switch (screenId) {
			case 2 -> {
				if(!TravelersBackpack.enableIntegration()) {
					xOffset += 12;
				}
				if(TravelersBackpackConfig.SERVER.backpackSettings.quickSleepingBag.get()) {
					xOffset += 12;
				}
				if(BackpackAbilities.isOnList(BackpackAbilities.ITEM_ABILITIES_LIST, backpackStack)) {
					xOffset += 12;
				}
			}
			case 3 -> {
				xOffset = 12;
				if(BackpackAbilities.isOnList(BackpackAbilities.BLOCK_ABILITIES_LIST, backpackStack)) {
					xOffset += 12;
				}
			}
		}
		return xOffset;
	}
}