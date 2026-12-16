/*******************************************************************************
 * @author Reika Kalseki
 *
 * Copyright 2017
 *
 * All rights reserved.
 * Distribution of the software in any form is only allowed with
 * explicit, prior permission from the owner.
 ******************************************************************************/
package Reika.DragonAPI.Auxiliary.Trackers;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.net.URLConnection;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import javax.swing.JOptionPane;

import org.apache.commons.codec.Charsets;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraftforge.common.MinecraftForge;

import Reika.DragonAPI.DragonAPICore;
import Reika.DragonAPI.Auxiliary.PopupWriter;
import Reika.DragonAPI.Base.DragonAPIMod;
import Reika.DragonAPI.IO.ReikaFileReader;
import Reika.DragonAPI.IO.ReikaFileReader.ConnectionErrorHandler;
import Reika.DragonAPI.IO.ReikaFileReader.FileReadException;
import Reika.DragonAPI.IO.ReikaFileReader.FileWriteException;
import Reika.DragonAPI.IO.ReikaFileReader.HashType;
import Reika.DragonAPI.IO.ReikaFileReader.WriteCallback;
import Reika.DragonAPI.Instantiable.Event.Client.ClientLoginEvent;
import Reika.DragonAPI.Libraries.Java.ReikaStringParser;
import Reika.DragonAPI.Libraries.MathSci.ReikaDateHelper;

import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;


public class RemoteAssetLoader {

	public static final RemoteAssetLoader instance = new RemoteAssetLoader();

	private final ArrayList<RemoteAsset> downloadingAssets = new ArrayList();

	private AssetDownloader downloader;
	private Thread downloadThread;

	private final ArrayList<BigWarning> bigWarnings = new ArrayList();

	private RemoteAssetLoader() {
		MinecraftForge.EVENT_BUS.register(this);
	}

	public void registerAssets(RemoteAssetRepository rar) {
		rar.load();
		for (Object o : rar.getAssets().values()) {
			RemoteAsset a = (RemoteAsset)o;
			if (a.requiresDownload)
				downloadingAssets.add(a);
		}
	}

	public void checkAndStartDownloads() {
		if (!downloadingAssets.isEmpty()) {
			DragonAPICore.log("Some remote assets need to be redownloaded:");
			downloader = new AssetDownloader();
			for (RemoteAsset a : downloadingAssets) {
				a.log("Remote Asset '"+a.getDisplayName()+"' for "+a.mod.getDisplayName()+" is either missing or out of date. Redownloading...");
				downloader.totalSize += a.data.size;
			}
			DragonAPICore.log("Projected total download size: "+downloader.totalSize+" bytes in "+downloadingAssets.size()+" files.");
			downloadThread = new Thread(downloader, "Remote Asset Download");
			downloadThread.start();
		}
		else {
			MinecraftForge.EVENT_BUS.post(new RemoteAssetsDownloadCompleteEvent(downloadingAssets, 0));
		}
	}

	public float getDownloadProgress() {
		return downloader != null ? Math.min(1, downloader.getTotalCompletion()) : 1F;
	}

	public float getCurrentFileProgress() {
		return downloader != null ? Math.min(1, downloader.getCurrentFileCompletion()) : 1F;
	}

	public boolean isDownloadComplete() {
		return downloadThread == null || !downloadThread.isAlive() || downloader == null || downloader.isComplete;
	}

	@SubscribeEvent
	public void onClientReceiveWarning(ClientLoginEvent evt) {
		for (BigWarning w : bigWarnings) {
			String sg = w.message+" the file server for remote asset repository '"+w.repository.getDisplayName()+"' may be inaccessible. Check your internet settings, and please notify "+w.repository.mod.getModAuthorName()+" if the server is not accessible.";
			PopupWriter.instance.addMessage(sg);
		}
	}

	private static class AssetDownloader implements Runnable, WriteCallback {

		private long totalSize = 0;
		private long downloaded = 0;

		private RemoteAsset activeAsset;
		private long currentDownload;

		private boolean isComplete = false;

		@Override
		public void run() {
			long time = System.currentTimeMillis();
			DragonAPICore.log("Remote asset download thread starting...");
			for (RemoteAsset a : instance.downloadingAssets) {
				activeAsset = a;
				currentDownload = 0;
				this.tryDownload(a.data, 5);
			}
			long duration = System.currentTimeMillis()-time;
			DragonAPICore.log("All asset downloads complete. Elapsed time: "+ReikaDateHelper.millisToHMSms(duration));
			isComplete = true;
			MinecraftForge.EVENT_BUS.post(new RemoteAssetsDownloadCompleteEvent(instance.downloadingAssets, totalSize));
		}

		public float getTotalCompletion() {
			return (float)downloaded/totalSize;
		}

		public float getCurrentFileCompletion() {
			return (float)currentDownload/activeAsset.data.size;
		}

		private void tryDownload(AssetData dat, int max) {
			for (int i = 0; i < max; i++) {
				try {
					this.download(dat);
					break;
				}
				catch (FileReadException e) {
					boolean end = i == max-1;
					String text = end ? "Skipping file." : "Retrying...";
					/*dat.asset.mod.getModLogger()*/DragonAPICore.logError("Could not read remote asset '"+dat.getDisplayName()+"'. "+text);
					e.printStackTrace();
					if (end) {
						dat.asset.parent.logError(e.getLocalizedMessage(), true);
						break;
					}
				}
				catch (FileWriteException e) {
					/*dat.asset.mod.getModLogger()*/DragonAPICore.logError("Could not save asset '"+dat.getDisplayName()+"'. Skipping file.");
					e.printStackTrace();
					break;
				}
				catch (IOException e) {
					/*dat.asset.mod.getModLogger()*/DragonAPICore.logError("Could not download remote asset '"+dat.getDisplayName()+"'. Skipping file.");
					e.printStackTrace();
					break;
				}
			}
		}

		private void download(AssetData dat) throws IOException {
			File f = dat.asset.getLocalPath();
			if (!ReikaFileReader.isFileWithin(f, DragonAPICore.getMinecraftDirectory())) {
				StringBuilder sb = new StringBuilder();
				sb.append("Remote Asset "+dat.asset.getDisplayName()+" attempted to download to "+f.getCanonicalPath()+"!");
				sb.append(" This is not in the MC directory and very likely either malicious or poorly implemented, or the remote server has been compromised!");
				String s = sb.toString();
				dat.asset.parent.logError(s, true);
				return;
				//throw new RuntimeException(s);
			}
			f.getParentFile().mkdirs();
			f.delete();
			f.createNewFile();
			URLConnection c = new URL(dat.path).openConnection();
			c.setRequestProperty("User-Agent", "DragonAPI-RemoteAssetLoader");
			try(InputStream in = c.getInputStream(); OutputStream out = new FileOutputStream(f)) {
				long time = System.currentTimeMillis();
				ReikaFileReader.copyFile(in, out, 4096, this);
				long duration = System.currentTimeMillis()-time;

				String s = "Download of '"+dat.getDisplayName()+"' to '"+dat.asset.getLocalPath()+"' complete. Elapsed time: "+ReikaDateHelper.millisToHMSms(duration);
				/*dat.asset.mod.getModLogger()*/DragonAPICore.log(s);
				DragonAPICore.log("Remote asset downloads now "+String.format("%.2f", Math.min(100, this.getTotalCompletion()*100))+"% complete.");
				dat.asset.downloaded = true;
			}
		}

		@Override
		public void onWrite(byte[] data) {
			downloaded += data.length;
			currentDownload += data.length;
		}

	}

	public static class AssetData {

		protected final RemoteAsset asset;
		protected final String name;
		protected final String path;
		protected final long size;
		protected final String hash;
		protected final HashType hashType;

		public AssetData(RemoteAsset a, String p, String n, HashType ht, String h, long s) {
			asset = a;
			name = n;
			path = p;
			size = s;
			hash = h;
			hashType = ht;
		}

		private String getLocalHash() {
			File f = asset.getLocalPath();
			return f.exists() ? ReikaFileReader.getHash(f, hashType) : "";
		}

		protected boolean match() {
			return this.getLocalHash().equalsIgnoreCase(hash);
		}

		public String getDisplayName() {
			return ReikaStringParser.capFirstChar(name);
		}

	}

	public static abstract class RemoteAssetRepository<T, A extends RemoteAsset<T>> implements ConnectionErrorHandler {

		protected boolean nonAccessible;

		protected final HashMap<String, A> assets = new HashMap();

		public final DragonAPIMod mod;

		protected RemoteAssetRepository(DragonAPIMod mod) {
			this.mod = mod;
		}

		protected abstract void load();

		protected abstract void writeList();

		protected abstract A parseAsset(T line);

		protected final Map<String, A> getAssets() {
			return Collections.unmodifiableMap(assets);
		}

		public final Collection<A> getAvailableResources() {
			return assets.values().stream().filter(a -> a.getLocalPath().exists()).collect(Collectors.toList());
		}

		public abstract String getRepositoryURL();
		public abstract File getLocalStorageFolder();

		@Override
		public final void onServerRedirected() {
			this.logError("Asset Server access redirected!?", true);
		}

		@Override
		public final void onNoInternet() {
			this.logError("Is your internet disconnected?", false);
		}

		@Override
		public final void onServerNotFound() {
			this.logError("Asset Server not found!", true);
		}

		@Override
		public final void onCertificateFailed() {
			this.logError("HTTP Certificate Invalid!", true);
		}

		@Override
		public final void onTimedOut() {
			this.logError("Timed Out", false);
		}

		protected final void logError(String msg, boolean bigWarn) {
			nonAccessible = true;
			/*mod.getModLogger()*/DragonAPICore.logError("Error accessing online asset data file: "+msg);
			if (bigWarn) {
				instance.bigWarnings.add(new BigWarning("Downloading the remote assets failed: "+msg, this));
			}
		}

		public abstract String getDisplayName();

		@Override
		public final String toString() {
			return this.getDisplayName()+": "+assets.size()+"x"+assets;
		}

	}

	public static abstract class FolderAssetRepository extends RemoteAssetRepository<String, RemoteAsset<String>> {

		protected FolderAssetRepository(DragonAPIMod mod) {
			super(mod);
		}

		@Override
		protected final void load() {
			URL url = null;
			try {
				url = URI.create(this.getRepositoryURL()).toURL();
			}
			catch (MalformedURLException e) {
				this.logError("Asset Repository URL invalid", true);
				e.printStackTrace();
				return;
			}
			List<String> li = ReikaFileReader.getFileAsLines(url, 10000, true, this, null);
			if (li == null) {
				if (!nonAccessible)
					this.logError("Could not load asset repository", true);
				return;
			}
			for (String s : li) {
				RemoteAsset<String> a = this.parseAsset(s);
				if (a != null) {
					assets.put(a.filename, a);
					a.data = a.constructData(s);
					a.requiresDownload = !a.data.match();
				}
			}
			this.writeList();
			DragonAPICore.log(assets.size()+" remote assets for "+mod.getDisplayName()+" found at "+this.getDisplayName()+": "+assets);
		}

		@Override
		protected final void writeList() {
			try {
				File f = new File(this.getLocalStorageFolder(), "file_list.dat");
				f.mkdirs();
				f.delete();
				f.createNewFile();
				ArrayList<String> li = new ArrayList();
				li.add("File list for remote asset repository '"+this.getDisplayName()+"'");
				li.add("Downloaded from "+this.getRepositoryURL()+" to "+this.getLocalStorageFolder());
				int n = li.get(li.size()-1).length();
				StringBuilder sb = new StringBuilder();
				for (int i = 0; i < n; i++) {
					sb.append("=");
				}
				li.add(sb.toString());
				for (RemoteAsset a : assets.values()) {
					li.add(a.getDisplayName()+" -> "+a.getLocalPath()+" {Size="+a.data.size+" B,  Hash="+a.data.hash+"}");
				}
				ReikaFileReader.writeLinesToFile(f, li, true, Charsets.UTF_8);
				DragonAPICore.log("Writing file list for remote asset repository '"+this.getDisplayName()+"' to disk.");
			}
			catch (IOException e) {
				DragonAPICore.logError("Remote asset repository '"+this.getDisplayName()+"' could not save its file list to disk.");
				e.printStackTrace();
			}
		}

		@Override
		protected abstract RemoteAsset parseAsset(String line);

	}

	public static class GithubReleaseAsset extends RemoteAsset<JsonObject> {

		private final Function<String, String> displayName;

		protected GithubReleaseAsset(DragonAPIMod mod, GithubReleaseAssetRepository rar, String n, String ext, Function<String, String> d) {
			super(mod, rar, n, ext);
			displayName = d;
		}

		@Override
		protected final AssetData constructData(JsonObject line) {
			String url = line.get("browser_download_url").getAsString();
			long size = line.get("size").getAsLong();
			JsonElement d = line.get("digest");
			String sha = (d != null && !d.isJsonNull()) ? d.getAsString().replace("sha256:", "") : "";
			return new AssetData(this, url, filename, HashType.SHA256, sha, size);
		}

		@Override
		public String getDisplayName() {
			return filename;
		}

	}

	public static abstract class GithubReleaseAssetRepository<A extends GithubReleaseAsset> extends RemoteAssetRepository<JsonObject, A> {

		private final Function<String, String> displayName;

		protected GithubReleaseAssetRepository(DragonAPIMod mod, Function<String, String> d) {
			super(mod);
			displayName = d;
		}

		@Override
		protected final void load() {
			int downloads = 0;
			try {
				URLConnection c = new URL(this.getRepositoryURL()).openConnection();
				c.setRequestProperty("User-Agent", "DragonAPI-RemoteAssetLoader");
				c.setRequestProperty("Accept", "application/vnd.github+json");
				try (InputStream in = c.getInputStream(); InputStreamReader r = new InputStreamReader(in, Charsets.UTF_8)) {
					JsonObject root = new JsonParser().parse(r).getAsJsonObject();
					for (JsonElement el : root.getAsJsonArray("assets")) {
						JsonObject obj = el.getAsJsonObject();
						A a = this.parseAsset(obj);
						if (a != null) {
							assets.put(a.filename, a);
							a.data = a.constructData(obj);
							a.requiresDownload = !a.data.match();
							if (a.requiresDownload)
								downloads++;
						}
					}
					this.postLoadAssets(root);
				}
			}
			catch (MalformedURLException e) {
				this.logError("Asset Repository URL invalid", true);
				e.printStackTrace();
				return;
			}
			catch (Exception e) {
				if (!nonAccessible)
					this.logError("Could not load asset repository: "+e.toString(), true);
				e.printStackTrace();
				return;
			}

			DragonAPICore.log(String.format("%d remote assets (%d requiring download) for %s found at %s: %s", assets.size(), downloads, mod.getDisplayName(), this.getDisplayName(), assets.toString()));
		}

		protected void postLoadAssets(JsonObject root) {

		}

		@Override
		protected final void writeList() {
			//NOOP
		}

	}

	public static abstract class RemoteAsset<T> {

		public final DragonAPIMod mod;
		public final RemoteAssetRepository parent;

		public final String filename;
		public final String extension;

		protected boolean requiresDownload;
		protected AssetData data;
		protected boolean downloaded;

		protected RemoteAsset(DragonAPIMod mod, RemoteAssetRepository rar, String n, String ext) {
			this.mod = mod;
			parent = rar;
			filename = n;
			extension = ext;
		}

		public abstract String getDisplayName();

		public final File getLocalPath() {
			return new File(parent.getLocalStorageFolder(), filename+"."+extension);
		}

		@Override
		public final String toString() {
			return this.getDisplayName();
		}

		protected final void log(String s) {
			/*mod.getModLogger()*/DragonAPICore.log(s);
		}

		protected abstract AssetData constructData(T line);

		public final boolean downloadedSuccessfully() {
			return downloaded;
		}

		public final boolean available() {
			return !requiresDownload || this.downloadedSuccessfully();
		}

	}

	private static class BigWarning {

		private final String message;
		private final RemoteAssetRepository repository;

		private BigWarning(String msg, RemoteAssetRepository rar) {
			message = msg;
			repository = rar;
		}

	}

	public static class RemoteAssetsDownloadCompleteEvent extends Event {

		/** If empty, this event is fired much earlier and all files were already present. */
		public final Collection<RemoteAsset> downloadQueue;
		public final long totalSize;

		private RemoteAssetsDownloadCompleteEvent(ArrayList<RemoteAsset> li, long size) {
			downloadQueue = Collections.unmodifiableCollection(li);
			totalSize = size;
		}

	}

	public static class DownloadDisplayWindow extends JOptionPane {

		private DownloadDisplayWindow() {
			//super(message, INFORMATION_MESSAGE, DEFAULT_OPTION, null, null, null);
		}

	}

}
