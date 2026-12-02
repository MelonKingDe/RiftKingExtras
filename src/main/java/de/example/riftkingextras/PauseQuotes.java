package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;

import java.util.Random;

/** A random quote at the bottom of the pause menu: SkyBlock fun facts, tips for the mod and some nonsense. */
public final class PauseQuotes {
    private static final String[] QUOTES = {
            // Tipps zur Mod
            "Tipp: Mit /rke wrapped siehst du dein Jahr bisher.",
            "Tipp: Im GUI Editor bewegen die Pfeiltasten ein HUD um 1 Pixel, mit Shift um 10.",
            "Tipp: /rke race graph zeigt dir den ganzen Verlauf gegen deinen Rivalen.",
            "Tipp: Unter Visuals → HUD style gibt es Void, Rift Tear und Aurora.",
            "Tipp: Rechtsklick im GUI Editor setzt ein HUD zurück.",
            "Tipp: /rke dyes öffnet das Dye-Menü direkt.",
            "Tipp: Der Auto-Updater holt neue RKE-Versionen von selbst.",
            "Tipp: Im Rift zeigt dir der Tooltip, was ein Item beim Motes Grubber bringt.",
            "Tipp: McGrubber Burger erhöhen den Motes-Preis um je 5 %.",
            "Tipp: Command Keybinds sparen dir das Tippen von /warp garden.",
            // SkyBlock
            "Fun Fact: Im Rift zählt die Zeit nur, solange du dort bist.",
            "Fun Fact: Der Motes Grubber hat noch nie einen Burger abgelehnt.",
            "Fun Fact: Pests lieben Plots, die du gerade nicht im Blick hast.",
            "Fun Fact: Jacob's Contests finden alle drei SkyBlock-Tage statt.",
            "Fun Fact: Ein SkyBlock-Jahr dauert in echt etwa 124 Stunden.",
            "Fun Fact: Kein Visitor hat je „danke, ich brauch nichts“ gesagt.",
            "Fun Fact: Enigma Souls verstecken sich am liebsten genau hinter dir.",
            "Fun Fact: Der Garden wurde nicht an einem Tag gefarmt.",
            // RiftKing
            "Der Riss ist offen. Und du machst Pause?",
            "Ein wahrer RiftKing pausiert nur, um noch stärker zurückzukommen.",
            "Zwischen den Dimensionen ist immer Zeit für einen Snack.",
            "Die Pilze wachsen auch ohne dich weiter. Vielleicht.",
            "Dein Rivale macht gerade keine Pause. Nur so als Info.",
            "Irgendwo im Rift lacht gerade ein Kristall über dich.",
            "Kurze Pause, lange Collection.",
            "Pause gedrückt. Ehrgeiz bleibt an.",
            "Melonen sind auch nur Gemüse mit Ambitionen.",
            "Heute schon Wasser getrunken? Dein Charakter auch nicht.",
            "Die Skybox hat dich vermisst.",
            "Früher war mehr Lametta. Heute mehr Motes.",
            "Ein Dye am Tag hält den Bankrott fern.",
            "Die Mod hat Gefühle. Hauptsächlich lila.",
            "Dein Mauszeiger braucht auch mal Urlaub.",
            "Wer zuletzt farmt, farmt am längsten.",
            "Fun Fact: Diese Zeile hat keinen Fun Fact.",
            "RKE: Jetzt mit 100 % mehr Rissen als nötig.",
            "Atme ein. Atme aus. Warp garden.",
            "Bei 1 Million Pilzen gibt es kein Konfetti. Noch nicht.",
            "Glückwunsch, du hast das Pausenmenü gefunden!",
            "Hinter jedem großen Farmer steht ein kaputtes Mausrad.",
            "Die Rift-Zeit läuft. Du nicht.",
            "Achtung: Diese Pause kann Spuren von Produktivität enthalten.",
            "Wenn du das liest, ist dein Rivale gerade 3 Pilze weiter.",
            "Das Leben ist wie ein Visitor: Es will immer genau das, was du nicht hast.",
            "Man sieht sich im Rift. Oder im Garden. Oder in der Lobby nach dem Disconnect."
    };
    private static final Random RANDOM = new Random();
    private static Screen lastScreen = null;
    private static int current = 0;

    private PauseQuotes() {}

    /** Called after a screen was drawn: on the pause menu the quote at the bottom. */
    public static void render(Screen screen, GuiGraphicsExtractor g) {
        if (!(screen instanceof PauseScreen) || !MiscConfig.pauseQuotes) return;
        if (screen != lastScreen) { // a new quote every time the menu opens
            lastScreen = screen;
            int next = RANDOM.nextInt(QUOTES.length);
            if (next == current) next = (next + 1) % QUOTES.length;
            current = next;
        }
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        String quote = QUOTES[current];
        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        int tw = font.width(quote);
        int max = w - 40;
        float scale = tw > max ? max / (float) tw : 1f;
        float t = System.currentTimeMillis() / 1000f;
        float glow = 0.75f + 0.25f * (float) Math.sin(t * 2.0f);
        int color = (int) (255 * glow) << 24 | 0xD9B8FF;
        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(w / 2f, h - 22);
        pose.scale(scale, scale);
        int bw = tw + 26;
        TrackerHud.rrect(g, -bw / 2, -4, bw / 2, 12, 0xA00E0A16);
        TrackerHud.border(g, -bw / 2, -4, bw / 2, 12, 0x55B060FF);
        Logo.crystal(g, -bw / 2 + 5, -2, 11);
        g.text(font, quote, -tw / 2 + 7, 0, color, false);
        pose.popMatrix();
    }
}
