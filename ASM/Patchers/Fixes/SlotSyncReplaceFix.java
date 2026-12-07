package Reika.DragonAPI.ASM.Patchers.Fixes;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import net.minecraftforge.classloading.FMLForgePlugin;

import Reika.DragonAPI.ASM.Patchers.Patcher;
import Reika.DragonAPI.Libraries.Java.ReikaASMHelper;


public class SlotSyncReplaceFix extends Patcher {

	public SlotSyncReplaceFix() {
		super("net.minecraft.client.network.NetHandlerPlayClient", "bjb");
	}

	@Override
	protected void apply(ClassNode cn) {
		MethodNode m = ReikaASMHelper.getMethodByName(cn, "func_147266_a", "handleSetSlot", "(Lnet/minecraft/network/play/server/S2FPacketSetSlot;)V");
		String name = FMLForgePlugin.RUNTIME_DEOBF ? "func_75141_a" : "putStackInSlot";
		String sig1 = "(ILnet/minecraft/item/ItemStack;)V";
		String sig2 = ReikaASMHelper.addLeadingArgument(sig1, "Lnet/minecraft/inventory/Container;");
		for (int i = 0; i < m.instructions.size(); i++) {
			AbstractInsnNode ain = m.instructions.get(i);
			if (ain instanceof MethodInsnNode) {
				MethodInsnNode min = (MethodInsnNode)ain;
				if (min.name.equals(name) && min.desc.equals(sig1)) {
					min.setOpcode(Opcodes.INVOKESTATIC);
					min.owner = "Reika/DragonAPI/ASM/ASMCallsClient";
					min.name = "handleSlotSync";
					min.desc = sig2;
					min.itf = false;
				}
			}
		}
	}

}
