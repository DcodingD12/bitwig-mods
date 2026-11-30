import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.CodeElement;
import java.lang.classfile.MethodModel;
import java.lang.classfile.Opcode;
import java.lang.classfile.instruction.FieldInstruction;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.classfile.instruction.LoadInstruction;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipFile;

/**
 * Static check of Bitwig's arranger list (reads bitwig.jar's bytecode, runs nothing of Bitwig):
 * the facts track-spacer relies on for gaps at effect tracks and the master track.
 *  1. The arranger panel (aZJ) is HORIZONTAL, so bCf.Gef(uVN, aZD) puts the master row straight into
 *     the list's own stack box (the one holding the track box), not into a fixed area outside the scroll
 *     view. So the list's height simply grows with every gap, like for tracks.
 *  2. In every arranger column, tracks (unz), effect tracks (BBg) and the master track (MgQ) are built
 *     by the same row classes the hooks see: header buT, timeline nSh, launcher slots bcS, launcher
 *     controls bgE (all build a bvc).
 * Names are Bitwig 6.1.7 (macOS). Needs JDK 24+ (ClassFile API).
 *
 * Run: sh tools/probe-layout.sh   (prints ARRANGER_LIST_PROBE_OK or fails)
 */
public final class ArrangerListProbe {
    private static int failures = 0;
    private static final Map<String, ClassModel> CLASSES = new HashMap<>();

    public static void main(String[] args) throws Exception {
        try (ZipFile jar = new ZipFile(args[0])) {
            for (String name : List.of("aZJ", "bCf", "buZ", "bvp", "bDO", "bCs")) {
                CLASSES.put(name, ClassFile.of().parse(jar.getInputStream(jar.getEntry(name + ".class")).readAllBytes()));
            }
            // 1a. aZJ.WYl() returns mLC.beI (= HORIZONTAL)
            same("arranger panel is HORIZONTAL", firstGetstatic(method("aZJ", "WYl", "()Lcom/bitwig/base/geom/mLC;")), "mLC.beI");
            // 1b. the master row (field byf) is added to the same box as the track box (field unz),
            //     in the branch taken for HORIZONTAL panels (iload_3 = panel.WYl().beI())
            Map<String, Integer> boxOf = addedTo(method("bCf", "Gef", "(Lcom/bitwig/flt/document/core/iface/uVN;LaZD;)V"));
            check("track box is added to a local box", boxOf.containsKey("unz"));
            same("master row shares the stack with the tracks", boxOf.get("byf"), boxOf.get("unz"));
            // 2. the three factories per arranger column build the same row class
            factories(jar, "buZ", "buT"); // track header
            factories(jar, "bvp", "com/bitwig/flt/widget/core/timeline/nSh"); // timeline
            factories(jar, "bDO", "bcS"); // launcher slots in the arranger
            factories(jar, "bCs", "bgE"); // launcher controls in the arranger
        }
        if (failures > 0) {
            System.out.println("ARRANGER_LIST_PROBE_FAILED " + failures);
            System.exit(1);
        }
        System.out.println("ARRANGER_LIST_PROBE_OK");
    }

    /** unz (tracks), BBg (effect tracks) and MgQ (master) each call a method whose result is a subclass of rowBase. */
    private static void factories(ZipFile jar, String list, String rowBase) throws Exception {
        for (String m : List.of("unz", "BBg", "MgQ")) {
            String made = null;
            for (CodeElement e : method(list, m, "(LYCD;)LdwF;").code().orElseThrow()) {
                if (e instanceof InvokeInstruction call) { // the last call made = the row returned
                    String type = call.typeSymbol().returnType().descriptorString();
                    made = type.substring(1, type.length() - 1); // Lx; -> x
                }
            }
            String row = made;
            // follow a helper that only returns dwF (e.g. bCs.beI(YCD)) to the row class it creates
            if ("dwF".equals(row)) {
                for (CodeElement e : CLASSES.get(list).methods().stream()
                        .filter(x -> x.methodName().stringValue().equals("beI") && x.methodType().stringValue().equals("(LYCD;)LdwF;"))
                        .findFirst().orElseThrow().code().orElseThrow()) {
                    if (e instanceof InvokeInstruction call && call.opcode() == Opcode.INVOKESTATIC
                            && call.typeSymbol().returnType().descriptorString().startsWith("L")) {
                        String t = call.typeSymbol().returnType().descriptorString();
                        row = t.substring(1, t.length() - 1);
                    }
                }
            }
            check(list + "." + m + " builds a " + rowBase + " (got " + row + ")", row != null && extendsClass(jar, row, rowBase));
        }
    }

    private static boolean extendsClass(ZipFile jar, String cls, String base) throws Exception {
        for (String c = cls; c != null; ) {
            if (c.equals(base)) {
                return true;
            }
            var entry = jar.getEntry(c + ".class");
            if (entry == null) {
                return false;
            }
            ClassModel model = ClassFile.of().parse(jar.getInputStream(entry).readAllBytes());
            c = model.superclass().map(s -> s.asInternalName()).orElse(null);
        }
        return false;
    }

    /** For every "box.IvP(x)" with box a local and x a field of this: field name -> local slot of the box. */
    private static Map<String, Integer> addedTo(MethodModel m) {
        Map<String, Integer> result = new HashMap<>();
        List<CodeElement> code = new ArrayList<>();
        for (CodeElement e : m.code().orElseThrow()) {
            if (e instanceof LoadInstruction || e instanceof FieldInstruction || e instanceof InvokeInstruction) {
                code.add(e);
            }
        }
        for (int i = 3; i < code.size(); i++) {
            if (code.get(i) instanceof InvokeInstruction call && call.owner().asInternalName().equals("dXL")
                    && call.name().stringValue().equals("IvP")
                    && code.get(i - 1) instanceof FieldInstruction field && field.opcode() == Opcode.GETFIELD
                    && code.get(i - 2) instanceof LoadInstruction self && self.slot() == 0
                    && code.get(i - 3) instanceof LoadInstruction box) {
                result.putIfAbsent(field.name().stringValue(), box.slot()); // first add = the HORIZONTAL branch
            }
        }
        return result;
    }

    private static String firstGetstatic(MethodModel m) {
        for (CodeElement e : m.code().orElseThrow()) {
            if (e instanceof FieldInstruction f && f.opcode() == Opcode.GETSTATIC) {
                String owner = f.owner().asInternalName();
                return owner.substring(owner.lastIndexOf('/') + 1) + "." + f.name().stringValue();
            }
        }
        return null;
    }

    private static MethodModel method(String cls, String name, String descriptor) {
        return CLASSES.get(cls).methods().stream()
                .filter(m -> m.methodName().stringValue().equals(name) && m.methodType().stringValue().equals(descriptor))
                .findFirst().orElseThrow(() -> new IllegalStateException("missing " + cls + "." + name + descriptor));
    }

    private static void same(String what, Object actual, Object expected) {
        check(what + " (got " + actual + ", expected " + expected + ")", actual != null && actual.equals(expected));
    }

    private static void check(String what, boolean ok) {
        if (!ok) {
            failures++;
            System.out.println("FAIL " + what);
        }
    }
}
