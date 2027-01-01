package io.github.yol17.finalera.ship;

import io.github.yol17.finalera.block.entity.EraChestBlockEntity;
import io.github.yol17.finalera.block.entity.TimeMachineBlockEntity;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.StackedContents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * El depósito único de una base. Cada cosa distinta está una sola vez, con cuántas hay. Todo entra y sale de a un paso, en el servidor: lo que
 * se suma acá es exactamente lo que se le resta al otro lado. Se guarda junto con los jugadores, no con el terreno.
 */
public final class Depot {
    public static final int LEVELS = 3;
    /** Desde este nivel hay una boca en cada sala, y los materiales se toman directo de acá. */
    public static final int MOUTHS = 2;
    /** Desde este nivel se fabrica con lo guardado. */
    public static final int CRAFTS = 3;
    public static final int KINDS = 4;
    /** Cuántas pilas entran en cada nivel. */
    private static final int[] SPACES = {0, 108, 270, 540};

    public static final class Entry {
        public final int id;
        /** De a uno. No se cambia nunca. */
        private final ItemStack kind;
        private int count;

        private Entry(int id, ItemStack kind, int count) {
            this.id = id;
            this.kind = kind;
            this.count = count;
        }

        public ItemStack kind() {
            return kind;
        }

        public int count() {
            return count;
        }

        private int spaces() {
            return Math.ceilDiv(count, kind.getMaxStackSize());
        }

        /** Sin nada propio: ni gastado, ni con nombre, ni cargado. Es lo único que se usa como material. */
        private boolean isPlain(Item item) {
            return kind.is(item) && kind.getComponentsPatch().isEmpty();
        }
    }

    private final Runnable save;
    private final List<Entry> entries = new ArrayList<>();
    /** Lo que no se pudo leer, por ejemplo de un mod que ya no está. Se vuelve a guardar igual. */
    private final ListTag unknown = new ListTag();
    private final int[] loaded = new int[KINDS];
    private int level;
    private int nextId;
    private int version;

    public Depot(Runnable save) {
        this.save = save;
    }

    /** El de la base donde está parado, o nulo si no está en una. */
    public static Depot at(Player player) {
        return player.level() instanceof ServerLevel level ? at(level, player.blockPosition()) : null;
    }

    public static Depot at(ServerLevel level, BlockPos pos) {
        return level.dimension() == Interior.LEVEL && level.getBlockEntity(Interior.centerOf(pos)) instanceof TimeMachineBlockEntity machine && machine.isShip()
                ? Depots.get(level.getServer()).of(machine.ship()) : null;
    }

    /** El mismo, si ya se pueden tomar materiales directo de él. */
    public static Depot supplier(Player player) {
        Depot depot = at(player);
        return depot != null && depot.level >= MOUTHS ? depot : null;
    }

    private void changed() {
        version++;
        save.run();
    }

    /** Cambia cada vez que cambia algo. */
    public int version() {
        return version;
    }

    public int level() {
        return level;
    }

    public int loaded(int kind) {
        return loaded[kind];
    }

    public List<Entry> entries() {
        return entries;
    }

    public int spaces() {
        return SPACES[level];
    }

    public int used() {
        return entries.stream().mapToInt(Entry::spaces).sum();
    }

    /** Las muestras y la comida guardadas no se echan a perder. Hoy nada se pudre: es para cuando algo lo haga. */
    public boolean preserves() {
        return level >= CRAFTS;
    }

    // ---------- guardar y sacar ----------

    public boolean has(ItemStack stack) {
        return entries.stream().anyMatch(entry -> ItemStack.isSameItemSameComponents(entry.kind, stack));
    }

    /** Guarda lo que entre y se lo descuenta a esa pila. Devuelve cuántas entraron. */
    public int insert(ItemStack stack) {
        return insert(stack, stack.getCount());
    }

    public int insert(ItemStack stack, int most) {
        if (stack.isEmpty() || most <= 0) {
            return 0;
        }
        Entry entry = entries.stream().filter(any -> ItemStack.isSameItemSameComponents(any.kind, stack)).findFirst().orElse(null);
        int free = spaces() - used() + (entry == null ? 0 : entry.spaces());
        int room = Math.max(0, free * stack.getMaxStackSize() - (entry == null ? 0 : entry.count));
        int moved = Math.min(Math.min(most, stack.getCount()), room);
        if (moved <= 0) {
            return 0;
        }
        if (entry == null) {
            entry = new Entry(nextId++, stack.copyWithCount(1), 0);
            entries.add(entry);
        }
        entry.count += moved;
        stack.shrink(moved);
        changed();
        return moved;
    }

    public Entry find(int id) {
        return entries.stream().filter(entry -> entry.id == id).findFirst().orElse(null);
    }

    /** Hasta esa cantidad, y nunca más de una pila. Vacío si ya no está. */
    public ItemStack extract(int id, int most) {
        Entry entry = find(id);
        int moved = entry == null ? 0 : Math.min(Math.min(most, entry.count), entry.kind.getMaxStackSize());
        if (moved <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack out = entry.kind.copyWithCount(moved);
        shrink(entry, moved);
        return out;
    }

    private void shrink(Entry entry, int amount) {
        entry.count -= amount;
        if (entry.count <= 0) {
            entries.remove(entry);
        }
        changed();
    }

    /** Cuántos hay para usar de material. */
    public int count(Item item) {
        return entries.stream().filter(entry -> entry.isPlain(item)).mapToInt(Entry::count).sum();
    }

    /** Gasta hasta esa cantidad. Devuelve cuántos gastó. */
    public int spend(Item item, int amount) {
        Entry entry = entries.stream().filter(any -> any.isPlain(item)).findFirst().orElse(null);
        int moved = entry == null ? 0 : Math.min(amount, entry.count);
        if (moved > 0) {
            shrink(entry, moved);
        }
        return moved;
    }

    /** Pasa de la mochila, sin tocar la barra de abajo, lo que ya está repetido adentro. */
    public int stash(Player player) {
        int moved = 0;
        for (int slot = 9; slot < 36; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!stack.isEmpty() && has(stack)) {
                moved += insert(stack);
            }
        }
        player.getInventory().setChanged();
        return moved;
    }

    /** Pasa acá lo que hay en los cofres y barriles de la base. Devuelve cuántas cosas entraron y cuántas quedaron en su cofre por falta de lugar. */
    public int[] sweep(ServerLevel level, BlockPos center) {
        int moved = 0;
        int left = 0;
        for (int x = center.getX() - 130 >> 4; x <= center.getX() + Interior.FRONT >> 4; x++) {
            for (int z = center.getZ() - 90 >> 4; z <= center.getZ() + 90 >> 4; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity any : List.copyOf(chunk.getBlockEntities().values())) {
                    // Del otro lado del vidrio está la copia de lo de afuera: eso no es de nadie.
                    if (any.getBlockPos().getX() > center.getX() + Interior.FRONT || !(any instanceof ChestBlockEntity || any instanceof BarrelBlockEntity
                            || any instanceof EraChestBlockEntity || any instanceof ShulkerBoxBlockEntity)) {
                        continue;
                    }
                    Container box = (Container) any;
                    for (int slot = 0; slot < box.getContainerSize(); slot++) {
                        ItemStack stack = box.getItem(slot);
                        if (!stack.isEmpty()) {
                            moved += insert(stack);
                            left += stack.getCount();
                            box.setItem(slot, stack.isEmpty() ? ItemStack.EMPTY : stack);
                        }
                    }
                    box.setChanged();
                }
            }
        }
        return new int[] {moved, left};
    }

    // ---------- fabricar ----------

    /** Las que se pueden hacer sin elegir nada: las especiales, como teñir, siguen siendo de la mesa. */
    public static boolean suits(Recipe<?> recipe, HolderLookup.Provider registries) {
        return (recipe.getClass() == ShapedRecipe.class || recipe.getClass() == ShapelessRecipe.class) && !recipe.isSpecial() && !recipe.getResultItem(registries).isEmpty()
                && recipe.getIngredients().stream().allMatch(Ingredient::isSimple);
    }

    /** Lo guardado y lo que lleva encima, contado para las recetas. */
    public StackedContents contents(Player player) {
        StackedContents all = new StackedContents();
        for (Entry entry : entries) {
            if (entry.isPlain(entry.kind.getItem())) {
                all.accountStack(entry.kind.copyWithCount(entry.count), entry.count);
            }
        }
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.getComponentsPatch().isEmpty()) {
                all.accountStack(stack, stack.getCount());
            }
        }
        return all;
    }

    /** Hace una. Gasta primero lo guardado y después lo que lleva encima. Vacío si no alcanza, y entonces no gasta nada. */
    public ItemStack craft(Player player, Recipe<?> recipe) {
        it.unimi.dsi.fastutil.ints.IntArrayList picks = new it.unimi.dsi.fastutil.ints.IntArrayList();
        if (level < CRAFTS || !suits(recipe, player.registryAccess()) || !contents(player).canCraft(recipe, picks)) {
            return ItemStack.EMPTY;
        }
        NonNullList<ItemStack> rests = NonNullList.create();
        for (int pick : picks) {
            Item item = StackedContents.fromStackingIndex(pick).getItem();
            if (item == Items.AIR) {
                continue;
            }
            if (spend(item, 1) == 0) {
                for (int slot = 0; slot < 36; slot++) {
                    ItemStack stack = player.getInventory().getItem(slot);
                    if (stack.is(item) && stack.getComponentsPatch().isEmpty()) {
                        stack.shrink(1);
                        break;
                    }
                }
            }
            ItemStack rest = new ItemStack(item).getCraftingRemainingItem();
            if (!rest.isEmpty()) {
                rests.add(rest);
            }
        }
        for (ItemStack rest : rests) {
            insert(rest);
            if (!rest.isEmpty()) {
                player.getInventory().placeItemBackInInventory(rest);
            }
        }
        player.getInventory().setChanged();
        return recipe.getResultItem(player.registryAccess()).copy();
    }

    // ---------- crecer ----------

    public static List<Supply> needs(int level) {
        return switch (level) {
            case 0 -> List.of(new Supply(ModBlocks.LEPIDODENDRON_PLANKS, 32), new Supply(Items.COPPER_INGOT, 12), new Supply(ModItems.CHITIN, 4));
            case 1 -> List.of(new Supply(ModBlocks.WALCHIA_PLANKS, 48), new Supply(Items.COPPER_INGOT, 24), new Supply(ModItems.NACRE_SHELL, 6));
            case 2 -> List.of(new Supply(ModBlocks.DICROIDIUM_PLANKS, 48), new Supply(ModBlocks.ASH, 24), new Supply(ModBlocks.GYPSUM, 32), new Supply(Items.IRON_INGOT, 16));
            default -> List.of();
        };
    }

    public boolean load(Player player) {
        if (level >= LEVELS) {
            return false;
        }
        boolean any = Supply.gather(player, needs(level), loaded, level > 0 ? this : null);
        if (Supply.isFull(needs(level), loaded) || player.isCreative()) {
            grow();
        }
        changed();
        return any;
    }

    public void grow() {
        level = Math.min(LEVELS, level + 1);
        java.util.Arrays.fill(loaded, 0);
        changed();
    }

    // ---------- el archivo ----------

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Level", level);
        tag.putIntArray("Loaded", loaded);
        ListTag all = new ListTag();
        for (Entry entry : entries) {
            CompoundTag one = new CompoundTag();
            one.put("Item", entry.kind.save(registries));
            one.putInt("Count", entry.count);
            all.add(one);
        }
        all.addAll(unknown);
        tag.put("Items", all);
        return tag;
    }

    public static Depot load(CompoundTag tag, HolderLookup.Provider registries, Runnable save) {
        Depot depot = new Depot(save);
        depot.level = Math.clamp(tag.getInt("Level"), 0, LEVELS);
        int[] saved = tag.getIntArray("Loaded");
        System.arraycopy(saved, 0, depot.loaded, 0, Math.min(saved.length, KINDS));
        for (Tag any : tag.getList("Items", Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) any;
            ItemStack kind = ItemStack.parse(registries, one.getCompound("Item")).orElse(ItemStack.EMPTY);
            if (kind.isEmpty() || one.getInt("Count") <= 0) {
                depot.unknown.add(one);
            } else {
                depot.entries.add(new Entry(depot.nextId++, kind.copyWithCount(1), one.getInt("Count")));
            }
        }
        return depot;
    }
}
