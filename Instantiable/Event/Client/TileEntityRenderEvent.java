/*******************************************************************************
 * @author Reika Kalseki
 *
 * Copyright 2017
 *
 * All rights reserved.
 * Distribution of the software in any form is only allowed with
 * explicit, prior permission from the owner.
 ******************************************************************************/
package Reika.DragonAPI.Instantiable.Event.Client;

import java.util.Arrays;

import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;

import Reika.DragonAPI.Interfaces.Callbacks.EventWatchers;
import Reika.DragonAPI.Interfaces.Callbacks.EventWatchers.EventWatcher;
import Reika.DragonAPI.Libraries.Java.ReikaArrayHelper;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public abstract class TileEntityRenderEvent {

	private static TileRenderWatcherPre[] listenersPre = null;
	private static TileRenderWatcherPost[] listenersPost = null;

	public static void addListener(TileRenderWatcher l) {
		if (l instanceof TileRenderWatcherPre) {
			listenersPre = ReikaArrayHelper.addToFastArray(listenersPre, (TileRenderWatcherPre)l, TileRenderWatcherPre.class);
			Arrays.sort(listenersPre, EventWatchers.comparator);
		}
		if (l instanceof TileRenderWatcherPost) {
			listenersPost = ReikaArrayHelper.addToFastArray(listenersPost, (TileRenderWatcherPost)l, TileRenderWatcherPost.class);
			Arrays.sort(listenersPost, EventWatchers.comparator);
		}
	}

	@SideOnly(Side.CLIENT)
	public static void fire(TileEntitySpecialRenderer tesr, TileEntity te, double par2, double par4, double par6, float par8) {
		if (listenersPre != null) {
			for (TileRenderWatcherPre l : listenersPre) {
				if (l.preTileRender(tesr, te, par2, par4, par6, par8)) {
					return;
				}
			}
		}
		tesr.renderTileEntityAt(te, par2, par4, par6, par8);
		if (listenersPost != null) {
			for (TileRenderWatcherPost l : listenersPost) {
				l.postTileRender(tesr, te, par2, par4, par6, par8);
			}
		}
	}

	public static interface TileRenderWatcher extends EventWatcher {

	}

	public static interface TileRenderWatcherPre extends TileRenderWatcher {

		/** Return true to act like an event cancel */
		@SideOnly(Side.CLIENT)
		boolean preTileRender(TileEntitySpecialRenderer tesr, TileEntity te, double par2, double par4, double par6, float par8);

	}

	public static interface TileRenderWatcherPost extends TileRenderWatcher {

		@SideOnly(Side.CLIENT)
		void postTileRender(TileEntitySpecialRenderer tesr, TileEntity te, double par2, double par4, double par6, float par8);

	}

}
