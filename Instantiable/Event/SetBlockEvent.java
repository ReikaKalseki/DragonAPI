/*******************************************************************************
 * @author Reika Kalseki
 *
 * Copyright 2017
 *
 * All rights reserved.
 * Distribution of the software in any form is only allowed with
 * explicit, prior permission from the owner.
 ******************************************************************************/
package Reika.DragonAPI.Instantiable.Event;

import java.util.Arrays;

import net.minecraft.block.Block;
import net.minecraft.world.chunk.Chunk;

import Reika.DragonAPI.Interfaces.Callbacks.EventWatchers;
import Reika.DragonAPI.Interfaces.Callbacks.EventWatchers.EventWatcher;
import Reika.DragonAPI.Libraries.Java.ReikaArrayHelper;

/** Fired both before, and when a setBlock propagates and succeeds inside a chunk. This is fired both client and server side.
 * This is called hundreds of thousands of times all over the codebase, dozens of times a tick, so you need to be efficient. */
public abstract class SetBlockEvent {

	/** You can toggle this off briefly to bypass the events if you are doing a lot of block sets (eg large scale worldgen) and you do not care
	 * about other interceptions failing. ENSURE IT IS BACK ON AFTERWARDS. */
	public static boolean eventEnabledPre = true;

	/** You can toggle this off briefly to bypass the events if you are doing a lot of block sets (eg large scale worldgen) and you do not care
	 * about other interceptions failing. ENSURE IT IS BACK ON AFTERWARDS. */
	public static boolean eventEnabledPost = true;

	private static BlockSetWatcherPre[] listenersPre = null;
	private static BlockSetWatcherPost[] listenersPost = null;

	public static void addListener(BlockSetWatcher l) {
		if (l instanceof BlockSetWatcherPre) {
			listenersPre = ReikaArrayHelper.addToFastArray(listenersPre, (BlockSetWatcherPre)l, BlockSetWatcherPre.class);
			Arrays.sort(listenersPre, EventWatchers.comparator);
		}
		if (l instanceof BlockSetWatcherPost) {
			listenersPost = ReikaArrayHelper.addToFastArray(listenersPost, (BlockSetWatcherPost)l, BlockSetWatcherPost.class);
			Arrays.sort(listenersPost, EventWatchers.comparator);
		}
	}

	public static void firePre(Chunk ch, int x, int y, int z, Block b, int meta) {
		if (eventEnabledPre && listenersPre != null) {
			int wx = ch.xPosition*16+x;
			int wz = ch.zPosition*16+z;
			for (BlockSetWatcherPre l : listenersPre) {
				l.preBlockSet(ch, wx, y, wz, ch.getBlock(x, y, z), b, ch.getBlockMetadata(x, y, z), meta);
			}
		}
	}

	public static void firePreMeta(Chunk ch, int x, int y, int z, int meta) {
		if (eventEnabledPre && listenersPre != null)
			firePre(ch, x, y, z, ch.getBlock(x, y, z), meta);
	}

	public static void firePost(Chunk ch, int x, int y, int z) {
		if (eventEnabledPost && listenersPost != null) {
			Block b = ch.getBlock(x, y, z);
			int meta = ch.getBlockMetadata(x, y, z);
			int wx = ch.xPosition*16+x;
			int wz = ch.zPosition*16+z;
			for (BlockSetWatcherPost l : listenersPost) {
				if (l.postBlockSet(ch, wx, y, wz, b, meta)) {
					b = ch.getBlock(x, y, z);
					meta = ch.getBlockMetadata(x, y, z);
				}
			}
		}
	}

	public static interface BlockSetWatcher extends EventWatcher {

	}

	public static interface BlockSetWatcherPre extends BlockSetWatcher {

		void preBlockSet(Chunk ch, int x, int y, int z, Block bOld, Block bNew, int oldmeta, int newmeta);

	}

	public static interface BlockSetWatcherPost extends BlockSetWatcher {

		/** Return true if you changed the block or metadata */
		boolean postBlockSet(Chunk ch, int x, int y, int z, Block b, int meta);

	}

}
