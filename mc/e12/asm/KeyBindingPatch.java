package dev.guardians.keybindharmony.mc12.asm;

import net.minecraft.launchwrapper.IClassTransformer;
import org.apache.logging.log4j.LogManager;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Adds "if (Hooks.x(...)) return;" to the start of KeyBinding.setKeyBindState, onTick and isActiveAndMatches. */
public final class KeyBindingPatch implements IClassTransformer {
    private static final String HOOKS = "dev/guardians/keybindharmony/mc12/Hooks";

    @Override
    public byte[] transform(String name, String transformedName, byte[] bytes) {
        if (bytes == null || !"net.minecraft.client.settings.KeyBinding".equals(transformedName)) return bytes;
        ClassNode c = new ClassNode();
        new ClassReader(bytes).accept(c, 0);
        int done = 0;
        for (MethodNode m : c.methods) {
            String id = m.name + m.desc;
            if (id.equals("func_74510_a(IZ)V") || id.equals("setKeyBindState(IZ)V")) {
                add(m, "onSet", "(IZ)Z", false, Opcodes.ILOAD, Opcodes.ILOAD);
                done++;
            } else if (id.equals("func_74507_a(I)V") || id.equals("onTick(I)V")) {
                add(m, "onClick", "(I)Z", false, Opcodes.ILOAD);
                done++;
            } else if (id.equals("isActiveAndMatches(I)Z")) {
                add(m, "holdBack", "(Ljava/lang/Object;)Z", true, Opcodes.ALOAD);
                done++;
            }
        }
        if (done != 3) LogManager.getLogger("Keybind Harmony").error("Only {} of 3 key hooks fit, shared keys may not work", done);
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        c.accept(w);
        return w.toByteArray();
    }

    private static void add(MethodNode m, String hook, String desc, boolean returnsFalse, int... loads) {
        InsnList in = new InsnList();
        for (int i = 0; i < loads.length; i++) in.add(new VarInsnNode(loads[i], i));
        in.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, hook, desc, false));
        LabelNode go = new LabelNode();
        in.add(new JumpInsnNode(Opcodes.IFEQ, go));
        if (returnsFalse) in.add(new InsnNode(Opcodes.ICONST_0));
        in.add(new InsnNode(returnsFalse ? Opcodes.IRETURN : Opcodes.RETURN));
        in.add(go);
        in.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
        in.add(new InsnNode(Opcodes.NOP)); // the game's own first frame must not land on the same spot
        m.instructions.insert(in);
    }
}
