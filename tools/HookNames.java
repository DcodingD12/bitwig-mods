import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.classfile.Annotation;
import java.lang.classfile.AnnotationElement;
import java.lang.classfile.AnnotationValue;
import java.lang.classfile.Attributes;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.ClassTransform;
import java.lang.classfile.MethodElement;
import java.lang.classfile.MethodModel;
import java.lang.classfile.MethodTransform;
import java.lang.classfile.attribute.RuntimeInvisibleAnnotationsAttribute;
import java.lang.classfile.attribute.RuntimeInvisibleParameterAnnotationsAttribute;
import java.lang.classfile.constantpool.ClassEntry;
import java.lang.classfile.constantpool.FieldRefEntry;
import java.lang.classfile.constantpool.MemberRefEntry;
import java.lang.classfile.constantpool.PoolEntry;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;

/**
 * The part of tools/finish-remapped.sh that BML's helper remapper doesn't do: the mod kit's annotations.
 * Needs JDK 24+ (ClassFile API), run as a single source file.
 *
 *   java HookNames.java translate <classes dir> <out dir> <remap src__dst.tsv.gz>
 *       rewrites the strings "method" and "call" of every @Hook from the source names to the dst names.
 *       (The class values "target" and "callOwner" are class constants: the helper remapper translates them.)
 *       Stops if a name has no row in the remap: never guesses. The same check covers every Bitwig class, field
 *       and method the code refers to, because the helper remapper keeps a name it has no row for, and that old
 *       name may mean something else in the installed Bitwig.
 *   java HookNames.java strip <classes dir> <out dir>
 *       removes the mod kit's annotations, as "modkit finish" does.
 */
public final class HookNames {
    private static final String HOOK = "Lbml/api/Hook;";
    private static final String OBF = "bitwig/obf/";
    private static final Pattern CLASS_IN_DESCRIPTOR = Pattern.compile("L([^;]+);");

    private final Map<String, String> classes = new HashMap<>();
    /** "owner name descriptor" -> {new name, new descriptor} */
    private final Map<String, String[]> methods = new HashMap<>();
    /** "owner name descriptor" of every field row */
    private final Set<String> fields = new HashSet<>();
    /** "owner name" -> every new name of that method name (all descriptors) */
    private final Map<String, TreeSet<String>> newNames = new HashMap<>();
    /** class -> its superclass and interfaces (the remap's H rows, source names) */
    private final Map<String, List<String>> parents = new HashMap<>();
    private final List<String> errors = new ArrayList<>();

    public static void main(String[] args) throws IOException {
        boolean translate = args.length == 4 && args[0].equals("translate");
        if (!translate && !(args.length == 3 && args[0].equals("strip"))) {
            System.err.println("usage: HookNames translate <classes> <out> <remap.tsv.gz> | strip <classes> <out>");
            System.exit(2);
        }
        HookNames names = new HookNames();
        if (translate) {
            names.load(Path.of(args[3]));
        }
        Path in = Path.of(args[1]);
        Path out = Path.of(args[2]);
        List<Path> files;
        try (Stream<Path> walk = Files.walk(in)) {
            files = walk.filter(Files::isRegularFile).toList();
        }
        for (Path file : files) {
            byte[] data = Files.readAllBytes(file);
            if (file.toString().endsWith(".class")) {
                data = translate ? names.translate(data) : strip(data);
            }
            Path target = out.resolve(in.relativize(file));
            Files.createDirectories(target.getParent());
            Files.write(target, data);
        }
        if (!names.errors.isEmpty()) {
            names.errors.forEach(e -> System.err.println("HOOK_NAMES_ERROR " + e));
            System.exit(1);
        }
    }

    private void load(Path remap) throws IOException {
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                new GZIPInputStream(Files.newInputStream(remap)), StandardCharsets.UTF_8))) {
            for (String line; (line = r.readLine()) != null; ) {
                String[] p = line.split("\t");
                if (p[0].equals("C")) {
                    classes.put(p[1], p[2]);
                } else if (p[0].equals("H")) {
                    parents.computeIfAbsent(p[1], k -> new ArrayList<>()).add(p[2]);
                } else if (p[0].equals("M")) {
                    methods.put(p[1] + " " + p[2] + " " + p[3], new String[] {p[5], p[6]});
                    newNames.computeIfAbsent(p[1] + " " + p[2], k -> new TreeSet<>()).add(p[5]);
                } else if (p[0].equals("F")) {
                    fields.add(p[1] + " " + p[2] + " " + p[3]);
                }
            }
        }
    }

    private byte[] translate(byte[] data) {
        ClassFile cf = ClassFile.of();
        checkReferences(cf.parse(data));
        MethodTransform hooks = (builder, element) -> {
            if (element instanceof RuntimeInvisibleAnnotationsAttribute a) {
                List<Annotation> list = a.annotations().stream().map(this::translate).toList();
                builder.with(RuntimeInvisibleAnnotationsAttribute.of(list));
            } else {
                builder.with(element);
            }
        };
        return cf.transformClass(cf.parse(data), ClassTransform.transformingMethods(hooks));
    }

    /** Every Bitwig class, field and method in the constant pool needs a row (constructors keep their name). */
    private void checkReferences(ClassModel model) {
        for (PoolEntry entry : model.constantPool()) {
            if (entry instanceof ClassEntry c) {
                String name = plain(c.asInternalName());
                if (isBitwig(name) && !name.startsWith("[") && !classes.containsKey(name)) {
                    errors.add("class " + name + ": no row in the remap");
                }
            } else if (entry instanceof MemberRefEntry m) {
                String owner = plain(m.owner().asInternalName());
                String name = m.name().stringValue();
                String type = plain(m.type().stringValue());
                if (!isBitwig(owner) || owner.startsWith("[") || name.startsWith("<")) {
                    continue;
                }
                boolean known = entry instanceof FieldRefEntry
                        ? inherited(fields, owner, name + " " + type)
                        : inherited(methods.keySet(), owner, name + " " + type) || fromJdk(owner, name, type);
                if (!known) {
                    errors.add(owner + "." + name + " " + type + ": no row in the remap");
                }
            }
        }
    }

    private static String plain(String s) {
        return s.replace(OBF, "");
    }

    private boolean isBitwig(String owner) {
        return classes.containsKey(owner) || owner.startsWith("com/bitwig/") || !owner.contains("/");
    }

    private boolean inherited(Set<String> rows, String owner, String member) {
        return inherited((Function<String, Boolean>) key -> rows.contains(key) ? true : null, owner, member) != null;
    }

    /** A method a Bitwig class inherits from the JDK (ordinal(), getClass(), ...): not renamed by any remap. */
    private boolean fromJdk(String owner, String name, String descriptor) {
        List<String> candidates = new ArrayList<>(List.of("java/lang/Object"));
        ArrayDeque<String> pending = new ArrayDeque<>(List.of(owner));
        Set<String> seen = new HashSet<>();
        while (!pending.isEmpty()) {
            String c = pending.removeFirst();
            if (seen.add(c)) {
                if (c.startsWith("java/") || c.startsWith("javax/")) {
                    candidates.add(c);
                }
                pending.addAll(parents.getOrDefault(c, List.of()));
            }
        }
        for (String candidate : candidates) {
            try {
                for (Class<?> k = Class.forName(candidate.replace('/', '.')); k != null; k = k.getSuperclass()) {
                    for (Method method : k.getDeclaredMethods()) {
                        if (method.getName().equals(name) && MethodType.methodType(method.getReturnType(),
                                method.getParameterTypes()).toMethodDescriptorString().equals(descriptor)) {
                            return true;
                        }
                    }
                }
            } catch (ClassNotFoundException notInThisJdk) {
                // not a JDK class after all
            }
        }
        return false;
    }

    private Annotation translate(Annotation hook) {
        String type = hook.className().stringValue();
        if (!type.equals(HOOK)) {
            if (type.startsWith("Lbml/api/AddField")) {
                errors.add("@AddField is not supported (its names would have to be translated too)");
            }
            return hook;
        }
        String target = classValue(hook, "target");
        String callOwner = classValue(hook, "callOwner");
        List<AnnotationElement> elements = new ArrayList<>();
        for (AnnotationElement e : hook.elements()) {
            String key = e.name().stringValue();
            if (e.value() instanceof AnnotationValue.OfString s && (key.equals("method") || key.equals("call"))) {
                String owner = key.equals("method") ? target : callOwner;
                elements.add(AnnotationElement.ofString(key, member(owner, s.stringValue())));
            } else {
                elements.add(e);
            }
        }
        return Annotation.of(hook.classSymbol(), elements);
    }

    /** The class of a class-valued annotation element in plain source names, or null. */
    private static String classValue(Annotation a, String key) {
        for (AnnotationElement e : a.elements()) {
            if (e.name().stringValue().equals(key) && e.value() instanceof AnnotationValue.OfClass c) {
                String d = c.className().stringValue();
                if (!d.startsWith("L")) {
                    return null;
                }
                String name = d.substring(1, d.length() - 1);
                return name.startsWith(OBF) ? name.substring(OBF.length()) : name;
            }
        }
        return null;
    }

    /** "name" or "name(descriptor)ret" of a member of owner, in the new names. */
    private String member(String owner, String value) {
        if (owner == null) {
            errors.add("no class for the member " + value);
            return value;
        }
        boolean bitwig = classes.containsKey(owner) || owner.startsWith("com/bitwig/") || !owner.contains("/");
        if (!bitwig) {
            return value; // a JDK or library call
        }
        int paren = value.indexOf('(');
        String name = paren < 0 ? value : value.substring(0, paren);
        if (name.startsWith("<")) {
            return paren < 0 ? value : name + descriptor(value.substring(paren));
        }
        if (paren < 0) {
            TreeSet<String> found = inherited(newNames::get, owner, name);
            if (found == null || found.size() != 1) {
                errors.add(owner + "." + name + ": " + (found == null ? "no row in the remap"
                        : "overloads with different new names " + found + ", give the descriptor in @Hook"));
                return value;
            }
            return found.first();
        }
        String[] row = inherited(methods::get, owner, name + " " + value.substring(paren));
        if (row == null) {
            errors.add(owner + "." + value + ": no row in the remap (not there in the installed Bitwig?)");
            return value;
        }
        return row[0] + row[1];
    }

    /** The entry of owner or, for an inherited member (the OVERRIDE_* hooks), of its nearest ancestor. */
    private <T> T inherited(Function<String, T> table, String owner, String member) {
        ArrayDeque<String> pending = new ArrayDeque<>(List.of(owner));
        Set<String> seen = new HashSet<>();
        while (!pending.isEmpty()) {
            String c = pending.removeFirst();
            if (seen.add(c)) {
                T found = table.apply(c + " " + member);
                if (found != null) {
                    return found;
                }
                pending.addAll(parents.getOrDefault(c, List.of()));
            }
        }
        return null;
    }

    private String descriptor(String d) {
        Matcher m = CLASS_IN_DESCRIPTOR.matcher(d);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            m.appendReplacement(out, Matcher.quoteReplacement("L" + classes.getOrDefault(m.group(1), m.group(1)) + ";"));
        }
        m.appendTail(out);
        return out.toString();
    }

    private static boolean ofKit(Annotation a) {
        return a.className().stringValue().startsWith("Lbml/api/");
    }

    private static byte[] strip(byte[] data) {
        ClassFile cf = ClassFile.of();
        MethodTransform noKit = (builder, element) -> {
            if (element instanceof RuntimeInvisibleAnnotationsAttribute a) {
                List<Annotation> rest = a.annotations().stream().filter(x -> !ofKit(x)).toList();
                if (!rest.isEmpty()) {
                    builder.with(RuntimeInvisibleAnnotationsAttribute.of(rest));
                }
            } else if (element instanceof RuntimeInvisibleParameterAnnotationsAttribute a) {
                List<List<Annotation>> rest = a.parameterAnnotations().stream()
                        .map(l -> l.stream().filter(x -> !ofKit(x)).toList()).toList();
                if (rest.stream().anyMatch(l -> !l.isEmpty())) {
                    builder.with(RuntimeInvisibleParameterAnnotationsAttribute.of(rest));
                }
            } else {
                builder.with(element);
            }
        };
        return cf.transformClass(cf.parse(data), ClassTransform.transformingMethods(noKit));
    }
}
