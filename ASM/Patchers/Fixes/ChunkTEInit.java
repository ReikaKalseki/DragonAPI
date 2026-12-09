package Reika.DragonAPI.ASM.Patchers.Fixes;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import net.minecraftforge.classloading.FMLForgePlugin;

import Reika.DragonAPI.ASM.Patchers.Patcher;
import Reika.DragonAPI.Libraries.Java.ReikaASMHelper;


public class ChunkTEInit extends Patcher {

	public ChunkTEInit() {
		super("net.minecraft.world.chunk.Chunk", "apx");
	}

	@Override
	protected void apply(ClassNode cn) {
		this.patch(cn, ReikaASMHelper.getMethodByName(cn, "<init>", "(Lnet/minecraft/world/World;[Lnet/minecraft/block/Block;II)V"), "func_150818_a", "initChunkBlockContent");
		this.patch(cn, ReikaASMHelper.getMethodByName(cn, "<init>", "(Lnet/minecraft/world/World;[Lnet/minecraft/block/Block;[BII)V"), FMLForgePlugin.RUNTIME_DEOBF ? "func_76654_b" : "setExtBlockMetadata", "initChunkBlockMeta");
	}

	private void patch(ClassNode cn, MethodNode m, String targetName, String newName) {
		MethodInsnNode min = ReikaASMHelper.getFirstMethodCallByName(cn, m, targetName);
		min.setOpcode(Opcodes.INVOKESTATIC);
		min.owner = "Reika/DragonAPI/ASM/ASMCalls";
		min.name = newName;
		ReikaASMHelper.addLeadingArgument(min, "Lnet/minecraft/world/chunk/storage/ExtendedBlockStorage;");
		ReikaASMHelper.addTrailingArgument(min, "Lnet/minecraft/world/chunk/Chunk;");
		m.instructions.insertBefore(min, new VarInsnNode(Opcodes.ALOAD, 0));
	}

}
