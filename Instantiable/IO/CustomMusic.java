/*******************************************************************************
 * @author Reika Kalseki
 *
 * Copyright 2017
 *
 * All rights reserved.
 * Distribution of the software in any form is only allowed with
 * explicit, prior permission from the owner.
 ******************************************************************************/
package Reika.DragonAPI.Instantiable.IO;

import java.io.File;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ITickableSound;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;

import Reika.DragonAPI.IO.DirectResourceManager;

public class CustomMusic implements ITickableSound {

	public final float maxVolume;
	public final float pitch;

	public final String path;
	private final ResourceLocation res;

	private boolean repeat = false;
	private boolean donePlaying = false;

	private float currentVolume;
	private float fadeDelta = 0.0F;
	private boolean fadingOut = false;

	private float posX;
	private float posY;
	private float posZ;

	public CustomMusic(File path) {
		this(path.getAbsolutePath());
	}

	public CustomMusic(String path) {
		this(path, 1, 1);
	}

	public CustomMusic(String path, float vol, float p) {
		this.path = path;
		res = DirectResourceManager.getResource(path);
		maxVolume = vol;
		currentVolume = maxVolume;
		pitch = p;
	}

	public CustomMusic setRepeating() {
		repeat = true;
		return this;
	}

	@Override
	public ResourceLocation getPositionedSoundLocation() {
		return res;
	}

	@Override
	public boolean canRepeat() {
		return repeat;
	}

	@Override
	public int getRepeatDelay() {
		return 0;
	}

	@Override
	public float getVolume() {
		return currentVolume;
	}

	@Override
	public float getPitch() {
		return pitch;
	}

	@Override
	public float getXPosF() {
		return posX;
	}

	@Override
	public float getYPosF() {
		return posY;
	}

	@Override
	public float getZPosF() {
		return posZ;
	}

	@Override
	public AttenuationType getAttenuationType() {
		return AttenuationType.NONE;
	}

	public void play(SoundHandler sh, int ticksFade) {
		donePlaying = false;
		fadingOut = false;
		EntityPlayer ep = Minecraft.getMinecraft().thePlayer;
		posX = (float)(ep == null ? 0 : ep.posX);
		posY = (float)(ep == null ? 0 : ep.posY);
		posZ = (float)(ep == null ? 0 : ep.posZ);
		if (ticksFade > 0) {
			currentVolume = 0.001F; // >0 or sound engine will stop it prematurely
			fadingOut = false;
			fadeDelta = maxVolume / ticksFade;
		}
		else {
			currentVolume = maxVolume;
			fadeDelta = 0;
		}
		sh.playSound(this);
	}

	@Override
	public final String toString() {
		return "Music "+path+" = "+this.getClass().getName();
	}

	public void fadeOut(int ticks) {
		if (fadingOut || donePlaying)
			return;
		if (ticks <= 0) {
			currentVolume = 0;
			donePlaying = true;
			return;
		}
		fadingOut = true;
		fadeDelta = -(currentVolume / ticks);
	}

	@Override
	public void update() {
		if (donePlaying)
			return;

		EntityPlayer ep = Minecraft.getMinecraft().thePlayer;
		if (ep != null) {
			posX = (float) ep.posX;
			posY = (float) ep.posY;
			posZ = (float) ep.posZ;
		}

		if (fadeDelta != 0) {
			currentVolume += fadeDelta;

			if (fadingOut && currentVolume <= 0.0001) {
				currentVolume = 0;
				fadeDelta = 0;
				donePlaying = true;
			}
			else if (!fadingOut && currentVolume >= maxVolume) {
				currentVolume = maxVolume;
				fadeDelta = 0.0F;
			}
		}
	}

	@Override
	public boolean isDonePlaying() {
		return donePlaying;
	}

}
