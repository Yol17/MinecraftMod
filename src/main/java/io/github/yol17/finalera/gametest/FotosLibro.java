package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.client.screen.NotebookScreen;
import io.github.yol17.finalera.notebook.TitanLore;
import io.github.yol17.finalera.registry.ModAttachments;
import io.github.yol17.finalera.registry.ModEffects;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.titan.TitanKind;
import io.github.yol17.finalera.titan.TitanMove;
import io.github.yol17.finalera.titan.TitanSecret;
import java.util.List;
import java.util.function.UnaryOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;

/** Las páginas de los titanes, como las ve el jugador: titan_libro. */
final class FotosLibro {
    private record Shot(String name, UnaryOperator<TitanLore> lore, TitanKind titan, String entry) {
    }

    private static final UnaryOperator<TitanLore> SOME = lore -> lore.seen(TitanMove.BITE).seen(TitanMove.LEAP).seen(TitanMove.FEINT).killed(TitanKind.PHOLIDERPETON, 1, TitanMove.BITE).glowing();
    private static final UnaryOperator<TitanLore> MORE = lore -> {
        TitanLore more = SOME.apply(lore).read().found(TitanSecret.MEAT);
        for (int i = 0; i < 3; i++) {
            more = more.killed(TitanKind.PHOLIDERPETON, 2, TitanMove.WHIRLPOOL);
        }
        return more.dodged(TitanMove.LEAP).glowing();
    };
    private static final UnaryOperator<TitanLore> ALL = lore -> lore.won(TitanKind.ARTHROPLEURA).won(TitanKind.PHOLIDERPETON).won(TitanKind.MEGANEURA).glowing();
    private static final List<Shot> SHOTS = List.of(new Shot("a_vacia", lore -> lore, TitanKind.ARTHROPLEURA, null), new Shot("b_primera_muerte", SOME, null, null),
            new Shot("c_como_se_evita", MORE, TitanKind.PHOLIDERPETON, "move.leap"), new Shot("d_remolino", MORE, TitanKind.PHOLIDERPETON, "move.whirlpool"), new Shot("e_pista", MORE, TitanKind.PHOLIDERPETON, "secret.stranded"),
            new Shot("f_punto_debil", MORE, TitanKind.PHOLIDERPETON, "secret.meat"), new Shot("g_vencida", ALL, null, null), new Shot("h_incendio", ALL, TitanKind.ARTHROPLEURA, "move.wildfire"),
            new Shot("i_pozo", ALL, TitanKind.ARTHROPLEURA, "secret.pit"), new Shot("j_tempestad", ALL, TitanKind.MEGANEURA, "move.tempest"), new Shot("k_soga", ALL, TitanKind.MEGANEURA, "secret.rope"), new Shot("k_z_corcovea", ALL, TitanKind.MEGANEURA, "move.buck"),
            new Shot("l_indice", ALL, null, "indice"), new Shot("m_brilla", SOME, null, "mano"), new Shot("n_barro", SOME, null, "barro"));
    private static int step;
    private static int shot;

    static void run(Minecraft mc) throws Exception {
        step++;
        if (step < 100 || shot >= SHOTS.size()) {
            return;
        }
        Shot now = SHOTS.get(shot);
        int t = (step - 100) % 24;
        mc.options.hideGui = false;
        if (t == 0) {
            mc.setScreen(null);
            Fotografo.onServer(mc, player -> {
                player.setData(ModAttachments.TITAN_LORE, now.lore.apply(TitanLore.EMPTY));
                player.setItemInHand(InteractionHand.MAIN_HAND, ModItems.FIELD_NOTEBOOK.toStack());
                if ("barro".equals(now.entry)) {
                    player.addEffect(new MobEffectInstance(ModEffects.MUD_EYES, 70, 0, false, false, false));
                }
            });
        }
        if (t == 10 && !"mano".equals(now.entry) && !"barro".equals(now.entry)) {
            NotebookScreen screen = new NotebookScreen();
            System.out.println("FOTO libro " + now.name + " abre en " + screen.titan() + " " + screen.entry());
            if ("indice".equals(now.entry)) {
                screen.openIndex();
            } else if (now.titan != null) {
                screen.openTitan(now.titan, now.entry);
            }
            mc.setScreen(screen);
        }
        if (t == 20) {
            Fotografo.shoot(mc, now.name);
        }
        if (t == 23 && ++shot >= SHOTS.size()) {
            System.out.println("FOTO listo");
            mc.stop();
        }
    }

    private FotosLibro() {
    }
}
