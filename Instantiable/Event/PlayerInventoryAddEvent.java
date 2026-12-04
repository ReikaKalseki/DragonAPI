package Reika.DragonAPI.Instantiable.Event;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;

import Reika.DragonAPI.Libraries.Registry.ReikaItemHelper;

public class PlayerInventoryAddEvent extends PlayerEvent {

	private final ItemStack added;

	public PlayerInventoryAddEvent(EntityPlayer player, ItemStack is) {
		super(player);
		added = is;
	}

	public static boolean compareStackSizeOnReturn(boolean ret, InventoryPlayer ii, ItemStack is, int originalSize) {
		if (is == null || originalSize <= 0 || is.getItem() == null || ii.player.worldObj.isRemote)
			return ret;
		int diff = originalSize-is.stackSize;
		MinecraftForge.EVENT_BUS.post(new PlayerInventoryAddEvent(ii.player, ReikaItemHelper.getSizedItemStack(is, diff)));
		return ret;
	}

	public ItemStack getItem() {
		return added.copy();
	}

}
