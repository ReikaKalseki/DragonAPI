package Reika.DragonAPI.ModInteract.Bees;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.item.ItemStack;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import Reika.DragonAPI.Libraries.Rendering.ReikaColorAPI;
import Reika.DragonAPI.ModInteract.Bees.TreeSpecies.NoLocaleDescriptionFruit;

import forestry.api.arboriculture.EnumFruitFamily;
import forestry.api.arboriculture.IFruitProvider;
import forestry.api.arboriculture.ITreeGenome;
import forestry.api.genetics.IFruitFamily;

public abstract class BasicFruit implements IFruitProvider, NoLocaleDescriptionFruit {

	private final IFruitFamily family;
	public final int baseColor;
	public final String description;

	protected BasicFruit(String id, String name, String scientific, int c) {
		this(id, name, scientific, c, null);
	}

	protected BasicFruit(String id, String name, String scientific, int c, EnumFruitFamily defaultFamily) {
		baseColor = c;
		description = name;
		family = defaultFamily != null ? defaultFamily : new IFruitFamily() {

			@Override
			public String getUID() {
				return id;
			}

			@Override
			public String getName() {
				return name;
			}

			@Override
			public String getScientific() {
				return scientific;
			}

			@Override
			public String getDescription() {
				return name;
			}
		};
	}

	@Override
	public final IFruitFamily getFamily() {
		return family;
	}

	@Override
	public final int getColour(ITreeGenome genome, IBlockAccess world, int x, int y, int z, int ripeningTime) {
		float f = ripeningTime/(float)this.getRipeningPeriod();
		if (f <= 0.5)
			return 0xffffff;
		else if (f >= 1)
			return baseColor;
		return ReikaColorAPI.mixColors(baseColor, 0xffffff, (f-0.5F)/0.5F);
	}

	@Override
	public final boolean markAsFruitLeaf(ITreeGenome genome, World world, int x, int y, int z) {
		return genome != null && world != null && world.rand.nextFloat() < genome.getYield();
	}

	@Override
	public final ItemStack[] getFruits(ITreeGenome genome, World world, int x, int y, int z, int ripeningTime) {
		float f = ripeningTime/(float)this.getRipeningPeriod();
		if (world.rand.nextFloat() < 0.2*genome.getYield())
			return f < 0.75 ? new ItemStack[0] : this.getSpecialty();
		else
			return f < 0.95 ? new ItemStack[0] : this.getProducts();
	}

	/** This is in fact a locale key, and is automatically prepended with "for." */
	@Override
	public final String getDescription() {
		return this.getDirectDescription();
	}

	@Override
	public final String getDirectDescription() {
		return description;
	}

	@Override
	public short getIconIndex(ITreeGenome genome, IBlockAccess world, int x, int y, int z, int ripeningTime, boolean fancy) {
		return 1000;
	}

	@Override
	public boolean requiresFruitBlocks() {
		return false;
	}

	@Override
	public boolean trySpawnFruitBlock(ITreeGenome genome, World world, int x, int y, int z) {
		return false;
	}

	@Override
	public void registerIcons(IIconRegister register) {

	}

}
