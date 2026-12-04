/*******************************************************************************
 * @author Reika Kalseki
 *
 * Copyright 2017
 *
 * All rights reserved.
 * Distribution of the software in any form is only allowed with
 * explicit, prior permission from the owner.
 ******************************************************************************/
package Reika.DragonAPI.ASM.Patchers.Hooks.Event.Entity.Player;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import net.minecraftforge.classloading.FMLForgePlugin;

import Reika.DragonAPI.ASM.Patchers.Patcher;
import Reika.DragonAPI.Libraries.Java.ReikaASMHelper;

public class PlayerInventoryAddEvent extends Patcher {

	public PlayerInventoryAddEvent() {
		super("net.minecraft.entity.player.InventoryPlayer", "yx");
	}

	@Override
	protected void apply(ClassNode cn) {
		MethodNode m = ReikaASMHelper.getMethodByName(cn, "func_70441_a", "addItemStackToInventory", "(Lnet/minecraft/item/ItemStack;)Z");

		int var = ReikaASMHelper.getNextFreeLocalIndex(m);
		InsnList li = new InsnList();
		LabelNode notNullLabel = new LabelNode();
		LabelNode doneLabel = new LabelNode();

		li.add(new VarInsnNode(Opcodes.ALOAD, 1));
		li.add(new JumpInsnNode(Opcodes.IFNONNULL, notNullLabel));
		li.add(new InsnNode(Opcodes.ICONST_0));
		li.add(new VarInsnNode(Opcodes.ISTORE, var));
		li.add(new JumpInsnNode(Opcodes.GOTO, doneLabel));

		li.add(notNullLabel);
		li.add(new VarInsnNode(Opcodes.ALOAD, 1));
		li.add(new FieldInsnNode(Opcodes.GETFIELD, "net/minecraft/item/ItemStack", FMLForgePlugin.RUNTIME_DEOBF ? "field_77994_a" : "stackSize", "I"));
		li.add(new VarInsnNode(Opcodes.ISTORE, var));

		li.add(doneLabel);
		m.instructions.insert(li);

		li = new InsnList();
		li.add(new VarInsnNode(Opcodes.ALOAD, 0));
		li.add(new VarInsnNode(Opcodes.ALOAD, 1));
		li.add(new VarInsnNode(Opcodes.ILOAD, var));
		li.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "Reika/DragonAPI/Instantiable/Event/PlayerInventoryAddEvent", "compareStackSizeOnReturn", "(ZLnet/minecraft/entity/player/InventoryPlayer;Lnet/minecraft/item/ItemStack;I)Z", false));

		AbstractInsnNode ain = m.instructions.getLast();
		while (ain != null) {
			if (ain.getOpcode() == Opcodes.IRETURN) {
				m.instructions.insertBefore(ain, ReikaASMHelper.copyInsnList(li));
			}
			ain = ain.getPrevious();
		}
	}

	@Override
	public boolean computeFrames() {
		return true;
	}
}
