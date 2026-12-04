package Reika.DragonAPI.Instantiable.Event.Client;

import java.util.Arrays;

import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import Reika.DragonAPI.Interfaces.Callbacks.EventWatchers;
import Reika.DragonAPI.Interfaces.Callbacks.EventWatchers.EventWatcher;
import Reika.DragonAPI.Libraries.Java.ReikaArrayHelper;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class LightVisualBrightnessEvent {

	private static LightBrightnessWatcher[] listenersLighting = null;
	private static BlockVisualBrightnessWatcher[] listenersBrightness = null;

	public static void addListener(BlockLightingWatcher l) {
		if (l instanceof LightBrightnessWatcher) {
			listenersLighting = ReikaArrayHelper.addToFastArray(listenersLighting, (LightBrightnessWatcher)l, LightBrightnessWatcher.class);
			Arrays.sort(listenersLighting, EventWatchers.comparator);
		}
		if (l instanceof BlockVisualBrightnessWatcher) {
			listenersBrightness = ReikaArrayHelper.addToFastArray(listenersBrightness, (BlockVisualBrightnessWatcher)l, BlockVisualBrightnessWatcher.class);
			Arrays.sort(listenersBrightness, EventWatchers.comparator);
		}
	}

	public static float fireLighting(World world, int x, int y, int z) {
		int light = world.getBlockLightValue(x, y, z);
		float originalBrightness = world.provider.lightBrightnessTable[light];
		float f = originalBrightness;
		if (listenersLighting != null) {
			for (LightBrightnessWatcher l : listenersLighting) {
				f = l.computeEffectiveLighting(world, x, y, z, light, originalBrightness, f);
			}
		}
		return f;
	}

	public static int fireBrightness(int orig, IBlockAccess world, int x, int y, int z, int sky, int block) {
		int value = orig;
		if (listenersBrightness != null) {
			int packedValue = sky << 20 | block << 4;
			for (BlockVisualBrightnessWatcher l : listenersBrightness) {
				value = l.computeBlockVisualBrightness(world, x, y, z, block, sky, packedValue, orig, value);
			}
		}
		return value;
	}

	public static interface BlockLightingWatcher extends EventWatcher {

	}

	public static interface LightBrightnessWatcher extends BlockLightingWatcher {

		float computeEffectiveLighting(World world, int x, int y, int z, int lightLevel, float originalBrightness, float currentBrightness);

	}

	public static interface BlockVisualBrightnessWatcher extends BlockLightingWatcher {

		int computeBlockVisualBrightness(IBlockAccess world, int x, int y, int z, int blockLight, int skyLight, int packedLight, int originalValue, int currentValue);

	}

}
