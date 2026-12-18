package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * /mc profile [seconds]: records a Java Flight Recorder profile of the whole game (all mods) for a few seconds and
 * saves it as debug/melonclient-profile-<time>.jfr in the game folder, to find out what costs the frames.
 */
final class PerfProfiler {
    private static volatile Object recording = null; // jdk.jfr.Recording, kept as Object so the class loads without JFR

    private PerfProfiler() {}

    static int start(int seconds) {
        if (recording != null) {
            ChatOut.send(Component.literal("[Melon] A profile is already being recorded."));
            return 0;
        }
        int secs = Math.max(5, Math.min(120, seconds));
        try {
            Path dir = Minecraft.getInstance().gameDirectory.toPath().resolve("debug");
            Files.createDirectories(dir);
            Path file = dir.resolve("melonclient-profile-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")) + ".jfr");

            jdk.jfr.Recording r = new jdk.jfr.Recording(jdk.jfr.Configuration.getConfiguration("profile"));
            r.setToDisk(true);
            r.setDestination(file);
            r.start();
            recording = r;
            ChatOut.send(Component.literal("[Melon] Recording a profile for " + secs + " s. Just keep playing normally."));

            Thread t = new Thread(() -> {
                try {
                    Thread.sleep(secs * 1000L);
                } catch (InterruptedException ignored) {
                }
                try {
                    r.stop(); // writes the file to the destination
                    r.close();
                    ChatOut.send(Component.literal("[Melon] Profile saved: debug/" + file.getFileName()));
                } catch (Throwable e) {
                    ChatOut.send(Component.literal("[Melon] Could not save the profile: " + e));
                } finally {
                    recording = null;
                }
            }, "MelonClient profiler");
            t.setDaemon(true);
            t.start();
            return 1;
        } catch (Throwable e) { // e.g. a Java without Flight Recorder
            recording = null;
            ChatOut.send(Component.literal("[Melon] Could not start the profiler: " + e));
            return 0;
        }
    }
}
