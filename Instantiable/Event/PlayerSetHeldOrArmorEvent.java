package Reika.DragonAPI.Instantiable.Event;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;

import cpw.mods.fml.common.eventhandler.Cancelable;

@Cancelable
public class PlayerSetHeldOrArmorEvent extends PlayerEvent {

	private final ItemStack originalNewItem;
	public ItemStack put;
	public final int slot;

	public PlayerSetHeldOrArmorEvent(EntityPlayer player, int slot, ItemStack is) {
		super(player);
		originalNewItem = is;
		put = originalNewItem;
		this.slot = slot;
	}

	public static ItemStack fire(EntityPlayer ep, int slot, ItemStack is) {
		PlayerSetHeldOrArmorEvent evt = new PlayerSetHeldOrArmorEvent(ep, slot, is);
		MinecraftForge.EVENT_BUS.post(evt);
		return evt.isCanceled() ? evt.getCurrentItem() : evt.put;
	}

	public ItemStack getOriginalNewItem() {
		return originalNewItem == null ? null : originalNewItem.copy();
	}

	public ItemStack getCurrentItem() {
		return entityPlayer.getEquipmentInSlot(slot);
	}

}
