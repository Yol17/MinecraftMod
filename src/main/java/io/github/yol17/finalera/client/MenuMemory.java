package io.github.yol17.finalera.client;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.registry.ModItems;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.neoforged.fml.loading.FMLPaths;

/**
 * Qué objetos ya conoce este jugador. No hace falta anotar nada a mano: lo que no estaba la última vez que se abrió el menú es nuevo.
 *
 * <p>Cada tanda de cosas nuevas lleva un número. Novedades muestra la última tanda, más lo viejo que todavía no se miró.
 */
public final class MenuMemory {
    private static final Path FILE = FMLPaths.CONFIGDIR.get().resolve("finalera-menu.txt");
    /** Lo que había antes de que existiera este menú. */
    private static final String BASE = "/assets/finalera/menu_base.txt";

    private record Known(int batch, boolean seen) {
    }

    private static Map<String, Known> known;
    private static int last;
    private static boolean dirty;

    private static String name(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).getPath();
    }

    private static Map<String, Known> known() {
        if (known == null) {
            known = new TreeMap<>();
            for (String line : read()) {
                String[] parts = line.trim().split(" ");
                try {
                    if (!parts[0].isEmpty()) {
                        known.put(parts[0], parts.length < 3 ? new Known(0, true) : new Known(Integer.parseInt(parts[1]), parts[2].equals("visto")));
                    }
                } catch (NumberFormatException wrong) {
                    FinalEra.LOGGER.warn("No se entiende esta línea de {}: {}", FILE, line);
                }
            }
            last = known.values().stream().mapToInt(Known::batch).max().orElse(0);
            List<String> fresh = ModItems.ITEMS.getEntries().stream().map(item -> item.getId().getPath()).filter(name -> !known.containsKey(name)).toList();
            if (!fresh.isEmpty()) {
                last++;
                fresh.forEach(name -> known.put(name, new Known(last, false)));
                dirty = true;
                save();
            }
        }
        return known;
    }

    /** Vuelve a leer el archivo, como al abrir el juego. */
    public static void reload() {
        known = null;
    }

    private static List<String> read() {
        try {
            if (Files.exists(FILE)) {
                return Files.readAllLines(FILE);
            }
            try (InputStream base = MenuMemory.class.getResourceAsStream(BASE)) {
                return base == null ? List.of() : new String(base.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
            }
        } catch (IOException failed) {
            FinalEra.LOGGER.warn("No se pudo leer qué hay de nuevo en el menú", failed);
            return List.of();
        }
    }

    public static boolean isNovelty(Item item) {
        Known one = known().get(name(item));
        return one != null && (!one.seen() || one.batch() == last && last > 0);
    }

    public static boolean isUnseen(Item item) {
        Known one = known().get(name(item));
        return one != null && !one.seen();
    }

    public static int unseen() {
        return (int) ModItems.ITEMS.getEntries().stream().filter(item -> isUnseen(item.get())).count();
    }

    static void see(Item item) {
        Known one = known().get(name(item));
        if (one != null && !one.seen()) {
            known.put(name(item), new Known(one.batch(), true));
            dirty = true;
        }
    }

    public static void seeAll() {
        ModItems.ITEMS.getEntries().forEach(item -> see(item.get()));
        save();
    }

    static void save() {
        if (known == null || !dirty) {
            return;
        }
        dirty = false;
        try {
            Files.write(FILE, known.entrySet().stream().map(one -> one.getKey() + " " + one.getValue().batch() + (one.getValue().seen() ? " visto" : " nuevo")).toList());
        } catch (IOException failed) {
            FinalEra.LOGGER.warn("No se pudo guardar qué hay de nuevo en el menú", failed);
        }
    }

    private MenuMemory() {
    }
}
