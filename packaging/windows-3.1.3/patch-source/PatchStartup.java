import java.nio.file.*;
import jdk.internal.org.objectweb.asm.*;
import jdk.internal.org.objectweb.asm.tree.*;

public class PatchStartup implements Opcodes {
  public static void main(String[] args) throws Exception {
    ClassReader reader = new ClassReader(Files.readAllBytes(Path.of(args[0])));
    ClassNode cls = new ClassNode(); reader.accept(cls, ClassReader.EXPAND_FRAMES);
    int patched = 0;
    for (MethodNode m : cls.methods) {
      if (!m.name.equals("lambda$main$42") || !m.desc.equals("(Ljava/nio/file/Path;Z)V")) continue;
      for (AbstractInsnNode n : m.instructions.toArray()) {
        if (!(n instanceof MethodInsnNode call) || !call.owner.equals("daftar/Notebooks") || !call.name.equals("list")) continue;
        AbstractInsnNode store = n.getNext();
        if (!(store instanceof VarInsnNode v) || v.getOpcode()!=ASTORE || v.var!=5) throw new IllegalStateException("unexpected list assignment");
        LabelNode resume = new LabelNode();
        InsnList i = new InsnList();
        i.add(new VarInsnNode(ILOAD,1)); i.add(new JumpInsnNode(IFNE,resume));
        i.add(new VarInsnNode(ALOAD,5)); i.add(new MethodInsnNode(INVOKEINTERFACE,"java/util/List","isEmpty","()Z",true));
        i.add(new JumpInsnNode(IFEQ,resume));
        i.add(new VarInsnNode(ALOAD,4)); i.add(new VarInsnNode(ALOAD,3)); i.add(new VarInsnNode(ALOAD,2));
        i.add(new MethodInsnNode(INVOKESTATIC,"daftar/EmptyHome","showHome","(Ldaftar/Notebooks;Ldaftar/PinStore;Ldaftar/SingleInstance;)V",false));
        i.add(new InsnNode(RETURN)); i.add(resume);
        m.instructions.insert(store,i); patched++; break;
      }
    }
    if(patched!=1) throw new IllegalStateException("Expected exactly one startup patch");
    ClassWriter writer = new ClassWriter(reader,ClassWriter.COMPUTE_FRAMES|ClassWriter.COMPUTE_MAXS) { @Override protected ClassLoader getClassLoader() { return PatchStartup.class.getClassLoader(); } };
    cls.accept(writer); Files.write(Path.of(args[1]),writer.toByteArray());
  }
}
