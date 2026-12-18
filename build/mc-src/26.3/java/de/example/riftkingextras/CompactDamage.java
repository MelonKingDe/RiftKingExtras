package de.example.riftkingextras;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Damage numbers over mobs in short form: 1,234,567 becomes 1.23M, crits keep their stars and get a gold-to-red fade. */
public final class CompactDamage {
    private CompactDamage() {}

    private static final Pattern DAMAGE = Pattern.compile("^([✧✯]?)([\\d,]+)([✧✯]?)([❤+⚔☄♞]?)$");

    public static Component compact(Component name) {
        if (!MiscConfig.compactDamage || name == null) return name;
        String s = name.getString();
        if (s.length() > 24) return name;
        Matcher m = DAMAGE.matcher(s);
        if (!m.matches()) return name;
        long v;
        try {
            v = Long.parseLong(m.group(2).replace(",", ""));
        } catch (NumberFormatException e) {
            return name;
        }
        if (v < 1000) return name;
        String num = v >= 1_000_000_000 ? trim(v / 1e9) + "B" : v >= 1_000_000 ? trim(v / 1e6) + "M" : trim(v / 1e3) + "k";
        boolean crit = !m.group(1).isEmpty();
        if (!crit) {
            TextColor c = name.getSiblings().isEmpty() ? name.getStyle().getColor() : name.getSiblings().get(0).getStyle().getColor();
            MutableComponent out = Component.literal(num + m.group(4));
            return c == null ? out : out.withStyle(st -> st.withColor(c));
        }
        String text = m.group(1) + num + m.group(1) + m.group(4);
        MutableComponent out = Component.empty();
        for (int i = 0; i < text.length(); i++) {
            float k = text.length() == 1 ? 0 : i / (text.length() - 1f);
            int r = 255, gch = (int) (0xD0 * (1 - k) + 0x40 * k), b = (int) (0x40 * (1 - k));
            int rgb = (r << 16) | (gch << 8) | b;
            out.append(Component.literal(text.substring(i, i + 1)).withStyle(st -> st.withColor(TextColor.fromRgb(rgb))));
        }
        return out;
    }

    private static String trim(double d) {
        String s = String.format(Locale.ROOT, d >= 100 ? "%.0f" : d >= 10 ? "%.1f" : "%.2f", d);
        if (s.contains(".")) s = s.replaceAll("0+$", "").replaceAll("\\.$", "");
        return s;
    }
}
