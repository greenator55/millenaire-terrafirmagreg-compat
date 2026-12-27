package tfcvillages.mixin;

import java.util.List;
import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Points Millenaire's block and item checks at the translation layer. */
public final class Plugin implements IMixinConfigPlugin {
    private static final String BRIDGE = "tfcvillages/Bridge";
    private static final String STATE = "net/minecraft/world/level/block/state/BlockState", BLOCK = "net/minecraft/world/level/block/Block";
    private static final String ITEM = "net/minecraft/world/item/Item";
    /** Classes that judge terrain by comparing {@code getBlock()} with vanilla blocks. */
    private static final Set<String> TERRAIN = Set.of("org.millenaire.world.TerrainPreparer", "org.millenaire.world.TerraformJobCompiler",
        "org.millenaire.village.path.VillagePathManager", "org.millenaire.village.path.PathBlockPlacer");

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (!mixinClassName.endsWith(".EdgeMixin")) return;
        boolean terrain = TERRAIN.contains(targetClassName);
        for (MethodNode method : targetClass.methods) {
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (insn instanceof MethodInsnNode call && !call.owner.startsWith("tfcvillages/")) {
                    if (call.name.equals("m_60713_") && call.desc.equals("(L" + BLOCK + ";)Z")) {
                        method.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, BRIDGE, "is", "(L" + STATE + ";L" + BLOCK + ";)Z", false));
                    } else if (call.name.equals("m_204336_") && call.desc.equals("(Lnet/minecraft/tags/TagKey;)Z") && call.owner.contains("/block/state/Block")) {
                        method.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, BRIDGE, "isIn", "(L" + STATE + ";Lnet/minecraft/tags/TagKey;)Z", false));
                    } else if (call.name.equals("m_5456_") && call.owner.equals(BLOCK) && call.desc.equals("()L" + ITEM + ";")) {
                        method.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, BRIDGE, "itemOf", "(L" + BLOCK + ";)L" + ITEM + ";", false));
                    } else if (terrain && call.name.equals("m_60734_") && call.desc.equals("()L" + BLOCK + ";")) {
                        method.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, BRIDGE, "blockOf", "(L" + STATE + ";)L" + BLOCK + ";", false));
                    } else if (call.name.equals("m_7731_") && call.desc.equals("(Lnet/minecraft/core/BlockPos;L" + STATE + ";I)Z")) {
                        method.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, BRIDGE, "setBlock",
                            "(Lnet/minecraft/world/level/LevelWriter;Lnet/minecraft/core/BlockPos;L" + STATE + ";I)Z", false));
                    }
                } else if (insn instanceof FieldInsnNode field && field.getOpcode() == Opcodes.GETSTATIC && field.owner.equals("net/minecraft/world/item/Items")) {
                    method.instructions.insert(field, new MethodInsnNode(Opcodes.INVOKESTATIC, BRIDGE, "item", "(L" + ITEM + ";)L" + ITEM + ";", false));
                }
            }
        }
    }
}
