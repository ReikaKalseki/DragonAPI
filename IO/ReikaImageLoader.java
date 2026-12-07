/*******************************************************************************
 * @author Reika Kalseki
 *
 * Copyright 2017
 *
 * All rights reserved.
 * Distribution of the software in any form is only allowed with
 * explicit, prior permission from the owner.
 ******************************************************************************/
package Reika.DragonAPI.IO;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.image.BufferedImage;
import java.awt.image.RasterFormatException;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;

import javax.imageio.ImageIO;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.resources.AbstractResourcePack;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;

import Reika.DragonAPI.DragonAPICore;
import Reika.DragonAPI.DragonOptions;
import Reika.DragonAPI.Libraries.IO.ReikaTextureHelper;
import Reika.DragonAPI.Libraries.Rendering.ReikaColorAPI;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class ReikaImageLoader {

	private ReikaImageLoader() {throw new RuntimeException("The class "+this.getClass()+" cannot be instantiated!");}

	private static final BufferedImage missingtex = new BufferedImage(64, 64, 2);
	private static final TextureManager eng = Minecraft.getMinecraft().renderEngine;

	public static final ImageEditor rgbToAlpha = new ImageEditor() {
		@Override
		public int getRGB(int raw) {
			return ReikaColorAPI.additiveBlend(raw);
		}
	};

	public static interface ImageEditor {

		public int getRGB(int raw);

	}

	/** Returns a BufferedImage read off the provided filepath.
	 * Args: Root class, filepath */
	public static BufferedImage readImage(Class root, String name, ImageEditor editor) {
		DragonAPICore.log("Pipelining texture from "+root.getCanonicalName()+" to "+name);
		try(InputStream inputfile = root.getResourceAsStream(name)) {
			return readImage(inputfile, name, editor);
		}
		catch (IOException e) {
			DragonAPICore.logError("Default image filepath at "+name+" not found.");
			e.printStackTrace();
			return missingtex;
		}
	}

	public static BufferedImage readImage(ResourceLocation loc) {
		DragonAPICore.log("Pipelining texture from ResourceLocation "+loc);
		try(InputStream inputfile = Minecraft.getMinecraft().getResourceManager().getResource(loc).getInputStream()) {
			return readImage(inputfile, loc.getResourcePath(), null);
		}
		catch (IOException e) {
			DragonAPICore.logError("Default image ResourceLocation at "+loc+" not found.");
			e.printStackTrace();
			return missingtex;
		}
	}

	/** Returns a BufferedImage read off the provided filepath.
	 * Args: File */
	public static BufferedImage readImage(File f, ImageEditor editor) {
		DragonAPICore.log("Pipelining texture from "+f.getAbsolutePath());
		try(FileInputStream inputfile = new FileInputStream(f)) {
			return readImage(inputfile, f.getAbsolutePath(), editor);
		}
		catch (IOException e) {
			DragonAPICore.logError("Default image filepath at "+f.getAbsolutePath()+" not found.");
			e.printStackTrace();
			return missingtex;
		}
	}

	public static BufferedImage readImage(InputStream inputfile, String name, ImageEditor editor) throws IOException {
		if (inputfile == null) {
			DragonAPICore.logError("Image filepath at "+name+" not found. Loading \"MissingTexture\".");
			return missingtex;
		}
		BufferedImage img = ImageIO.read(inputfile);
		if (editor != null) {
			for (int x = 0; x < img.getWidth(); x++) {
				for (int y = 0; y < img.getHeight(); y++) {
					img.setRGB(x, y, editor.getRGB(img.getRGB(x, y)));
				}
			}
		}
		return img;
	}

	public static BufferedImage getImageFromResourcePack(String path, IResourcePack res, ImageEditor editor) {
		if (DragonOptions.LOGLOADING.getState())
			DragonAPICore.log("Loading image at "+path+" from resourcepack "+res.getPackName());
		AbstractResourcePack pack = (AbstractResourcePack)res;
		try(InputStream in = ReikaTextureHelper.getStreamFromTexturePack(path, pack)) {
			if (in == null) {
				if (DragonOptions.LOGLOADING.getState())
					DragonAPICore.logError("Texture pack image at "+path+" not found in "+res.getPackName()+".");
				return null;
			}
			return ImageIO.read(in);
		}
		catch (IOException e) {
			if (DragonOptions.LOGLOADING.getState())
				DragonAPICore.logError("Texture pack image at "+path+" not found in "+res.getPackName()+".");
			//e.printStackTrace();
			return null;
		}
	}

	/** Reads a hard-coded image file. */
	public static BufferedImage readHardPathImage(String path) {
		DragonAPICore.log("Loading image at \n"+path);
		try(InputStream in = new FileInputStream(path)) {
			return ImageIO.read(in);
		}
		catch (IOException e) {
			DragonAPICore.logError("Image filepath at "+path+" not found.");
			e.printStackTrace();
			return missingtex;
		}
	}

	/*
	public static BufferedImage readTexturePackImage(ITexturePack ip, String name) throws IOException
	{
		InputStream inputfile;
		inputfile = ip.getResourceAsStream(name);

		if (inputfile == null) {
			throw new IOException("IOException on loading texture pack image variant for texturepack "+ip.getTexturePackID()+". Loading default textures.");
		}
		return ImageIO.read(inputfile);
	}*/

	public static boolean imageFileExists(Class root, String name) {
		try(InputStream inputfile = root.getResourceAsStream(name)) {
			if (inputfile == null) {
				return false;
			}
			BufferedImage bufferedimage = ImageIO.read(inputfile);
			return true;
		}
		catch (IOException e) {
			return false;
		}
	}

	public static BufferedImage getMissingTex() {
		return missingtex;
	}

	static {
		Graphics graphics = missingtex.getGraphics();
		graphics.setColor(new Color(0x2F0044));
		graphics.fillRect(0, 0, 64, 64);
		graphics.setColor(new Color(0x7F6A00));
		int i = 10;
		int j = 0;
		while (i < 64) {
			String s = j++ % 2 == 0 ? "missing" : "texture";
			graphics.drawString(s, 1, i);
			i += graphics.getFont().getSize();
			if (j % 2 == 0)
				i += 5;
		}
		graphics.dispose();
	}

	public static void unstitchIconsFromSheet(IIcon[] icons, IIconRegister ico, String name, int numIcons)
	{
		IIcon[] icos = unstitchIcons(ico, name, numIcons);
		System.arraycopy(icos, 0, icons, 0, icos.length);
	}

	public static void unstitchIconsFromSheet(IIcon[][] icons, IIconRegister ico, String name, int cols, int rows)
	{
		IIcon[][] icos = unstitchIcons(ico, name, rows, cols);
		for (int i = 0; i < icos.length; i++) {
			for (int k = 0; k < icos[i].length; k++) {
				icons[i][k] = icos[i][k];
			}
		}
	}

	private static IIcon[] unstitchIcons(IIconRegister ico, String name, int numIcons)
	{
		TextureMap textureMap = (TextureMap)ico;
		IIcon[] icons = new IIcon[numIcons];
		for (int i = 0; i < numIcons; i++) {
			String texName = name + "." + i;
			IconSheet texture = new IconSheet(texName, i, numIcons, 1);
			textureMap.setTextureEntry(texName, texture);
			icons[i] = texture;
		}
		return icons;
	}

	private static IIcon[][] unstitchIcons(IIconRegister ico, String name, int columns, int rows) {
		TextureMap textureMap = (TextureMap)ico;
		IIcon[][] icons = new IIcon[columns][rows];
		for (int i = 0; i < columns; i++) {
			for (int k = 0; k < rows; k++) {
				int n = i*rows+k;
				String texName = name + "." + n;
				IconSheet texture = new IconSheet(texName, n, columns, rows);
				textureMap.setTextureEntry(texName, texture);
				icons[i][k] = texture;
			}
		}
		return icons;
	}

	private static class IconSheet extends TextureAtlasSprite {

		private int rowCount;
		private int colCount;
		public final int index;

		protected IconSheet(String tex, int index, int cols, int rows) {
			super(tex);
			rowCount = rows;
			colCount = cols;
			this.index = index;
		}

		@Override
		public boolean load(IResourceManager manager, ResourceLocation location) {
			String fileName = location.getResourcePath().replace("." + index, "");
			BufferedImage image;
			try {
				IResource res = manager.getResource(new ResourceLocation(location.getResourceDomain(), fileName));
				try(InputStream in = res.getInputStream()) {
					image = ImageIO.read(in);
				}
				catch (IOException ex) {
					DragonAPICore.logError("Failed to load sub-texture from "+fileName+": "+ex.getLocalizedMessage());
					return true;
				}
			}
			catch (IOException ex) {
				DragonAPICore.logError("Failed to parse sub-texture from "+fileName+": "+ex.getLocalizedMessage());
				return true;
			}
			int size = image.getHeight() / rowCount;
			int x = index % colCount;
			int y = index / colCount;
			BufferedImage subImage;
			try {
				subImage = image.getSubimage(x*size, y*size, size, size);
			}
			catch (RasterFormatException e) {
				DragonAPICore.logError("Failed to load sub-texture from "+fileName+" - "+image.getWidth()+"x"+image.getHeight()+": "+e.getLocalizedMessage());
				throw e;
			}
			height = subImage.getHeight();
			width = subImage.getWidth();
			int[] imageData = new int[height*width];
			subImage.getRGB(0, 0, width, height, imageData, 0, height);
			framesTextureData.add(imageData);
			return true;
		}

	}

	public static BufferedImage copyImage(BufferedImage buf) {
		BufferedImage ret = new BufferedImage(buf.getWidth(), buf.getHeight(), buf.getType());
		for (int i = 0; i < ret.getWidth(); i++) {
			for (int k = 0; k < ret.getHeight(); k++) {
				ret.setRGB(i, k, buf.getRGB(i, k));
			}
		}
		return ret;
	}
}
