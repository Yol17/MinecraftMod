package io.github.yol17.finalera.menu;

import io.github.yol17.finalera.network.DepotPayloads;
import io.github.yol17.finalera.registry.ModMenus;
import io.github.yol17.finalera.ship.Depot;
import io.github.yol17.finalera.ship.Interior;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.StackedContents;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;

/**
 * El depósito abierto. Los únicos casilleros de verdad son los del jugador: lo guardado se muestra con una lista que manda el servidor, y cada
 * toque es un pedido que él resuelve. Por eso dos jugadores pueden tenerlo abierto a la vez.
 */
public class DepotMenu extends AbstractContainerMenu {
    public static final int TAKE = 0;
    public static final int TAKE_BAG = 1;
    public static final int PUT = 2;
    public static final int STASH = 3;
    public static final int SWEEP = 4;
    public static final int CRAFT = 5;
    public static final int WATCH = 6;
    private static final double REACH = 8.0;

    private final Player player;
    /** Nulo del lado del cliente. */
    private final Depot depot;
    private final BlockPos mouth;
    private int sent = -1;
    private Component note = CommonComponents.EMPTY;
    /** Todas las recetas que sirven, siempre en el mismo orden mientras esté abierto: el cliente las pide por número. */
    private List<RecipeHolder<CraftingRecipe>> recipes;
    private boolean watching;
    private int seen = -1;
    private int bag = -1;

    // Lo que sabe el cliente.
    public int stage;
    public int used;
    public int spaces;
    public List<DepotPayloads.Line> lines = List.of();
    public List<DepotPayloads.Option> options = List.of();
    public Component told = CommonComponents.EMPTY;
    public int tellTicks;
    /** Sube con cada mensaje, para que la pantalla sepa que tiene que ordenar de nuevo. */
    public int revision;

    public DepotMenu(int id, Inventory inventory) {
        this(id, inventory, null, BlockPos.ZERO);
    }

    public DepotMenu(int id, Inventory inventory, Depot depot, BlockPos mouth) {
        super(ModMenus.DEPOT.get(), id);
        this.player = inventory.player;
        this.depot = depot;
        this.mouth = mouth;
        WideChestMenu.bag(inventory, 32, 132, this::addSlot);
    }

    /** Con mayúscula va derecho al depósito. El cliente no adivina: espera lo que diga el servidor. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (depot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            if (depot.insert(stack) == 0) {
                note = Component.translatable("message.finalera.depot_full");
                sent = -1;
            }
            slot.setByPlayer(stack.isEmpty() ? ItemStack.EMPTY : stack);
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return depot == null || player.level().dimension() == Interior.LEVEL && depot.level() > 0 && player.position().distanceToSqr(mouth.getCenter()) < REACH * REACH;
    }

    /** Lo que pidió el cliente. Vuelve a comprobar todo: el número puede ser de algo que otro ya se llevó. */
    public void act(int action, int id, int amount) {
        if (depot == null || !stillValid(player)) {
            return;
        }
        switch (action) {
            case TAKE -> {
                ItemStack held = getCarried();
                Depot.Entry entry = depot.find(id);
                if (entry == null || !held.isEmpty() && !ItemStack.isSameItemSameComponents(held, entry.kind())) {
                    break;
                }
                ItemStack out = depot.extract(id, Math.min(amount, entry.kind().getMaxStackSize() - held.getCount()));
                if (!out.isEmpty()) {
                    out.grow(held.getCount());
                    setCarried(out);
                }
            }
            case TAKE_BAG -> {
                ItemStack out = depot.extract(id, amount);
                // Lo que no entra en la mochila vuelve al lugar que acaba de dejar.
                deliver(out);
            }
            case PUT -> {
                ItemStack held = getCarried();
                if (!held.isEmpty() && depot.insert(held, amount <= 0 ? held.getCount() : amount) == 0) {
                    note = Component.translatable("message.finalera.depot_full");
                }
                setCarried(held.isEmpty() ? ItemStack.EMPTY : held);
            }
            case STASH -> note = Component.translatable("message.finalera.depot_stashed", depot.stash(player));
            case SWEEP -> {
                int[] result = depot.sweep((ServerLevel) player.level(), Interior.centerOf(mouth));
                note = result[1] == 0 ? Component.translatable("message.finalera.depot_swept", result[0]) : Component.translatable("message.finalera.depot_swept_part", result[0], result[1]);
            }
            case CRAFT -> craft(id, amount);
            case WATCH -> {
                watching = amount > 0;
                seen = -1;
            }
            default -> {
            }
        }
        sent = -1;
        broadcastChanges();
    }

    /** A la mochila; con la mochila llena, al depósito; si tampoco hay lugar, a los pies. Falso si terminó en el piso. */
    private boolean deliver(ItemStack out) {
        if (!out.isEmpty()) {
            moveItemStackTo(out, 0, slots.size(), true);
            depot.insert(out);
        }
        if (out.isEmpty()) {
            return true;
        }
        player.drop(out, false);
        return false;
    }

    private void craft(int index, int amount) {
        if (depot.level() < Depot.CRAFTS || index < 0 || index >= recipes().size()) {
            return;
        }
        CraftingRecipe recipe = recipes().get(index).value();
        int made = 0;
        // Con mayúscula, hasta juntar una pila.
        while (made < Math.max(1, amount)) {
            ItemStack out = depot.craft(player, recipe);
            if (out.isEmpty()) {
                break;
            }
            made += out.getCount();
            out.onCraftedBy(player.level(), player, out.getCount());
            if (!deliver(out)) {
                break;
            }
            if (made + recipe.getResultItem(player.registryAccess()).getCount() > recipe.getResultItem(player.registryAccess()).getMaxStackSize()) {
                break;
            }
        }
    }

    public List<RecipeHolder<CraftingRecipe>> recipes() {
        if (recipes == null) {
            recipes = player.getServer().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream().filter(holder -> Depot.suits(holder.value(), player.registryAccess()))
                    .sorted(Comparator.comparing(holder -> holder.id())).toList();
        }
        return recipes;
    }

    /** Las que se pueden hacer ahora. */
    public List<DepotPayloads.Option> options() {
        List<DepotPayloads.Option> now = new ArrayList<>();
        StackedContents contents = depot.contents(player);
        for (int i = 0; i < recipes().size(); i++) {
            if (contents.canCraft(recipes().get(i).value(), null)) {
                now.add(new DepotPayloads.Option(i, recipes().get(i).id()));
            }
        }
        return now;
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (depot == null || !(player instanceof ServerPlayer listener) || listener.connection == null || !listener.connection.hasChannel(DepotPayloads.Contents.TYPE)) {
            return;
        }
        if (sent != depot.version()) {
            sent = depot.version();
            DepotPayloads.send(listener, this, depot, note);
            note = CommonComponents.EMPTY;
        }
        int times = player.getInventory().getTimesChanged();
        if (watching && depot.level() >= Depot.CRAFTS && (seen != depot.version() || bag != times) && player.tickCount % 5 == 0) {
            seen = depot.version();
            bag = times;
            DepotPayloads.send(listener, new DepotPayloads.Crafts(containerId, options()));
        }
    }

    // ---------- del lado del cliente ----------

    public void receive(DepotPayloads.Contents contents) {
        stage = contents.stage();
        used = contents.used();
        spaces = contents.spaces();
        lines = contents.lines();
        if (!contents.note().getString().isEmpty()) {
            told = contents.note();
            tellTicks = 80;
        }
        revision++;
    }

    public void receive(DepotPayloads.Crafts crafts) {
        options = crafts.options();
        revision++;
    }
}
