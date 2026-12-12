package cn.knowflow.build;

import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.springframework.http.HttpHeaders;

/** 仅构建期执行：处理已核实的二进制API断点，拒绝未识别的HttpHeaders调用。 */
public final class SpringHttpCompatibility {
    private static final String HEADERS = "org/springframework/http/HttpHeaders";
    private static final String OLD_ADD_ALL = "(Lorg/springframework/util/MultiValueMap;)V";
    private static final String SHIM = "cn/knowflow/vendor/http/HttpHeadersCompat";

    public static void main(String[] args) throws IOException {
        if (args.length != 1) throw new IllegalArgumentException("Expected the shaded target JAR");
        Path jar = Path.of(args[0]).toAbsolutePath().normalize();
        if (!jar.getFileName().toString().endsWith(".jar") || !jar.getParent().getFileName().toString().equals("target")) {
            throw new IllegalArgumentException("Only the module target JAR can be transformed");
        }
        Set<String> available = new HashSet<>();
        for (Method method : HttpHeaders.class.getMethods()) available.add(method.getName() + Type.getMethodDescriptor(method));
        for (Constructor<?> constructor : HttpHeaders.class.getConstructors()) available.add("<init>" + Type.getConstructorDescriptor(constructor));
        Set<String> missing = new TreeSet<>();
        int[] transformed = {0};
        Path output = Files.createTempFile(jar.getParent(), "http-compat-", ".jar");
        try {
            try (var input = new ZipInputStream(Files.newInputStream(jar));
                    var result = new ZipOutputStream(Files.newOutputStream(output))) {
                ZipEntry entry;
                while ((entry = input.getNextEntry()) != null) {
                    ZipEntry copy = new ZipEntry(entry.getName());
                    if (entry.getTime() >= 0) copy.setTime(entry.getTime());
                    result.putNextEntry(copy);
                    byte[] bytes = input.readAllBytes();
                    if (!entry.isDirectory() && entry.getName().endsWith(".class")) {
                        ClassReader reader = new ClassReader(bytes);
                        ClassWriter writer = new ClassWriter(0);
                        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
                            @Override public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                                return new MethodVisitor(Opcodes.ASM9, super.visitMethod(access, name, descriptor, signature, exceptions)) {
                                    @Override public void visitMethodInsn(int opcode, String owner, String method, String desc, boolean itf) {
                                        if (owner.equals(HEADERS) && method.equals("addAll") && desc.equals(OLD_ADD_ALL)) {
                                            transformed[0]++;
                                            super.visitMethodInsn(Opcodes.INVOKESTATIC, SHIM, "addAll", "(Lorg/springframework/http/HttpHeaders;Ljava/lang/Object;)V", false);
                                            return;
                                        }
                                        if (owner.equals(HEADERS) && !available.contains(method + desc)) missing.add(method + desc);
                                        super.visitMethodInsn(opcode, owner, method, desc, itf);
                                    }
                                };
                            }
                        }, 0);
                        bytes = writer.toByteArray();
                    }
                    result.write(bytes);
                    result.closeEntry();
                }
            }
            if (!missing.isEmpty()) throw new IllegalStateException("Unmapped Spring7 HttpHeaders APIs: " + missing);
            if (transformed[0] == 0) throw new IllegalStateException("Expected Spring6 header call sites were not found; review dependency changes");
            Files.move(output, jar, StandardCopyOption.REPLACE_EXISTING);
            System.out.println("KnowFlow HTTP compatibility: " + transformed[0] + " verified call sites adapted; unmapped HttpHeaders APIs=0");
        } finally {
            Files.deleteIfExists(output);
        }
    }
}
