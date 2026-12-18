package de.example.riftkingextras.compat;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Build check only: with -Dmelonclient.mixinAudit=true the game loads every class that a MelonClient mixin changes
 * right at the start (before a window opens), so every mixin gets applied. Each failure is printed, then the game
 * quits. The CI uses it to find mixins that do not fit a new Minecraft version before a player does.
 * Without the property this does nothing.
 */
public final class MixinAudit implements PreLaunchEntrypoint {
    private static final String[] CONFIGS = {
            "riftkingextras.mixins.json", "riftkingextras-dyes.mixins.json", "riftkingextras-blendframes.mixins.json"};

    @Override
    public void onPreLaunch() {
        if (!Boolean.getBoolean("melonclient.mixinAudit")) return;
        ClassLoader loader = MixinAudit.class.getClassLoader();
        Set<String> targets = new LinkedHashSet<>();
        List<String> problems = new ArrayList<>();
        List<String> configs = new ArrayList<>();
        try (InputStream in = java.nio.file.Files.newInputStream(net.fabricmc.loader.api.FabricLoader.getInstance()
                .getModContainer("riftkingextras").orElseThrow().findPath("fabric.mod.json").orElseThrow())) {
            JsonObject mod = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (JsonElement e : mod.getAsJsonArray("mixins")) configs.add(e.getAsString());
        } catch (Exception e) {
            configs.addAll(List.of(CONFIGS));
        }
        for (String config : configs) {
            try (InputStream in = loader.getResourceAsStream(config)) {
                if (in == null) {
                    problems.add(config + ": not found");
                    continue;
                }
                JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                String pkg = json.get("package").getAsString();
                for (String side : new String[]{"mixins", "client"}) {
                    if (!json.has(side)) continue;
                    JsonArray list = json.getAsJsonArray(side);
                    for (JsonElement e : list) {
                        String mixin = pkg + "." + e.getAsString();
                        MixinCheck.check(loader, mixin, problems);
                        try {
                            targets.addAll(targetsOf(loader, mixin));
                        } catch (Exception ex) {
                            problems.add(mixin + ": cannot read (" + ex + ")");
                        }
                    }
                }
            } catch (Exception e) {
                problems.add(config + ": " + e);
            }
        }
        int ok = 0;
        for (String target : targets) {
            try {
                Class.forName(target, false, loader);
                ok++;
            } catch (Throwable t) {
                Throwable root = t;
                while (root.getCause() != null && root.getCause() != root) root = root.getCause();
                problems.add(target + ": " + root);
            }
        }
        overrides(loader, problems);
        System.out.println("[MelonClient] mixin audit: " + ok + " of " + targets.size() + " target classes fine");
        for (String p : problems) System.out.println("[MelonClient] MIXIN PROBLEM " + p);
        System.out.println(problems.isEmpty() ? "[MelonClient] MIXIN AUDIT PASSED" : "[MelonClient] MIXIN AUDIT FAILED (" + problems.size() + ")");
        System.out.flush();
        Runtime.getRuntime().halt(problems.isEmpty() ? 0 : 1);
    }

    /**
     * Prints every method of the mod that overrides a Minecraft / library method ("OVERRIDE ..." lines). The CI
     * compares these lists between versions: a method that overrides on one version but not on the next was renamed
     * or changed in Minecraft and silently stopped being called.
     */
    private static void overrides(ClassLoader loader, List<String> problems) {
        try {
            java.nio.file.Path root = java.nio.file.Path.of(MixinAudit.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            List<java.nio.file.Path> files = new ArrayList<>();
            if (java.nio.file.Files.isDirectory(root)) {
                try (var walk = java.nio.file.Files.walk(root)) {
                    walk.filter(f -> f.toString().endsWith(".class")).forEach(files::add);
                }
            } else {
                System.out.println("[MelonClient] override scan skipped: " + root + " is not a folder");
                return;
            }
            List<String> lines = new ArrayList<>();
            for (java.nio.file.Path f : files) {
                String name = root.relativize(f).toString().replace(java.io.File.separatorChar, '/');
                name = name.substring(0, name.length() - 6).replace('/', '.');
                if (!name.startsWith("de.example.riftkingextras") || name.contains(".mixin.")) continue;
                Class<?> c;
                try {
                    c = Class.forName(name, false, loader);
                    for (java.lang.reflect.Method m : c.getDeclaredMethods()) {
                        int mod = m.getModifiers();
                        if (m.isSynthetic() || m.isBridge() || java.lang.reflect.Modifier.isStatic(mod) || java.lang.reflect.Modifier.isPrivate(mod)) continue;
                        Class<?> owner = overridden(c, m);
                        if (owner != null && !owner.getName().startsWith("de.example.riftkingextras") && !owner.getName().startsWith("java.")) {
                            lines.add("OVERRIDE " + name + "#" + m.getName() + Type.getMethodDescriptor(m) + " <- " + owner.getName());
                        }
                    }
                } catch (Throwable t) {
                    problems.add("class " + name + " cannot be loaded: " + t);
                }
            }
            java.util.Collections.sort(lines);
            for (String l : lines) System.out.println("[MelonClient] " + l);
        } catch (Exception e) {
            problems.add("override scan: " + e);
        }
    }

    private static Class<?> overridden(Class<?> c, java.lang.reflect.Method m) {
        List<Class<?>> queue = new ArrayList<>();
        if (c.getSuperclass() != null) queue.add(c.getSuperclass());
        java.util.Collections.addAll(queue, c.getInterfaces());
        while (!queue.isEmpty()) {
            Class<?> s = queue.remove(0);
            try {
                java.lang.reflect.Method sm = s.getDeclaredMethod(m.getName(), m.getParameterTypes());
                if (!java.lang.reflect.Modifier.isPrivate(sm.getModifiers()) && !java.lang.reflect.Modifier.isStatic(sm.getModifiers())) return s;
            } catch (NoSuchMethodException ignored) {
            } catch (Throwable ignored) {
                // a super class that cannot be read: skip it
            }
            if (s.getSuperclass() != null) queue.add(s.getSuperclass());
            java.util.Collections.addAll(queue, s.getInterfaces());
        }
        return null;
    }

    /** The classes named in the @Mixin annotation of a mixin class. */
    private static List<String> targetsOf(ClassLoader loader, String mixin) throws Exception {
        List<String> out = new ArrayList<>();
        try (InputStream in = loader.getResourceAsStream(mixin.replace('.', '/') + ".class")) {
            if (in == null) throw new IllegalStateException("class file missing");
            new ClassReader(in.readAllBytes()).accept(new ClassVisitor(Opcodes.ASM9) {
                @Override
                public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                    if (!descriptor.equals("Lorg/spongepowered/asm/mixin/Mixin;")) return null;
                    return new AnnotationVisitor(Opcodes.ASM9) {
                        @Override
                        public AnnotationVisitor visitArray(String name) {
                            return new AnnotationVisitor(Opcodes.ASM9) {
                                @Override
                                public void visit(String n, Object value) {
                                    if (value instanceof Type t) out.add(t.getClassName());
                                    else if (value instanceof String s) out.add(s.replace('/', '.'));
                                }
                            };
                        }
                    };
                }
            }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        return out;
    }
}
