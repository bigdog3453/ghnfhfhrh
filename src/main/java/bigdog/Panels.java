package bigdog;

import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

// Menu panel layout, remembered in config/bigdog-menu.txt
public final class Panels {
    public static final int COUNT = 5;
    public final int[] x = new int[COUNT], y = new int[COUNT];
    public final boolean[] folded = new boolean[COUNT];
    public final int[] order = {0, 1, 2, 3, 4}; // drawn in this order, last is in front

    public Panels(int spacing, int top) {
        for (int i = 0; i < COUNT; i++) {
            x[i] = i * spacing;
            y[i] = top;
        }
        try {
            if (!Files.exists(file())) return;
            String[] parts = Files.readString(file()).trim().split(",");
            if (parts.length != COUNT * 3) return;
            for (int i = 0; i < COUNT; i++) {
                x[i] = Integer.parseInt(parts[i * 3]);
                y[i] = Integer.parseInt(parts[i * 3 + 1]);
                folded[i] = parts[i * 3 + 2].equals("1");
            }
        } catch (Exception e) {
            System.err.println("[BigDog] could not read menu layout: " + e);
        }
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("bigdog-menu.txt");
    }

    public void save() {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < COUNT; i++) {
            if (i > 0) out.append(',');
            out.append(x[i]).append(',').append(y[i]).append(',').append(folded[i] ? 1 : 0);
        }
        try {
            Files.writeString(file(), out);
        } catch (Exception e) {
            System.err.println("[BigDog] could not save menu layout: " + e);
        }
    }

    public void toFront(int panel) {
        int at = 0;
        while (order[at] != panel) at++;
        for (; at < order.length - 1; at++) order[at] = order[at + 1];
        order[order.length - 1] = panel;
    }
}
