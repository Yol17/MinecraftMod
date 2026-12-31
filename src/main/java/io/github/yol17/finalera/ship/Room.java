package io.github.yol17.finalera.ship;

import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModItems;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** Las salas que se le construyen a la máquina. Cada una sale del pasillo en una dirección y crece para afuera, con la puerta siempre en el mismo lugar. */
public enum Room {
    WORKSHOP("workshop", -2, 28, 19, new int[] {7, 8, 9}, new int[] {11, 14, 17}),
    /** Con la incubación adentro. El cuarto nivel es la cámara de titanes, abajo: está hecha, pero pide iridio. */
    LABORATORY("laboratory", -1, 1, 20, new int[] {7, 8, 9, 9}, new int[] {12, 16, 18, 18}),
    CORRAL("corral", -1, 0, 28, new int[] {13, 21, 34}, new int[] {10, 14, 24}),
    /** Solo en las bases que ya la tenían: ahora la incubación está en el laboratorio. */
    INCUBATOR("incubator", -1, -1, 20, new int[] {5, 7, 9}, new int[] {6, 7, 8}),
    /** No es redonda: su forma está en {@link Gallery}. */
    GALLERY("gallery", -5, -40, 27, new int[] {4, 4}, new int[] {7, 7});

    public static final int KINDS = 4;
    public final String id;
    /** Hacia dónde sale, con largo uno. */
    public final double dx;
    public final double dz;
    /** A qué distancia del núcleo empieza. */
    public final int start;
    private final int[] radius;
    private final int[] height;

    Room(String id, double dx, double dz, int start, int[] radius, int[] height) {
        this.id = id;
        this.dx = dx / Math.hypot(dx, dz);
        this.dz = dz / Math.hypot(dx, dz);
        this.start = start;
        this.radius = radius;
        this.height = height;
    }

    public int levels() {
        return radius.length;
    }

    /** Hasta qué nivel se puede construir hoy. */
    public int open() {
        return this == LABORATORY ? Lab.OPEN : levels();
    }

    public int radius(int level) {
        return radius[level - 1];
    }

    public int height(int level) {
        return height[level - 1];
    }

    public boolean isOpen() {
        return this != INCUBATOR;
    }

    public Component title() {
        return Component.translatable("room.finalera." + id);
    }

    public Component describe(int level) {
        return Component.translatable("room.finalera." + id + "." + level);
    }

    /** Lo que pedía el primer nivel del laboratorio antes de que tuviera la incubación, para devolver lo que ya se había puesto. */
    public static List<Supply> before(Room room, int level) {
        return room == LABORATORY && level == 1 ? List.of(new Supply(ModBlocks.GYPSUM, 32), new Supply(Items.GLASS, 16), new Supply(Items.COPPER_INGOT, 16), new Supply(ModItems.AMBER, 2)) : room.needs(level);
    }

    /** Lo que pide para llegar a ese nivel. Cada uno sale de la época que sigue. */
    public List<Supply> needs(int level) {
        return switch (this) {
            case WORKSHOP -> switch (level) {
                case 1 -> List.of(new Supply(ModBlocks.LEPIDODENDRON_PLANKS, 48), new Supply(ModBlocks.PEAT, 24), new Supply(Items.COPPER_INGOT, 16), new Supply(ModItems.CHITIN, 6));
                case 2 -> List.of(new Supply(ModBlocks.WALCHIA_PLANKS, 48), new Supply(ModBlocks.CHARRED_LOG, 16), new Supply(Items.COPPER_INGOT, 24), new Supply(ModItems.CHITIN, 12));
                default -> List.of(new Supply(ModBlocks.DICROIDIUM_PLANKS, 48), new Supply(ModBlocks.ASH, 48), new Supply(Items.IRON_INGOT, 24));
            };
            case LABORATORY -> switch (level) {
                case 1 -> List.of(new Supply(ModBlocks.CORDAITES_PLANKS, 32), new Supply(Items.GLASS, 16), new Supply(Items.COPPER_INGOT, 16), new Supply(ModItems.CHITIN, 6));
                case 2 -> List.of(new Supply(ModBlocks.GINKGO_PLANKS, 48), new Supply(ModBlocks.GYPSUM, 48), new Supply(ModItems.AMBER, 4));
                case 3 -> List.of(new Supply(ModBlocks.PODOCARP_PLANKS, 48), new Supply(ModBlocks.SULFUR, 12), new Supply(ModItems.AMBER, 8));
                // El iridio todavía no se consigue.
                default -> List.of();
            };
            case INCUBATOR -> switch (level) {
                case 1 -> List.of(new Supply(Blocks.BASALT, 48), new Supply(ModBlocks.SULFUR, 12), new Supply(ModBlocks.CLATHROPTERIS, 12), new Supply(ModItems.AMBER, 4));
                case 2 -> List.of(new Supply(Blocks.BASALT, 64), new Supply(ModBlocks.PODOCARP_PLANKS, 48), new Supply(ModBlocks.CLATHROPTERIS, 24));
                default -> List.of(new Supply(ModBlocks.SEQUOIA_PLANKS, 48), new Supply(ModBlocks.GASTROLITH, 24), new Supply(ModItems.AMBER, 8));
            };
            case CORRAL -> switch (level) {
                case 1 -> List.of(new Supply(ModBlocks.SEQUOIA_LOG, 32), new Supply(ModBlocks.DRY_FERN, 24), new Supply(Items.COBBLESTONE, 64), new Supply(ModBlocks.GASTROLITH, 8));
                case 2 -> List.of(new Supply(ModBlocks.CHEIROLEPIS_PLANKS, 64), new Supply(ModBlocks.CYCAD, 12), new Supply(Items.BONE, 24));
                default -> List.of(new Supply(ModBlocks.ARAUCARIA_LOG, 64), new Supply(ModBlocks.TREE_FERN, 24), new Supply(ModBlocks.SEQUOIA_LOG, 64), new Supply(ModItems.AMBER, 8));
            };
            case GALLERY -> level == 1 ? List.of(new Supply(ModBlocks.SIGILLARIA_PLANKS, 48), new Supply(Items.GLASS, 24), new Supply(Items.COPPER_INGOT, 12))
                    : List.of(new Supply(ModBlocks.GINKGO_PLANKS, 48), new Supply(Items.GLASS, 32), new Supply(ModBlocks.GYPSUM, 24));
        };
    }
}
