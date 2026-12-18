package de.example.riftkingextras.compat;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Build check only (used by MixinAudit): reads every mixin class and the untouched Minecraft class it targets and
 * reports each injection whose method, call or field is not there - all at once, without applying anything.
 * Injections with require = 0 do not crash the game when they miss, but the feature behind them silently stops
 * working, so they are listed too ("optional").
 */
final class MixinCheck {
    private MixinCheck() {}

    static void check(ClassLoader loader, String mixinName, List<String> problems) {
        ClassNode mixin = read(loader, mixinName.replace('.', '/'));
        if (mixin == null) {
            problems.add(mixinName + ": class file missing");
            return;
        }
        List<String> targets = new ArrayList<>();
        AnnotationNode mixinAnn = find(mixin.invisibleAnnotations, "Lorg/spongepowered/asm/mixin/Mixin;");
        if (mixinAnn == null) mixinAnn = find(mixin.visibleAnnotations, "Lorg/spongepowered/asm/mixin/Mixin;");
        if (mixinAnn != null) {
            for (Object v : list(get(mixinAnn, "value"))) if (v instanceof Type t) targets.add(t.getInternalName());
            for (Object v : list(get(mixinAnn, "targets"))) targets.add(((String) v).replace('.', '/'));
        }
        for (String target : targets) {
            ClassNode tc = read(loader, target);
            String where = shortName(mixinName) + " -> " + target.substring(target.lastIndexOf('/') + 1);
            if (tc == null) {
                problems.add(where + ": TARGET CLASS MISSING");
                continue;
            }
            for (FieldNode f : mixin.fields) {
                if (has(f.visibleAnnotations, f.invisibleAnnotations, "Lorg/spongepowered/asm/mixin/Shadow;")
                        && field(loader, tc, f.name) == null) {
                    problems.add(where + ": @Shadow field " + f.name + " missing");
                }
            }
            for (MethodNode m : mixin.methods) checkMethod(loader, where, tc, m, problems);
        }
    }

    private static void checkMethod(ClassLoader loader, String where, ClassNode tc, MethodNode m, List<String> problems) {
        List<AnnotationNode> anns = new ArrayList<>();
        if (m.visibleAnnotations != null) anns.addAll(m.visibleAnnotations);
        if (m.invisibleAnnotations != null) anns.addAll(m.invisibleAnnotations);
        for (AnnotationNode a : anns) {
            String kind = a.desc.substring(a.desc.lastIndexOf('/') + 1, a.desc.length() - 1);
            switch (kind) {
                case "Shadow" -> {
                    String name = m.name.startsWith("shadow$") ? m.name.substring(7) : m.name;
                    if (method(loader, tc, name, m.desc) == null && method(loader, tc, name, null) == null) {
                        problems.add(where + ": @Shadow method " + name + m.desc + " missing");
                    }
                }
                case "Accessor" -> {
                    String name = (String) get(a, "value");
                    if (name == null || name.isEmpty()) name = beanName(m.name);
                    if (field(loader, tc, name) == null) problems.add(where + ": @Accessor field " + name + " missing");
                }
                case "Invoker" -> {
                    String name = (String) get(a, "value");
                    if (name == null || name.isEmpty()) name = beanName(m.name);
                    if (method(loader, tc, name, m.desc) == null) problems.add(where + ": @Invoker " + name + m.desc + " missing");
                }
                case "Inject", "Redirect", "ModifyArg", "ModifyArgs", "ModifyVariable", "ModifyConstant",
                     "ModifyExpressionValue", "WrapOperation", "WrapWithCondition", "ModifyReturnValue" -> {
                    Object req = get(a, "require");
                    boolean optional = req instanceof Integer r && r == 0;
                    String label = where + ": @" + kind + " " + m.name + (optional ? " (optional)" : " (REQUIRED - game crashes)");
                    List<MethodNode> hits = new ArrayList<>();
                    for (Object spec : list(get(a, "method"))) hits.addAll(methods(tc, (String) spec));
                    if (hits.isEmpty()) {
                        problems.add(label + ": no method " + list(get(a, "method")));
                        continue;
                    }
                    for (Object at : list(get(a, "at"))) {
                        if (!(at instanceof AnnotationNode atn)) continue;
                        String value = (String) get(atn, "value");
                        String t = (String) get(atn, "target");
                        if (t == null || t.isEmpty() || value == null) continue;
                        boolean found = false;
                        for (MethodNode h : hits) if (contains(h, value, t)) found = true;
                        if (!found) problems.add(label + ": no " + value + " of " + t);
                    }
                }
                default -> {
                }
            }
        }
    }

    /** Does the method contain the call / field access / new that an @At names? */
    private static boolean contains(MethodNode m, String at, String target) {
        String owner = null, rest = target;
        if (target.startsWith("L") && target.contains(";")) {
            owner = target.substring(1, target.indexOf(';'));
            rest = target.substring(target.indexOf(';') + 1);
        }
        String name = rest, desc = null;
        int p = rest.indexOf('(');
        int c = rest.indexOf(':');
        if (p >= 0) {
            name = rest.substring(0, p);
            desc = rest.substring(p);
        } else if (c >= 0) {
            name = rest.substring(0, c);
            desc = rest.substring(c + 1);
        }
        for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
            if (at.startsWith("INVOKE") && in instanceof MethodInsnNode mi) {
                if (mi.name.equals(name) && (desc == null || mi.desc.equals(desc))) return true; // owner may be a sub/super class
            } else if (at.equals("FIELD") && in instanceof FieldInsnNode fi) {
                if (fi.name.equals(name) && (desc == null || fi.desc.equals(desc))) return true;
            } else if (at.equals("NEW") && in instanceof TypeInsnNode ti) {
                if (ti.desc.equals(target) || ti.desc.equals(owner) || ("L" + ti.desc + ";").equals(target)) return true;
            } else if (!at.startsWith("INVOKE") && !at.equals("FIELD") && !at.equals("NEW")) {
                return true;
            }
        }
        return false;
    }

    private static List<MethodNode> methods(ClassNode tc, String spec) {
        List<MethodNode> out = new ArrayList<>();
        String s = spec;
        if (s.startsWith("L") && s.contains(";") && s.indexOf(';') < (s.contains("(") ? s.indexOf('(') : s.length())) {
            s = s.substring(s.indexOf(';') + 1);
        }
        String name = s, desc = null;
        int p = s.indexOf('(');
        if (p >= 0) {
            name = s.substring(0, p);
            desc = s.substring(p);
        }
        for (MethodNode mn : tc.methods) {
            if ((mn.name.equals(name) || name.equals("*")) && (desc == null || mn.desc.equals(desc))) out.add(mn);
        }
        return out;
    }

    private static MethodNode method(ClassLoader loader, ClassNode tc, String name, String desc) {
        for (ClassNode c = tc; c != null; c = c.superName == null ? null : read(loader, c.superName)) {
            for (MethodNode mn : c.methods) if (mn.name.equals(name) && (desc == null || mn.desc.equals(desc))) return mn;
        }
        return null;
    }

    private static FieldNode field(ClassLoader loader, ClassNode tc, String name) {
        for (ClassNode c = tc; c != null; c = c.superName == null ? null : read(loader, c.superName)) {
            for (FieldNode f : c.fields) if (f.name.equals(name)) return f;
        }
        return null;
    }

    private static String beanName(String method) {
        for (String prefix : new String[]{"get", "set", "is", "call", "invoke"}) {
            if (method.startsWith(prefix) && method.length() > prefix.length()) {
                String rest = method.substring(prefix.length());
                if (rest.equals(rest.toUpperCase(Locale.ROOT))) return rest;
                return Character.toLowerCase(rest.charAt(0)) + rest.substring(1);
            }
        }
        return method;
    }

    private static boolean has(List<AnnotationNode> a, List<AnnotationNode> b, String desc) {
        return find(a, desc) != null || find(b, desc) != null;
    }

    private static AnnotationNode find(List<AnnotationNode> anns, String desc) {
        if (anns == null) return null;
        for (AnnotationNode a : anns) if (a.desc.equals(desc)) return a;
        return null;
    }

    private static Object get(AnnotationNode a, String key) {
        if (a.values == null) return null;
        for (int i = 0; i + 1 < a.values.size(); i += 2) if (key.equals(a.values.get(i))) return a.values.get(i + 1);
        return null;
    }

    private static List<?> list(Object o) {
        if (o == null) return List.of();
        if (o instanceof List<?> l) return l;
        return List.of(o);
    }

    private static String shortName(String fqcn) {
        return fqcn.substring(fqcn.lastIndexOf('.') + 1);
    }

    private static final java.util.Map<String, ClassNode> CACHE = new java.util.HashMap<>();

    private static ClassNode read(ClassLoader loader, String internalName) {
        if (CACHE.containsKey(internalName)) return CACHE.get(internalName);
        ClassNode node = null;
        try (InputStream in = loader.getResourceAsStream(internalName + ".class")) {
            if (in != null) {
                node = new ClassNode();
                new ClassReader(in.readAllBytes()).accept(node, ClassReader.SKIP_FRAMES);
            }
        } catch (Exception ignored) {
            node = null;
        }
        CACHE.put(internalName, node);
        return node;
    }
}
