import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipFile;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Add the Fabric loader check and guard calls made by the legacy bootstrap. */
public final class PatchFabricSettings implements Opcodes {
    public static void main(String[] args) throws Exception {
        Path baseline = Path.of(args[0]);
        Path overlay = Path.of(args[1]);
        writeCapabilityBridge(baseline, overlay);
        writeOptionalItem(baseline, overlay);
    }

    private static void writeCapabilityBridge(Path baseline, Path output) throws Exception {
        String path = "com/cobbleserverutils/ServerUtils.class";
        var node = new ClassNode();
        try (var jar = new ZipFile(baseline.toFile())) {
            new ClassReader(jar.getInputStream(jar.getEntry(path))).accept(node, 0);
        }
        var method = new MethodNode(ACC_PUBLIC | ACC_STATIC, "hasCobblemon", "()Z", null, null);
        method.instructions.add(new MethodInsnNode(INVOKESTATIC, "net/fabricmc/loader/api/FabricLoader",
                "getInstance", "()Lnet/fabricmc/loader/api/FabricLoader;", true));
        method.instructions.add(new LdcInsnNode("cobblemon"));
        method.instructions.add(new MethodInsnNode(INVOKEINTERFACE, "net/fabricmc/loader/api/FabricLoader",
                "isModLoaded", "(Ljava/lang/String;)Z", true));
        method.instructions.add(new InsnNode(IRETURN));
        node.methods.add(method);
        int guarded = 0;
        for (var candidate : node.methods) {
            for (var instruction : candidate.instructions.toArray()) {
                if (instruction instanceof FieldInsnNode field && field.getOpcode() == GETSTATIC
                        && (field.owner.equals("com/cobbleserverutils/GachaPools")
                            || field.owner.equals("com/cobbleserverutils/TrainerDropHandler"))
                        && field.name.equals("INSTANCE")
                        && field.getNext() instanceof MethodInsnNode call && call.desc.equals("()V")) {
                    guard(candidate, field, call);
                    guarded++;
                }
            }
        }
        if (guarded != 3) throw new IllegalStateException("Unexpected Fabric Cobblemon startup calls");
        write(node, output.resolve(path));
    }

    private static void writeOptionalItem(Path baseline, Path overlay) throws Exception {
        String path = "com/cobbleserverutils/ModItems.class";
        String vial = "com/cobbleserverutils/PokeVialItem";
        String item = "net/minecraft/class_1792";
        String properties = "Lnet/minecraft/class_1792$class_1793;";
        String factory = "(" + properties + ")L" + item + ";";
        var node = new ClassNode();
        try (var jar = new ZipFile(baseline.toFile())) {
            new ClassReader(jar.getInputStream(jar.getEntry(path))).accept(node, 0);
        }
        int allocations = 0;
        int calls = 0;
        for (var method : node.methods) {
            for (var instruction : method.instructions.toArray()) {
                if (instruction instanceof TypeInsnNode allocation && allocation.getOpcode() == NEW && allocation.desc.equals(vial)) {
                    var dup = allocation.getNext();
                    if (dup.getOpcode() != DUP) throw new IllegalStateException("Unexpected Poké Vial allocation");
                    method.instructions.remove(dup);
                    method.instructions.remove(allocation);
                    allocations++;
                }
                if (instruction instanceof MethodInsnNode call && call.owner.equals(vial) && call.name.equals("<init>")) {
                    method.instructions.set(call, new MethodInsnNode(INVOKESTATIC, node.name, "createOptionalVial", factory, false));
                    calls++;
                }
            }
        }
        if (allocations != 1 || calls != 1) throw new IllegalStateException("Unexpected Poké Vial registration");
        var method = new MethodNode(ACC_PRIVATE | ACC_STATIC, "createOptionalVial", factory, null, null);
        var fallback = new LabelNode();
        method.instructions.add(new MethodInsnNode(INVOKESTATIC, "com/cobbleserverutils/ServerUtils", "hasCobblemon", "()Z", false));
        method.instructions.add(new JumpInsnNode(IFEQ, fallback));
        appendNewItem(method, vial, properties);
        method.instructions.add(fallback);
        method.instructions.add(new FrameNode(F_SAME, 0, null, 0, null));
        appendNewItem(method, item, properties);
        node.methods.add(method);
        write(node, overlay.resolve(path));
    }

    private static void appendNewItem(MethodNode method, String type, String properties) {
        method.instructions.add(new TypeInsnNode(NEW, type));
        method.instructions.add(new InsnNode(DUP));
        method.instructions.add(new VarInsnNode(ALOAD, 0));
        method.instructions.add(new MethodInsnNode(INVOKESPECIAL, type, "<init>", "(" + properties + ")V", false));
        method.instructions.add(new InsnNode(ARETURN));
    }

    private static void guard(MethodNode method, AbstractInsnNode start, AbstractInsnNode end) {
        var skip = new LabelNode();
        var check = new InsnList();
        check.add(new MethodInsnNode(INVOKESTATIC, "com/cobbleserverutils/ServerUtils", "hasCobblemon", "()Z", false));
        check.add(new JumpInsnNode(IFEQ, skip));
        method.instructions.insertBefore(start, check);
        var label = new InsnList();
        label.add(skip);
        boolean existingFrame = false;
        for (var next = end.getNext(); next != null && next.getOpcode() < 0; next = next.getNext()) {
            if (next instanceof FrameNode) existingFrame = true;
        }
        if (!existingFrame) label.add(new FrameNode(F_SAME,0,null,0,null));
        method.instructions.insert(end, label);
    }

    private static void write(ClassNode node, Path output) throws Exception {
        var writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        Files.createDirectories(output.getParent());
        Files.write(output, writer.toByteArray());
    }

}
