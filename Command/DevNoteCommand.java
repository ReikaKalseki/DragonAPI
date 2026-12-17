package Reika.DragonAPI.Command;

import java.util.Locale;

import com.google.common.base.Strings;

import net.minecraft.command.ICommandSender;
import net.minecraft.util.EnumChatFormatting;

import Reika.DragonAPI.DragonAPIInit;
import Reika.DragonAPI.Libraries.IO.ReikaChatHelper;

public class DevNoteCommand extends DragonCommandBase {

	private static final String KEY = "<format=";

	@Override
	public void processCommand(ICommandSender ics, String[] args) {
		if (!Strings.isNullOrEmpty(DragonAPIInit.DEVELOPER_NOTE)) {
			String s = DragonAPIInit.DEVELOPER_NOTE;
			int idx = s.indexOf(KEY);
			while (idx >= 0) {
				int idx2 = s.indexOf("</format>", idx);
				int idx1 = s.indexOf('>', idx);
				String tag = s.substring(idx+KEY.length(), idx1);
				s = s.replaceFirst(KEY+tag+">", EnumChatFormatting.valueOf(tag.toUpperCase(Locale.ENGLISH)).toString());
				s = s.replaceFirst("</format>", EnumChatFormatting.RESET.toString());
				idx = s.indexOf(KEY);
			}
			ReikaChatHelper.sendChatToPlayer(this.getCommandSenderAsPlayer(ics), s);
		}
	}

	@Override
	public String getCommandString() {
		return "showDevNote";
	}

	@Override
	protected boolean isAdminOnly() {
		return false;
	}

}
