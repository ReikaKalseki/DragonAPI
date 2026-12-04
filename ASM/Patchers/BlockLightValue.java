package Reika.DragonAPI.ASM.Patchers;

import java.lang.reflect.Modifier;

import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodNode;

import Reika.DragonAPI.Libraries.Java.ReikaASMHelper;

public abstract class BlockLightValue extends Patcher {

	public BlockLightValue(String name) {
		this(name, name);
	}

	public BlockLightValue(String deobf, String obf) {
		super(deobf, obf);
	}

	protected final void patchBlockLight(ClassNode cn, InsnList toAdd) {
		if (ReikaASMHelper.classContainsMethod(cn, "getLightValue", "(Lnet/minecraft/world/IBlockAccess;III)I")) {
			MethodNode m = ReikaASMHelper.getMethodByName(cn, "getLightValue", "(Lnet/minecraft/world/IBlockAccess;III)I");
			ReikaASMHelper.clearMethodBody(m);
			m.instructions.add(toAdd);
		}
		else {
			ReikaASMHelper.addMethod(cn, toAdd, "getLightValue", "(Lnet/minecraft/world/IBlockAccess;III)I", Modifier.PUBLIC);
		}
	}
}
