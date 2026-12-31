package io.github.yol17.finalera.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.notebook.TitanLore;
import io.github.yol17.finalera.notebook.TitanNotes;
import io.github.yol17.finalera.registry.ModAttachments;
import io.github.yol17.finalera.titan.Titan;
import io.github.yol17.finalera.titan.TitanArena;
import io.github.yol17.finalera.titan.TitanArenas;
import io.github.yol17.finalera.titan.TitanGround;
import io.github.yol17.finalera.titan.TitanKind;
import io.github.yol17.finalera.titan.TitanMove;
import io.github.yol17.finalera.titan.TitanSecret;
import io.github.yol17.finalera.titan.TitanWatch;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** El cuaderno aprende con uno: cada ataque anota lo suyo, no se repite ni falta ninguno, y nada se pierde. */
@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class TitanLibroTests {
    private static final String BATCH = "titanes_libro";

    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 4000)
    public static void cadaAtaqueDelArthropleuraAnotaLoSuyo(GameTestHelper helper) {
        each(helper, TitanKind.ARTHROPLEURA, 0);
    }

    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 4000)
    public static void cadaAtaqueDelPholiderpetonAnotaLoSuyo(GameTestHelper helper) {
        each(helper, TitanKind.PHOLIDERPETON, 1);
    }

    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 4000)
    public static void cadaAtaqueDeLaMeganeuraAnotaLoSuyo(GameTestHelper helper) {
        each(helper, TitanKind.MEGANEURA, 2);
    }

    private static Set<String> moves(Player player) {
        Set<String> found = new HashSet<>();
        for (TitanMove move : TitanMove.values()) {
            if (TitanLore.of(player).level(move) > 0) {
                found.add(move.id());
            }
        }
        return found;
    }

    /** Los fuerza de a uno, con el cuaderno en blanco: la primera página que se escribe tiene que ser la de ese, y ninguna otra. */
    private static void each(GameTestHelper helper, TitanKind kind, int number) {
        ServerLevel level = helper.getLevel();
        BlockPos center = new BlockPos(20000 + number * 320, 120, 32000);
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                level.setChunkForced((center.getX() >> 4) + x, (center.getZ() >> 4) + z, true);
            }
        }
        TitanArenas.Site site = TitanGround.build(level, kind, center);
        Titan titan = TitanWatch.spawn(level, site);
        Vec3 spot = Vec3.atBottomCenterOf(kind == TitanKind.MEGANEURA ? site.arena().points(TitanArena.PERCH).getFirst() : center.offset(0, 0, -14));
        NovatoBot bot = new NovatoBot(level, spot, titan);
        bot.setInvulnerable(true);
        List<TitanMove> left = new ArrayList<>(TitanMove.of(kind));
        int[] wait = {30};
        TitanMove[] now = {null};
        helper.onEachTick(() -> {
            if (wait[0]-- > 0 && now[0] == null) {
                return;
            }
            if (now[0] == null) {
                if (left.isEmpty()) {
                    TitanGround.clear(level, site);
                    helper.succeed();
                    wait[0] = 99999;
                    return;
                }
                now[0] = left.removeFirst();
                titan.free(false);
                titan.reset();
                titan.skipTo(now[0].phase);
                bot.setPos(spot);
                bot.setData(ModAttachments.TITAN_LORE, TitanLore.EMPTY);
                titan.force(now[0]);
                wait[0] = 160;
            }
            Set<String> written = moves(bot);
            helper.assertTrue(written.isEmpty() || written.equals(Set.of(now[0].id())), "Con " + now[0] + " anotó " + written);
            helper.assertTrue(wait[0] > 0, now[0] + " no anotó nada");
            if (!written.isEmpty()) {
                now[0] = null;
                wait[0] = 2;
            }
        });
    }

    private static JsonObject lang(String name) throws Exception {
        try (InputStream in = TitanLibroTests.class.getResourceAsStream("/assets/finalera/lang/" + name + ".json")) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    /** De todos hay texto en los dos idiomas y dibujo, y no hay dos iguales. */
    @GameTest(template = "prueba_vacia", batch = BATCH)
    public static void noFaltaNingunaPagina(GameTestHelper helper) throws Exception {
        for (String name : List.of("es_ar", "es_es", "en_us")) {
            JsonObject lang = lang(name);
            Set<String> texts = new HashSet<>();
            List<String> keys = new ArrayList<>();
            for (TitanMove move : TitanMove.values()) {
                for (String end : List.of("", ".clue", ".how")) {
                    keys.add("notebook.finalera.move." + move.id() + end);
                }
            }
            for (TitanSecret secret : TitanSecret.values()) {
                for (String end : List.of("", ".hint", ".found")) {
                    keys.add("notebook.finalera.secret." + secret.id() + end);
                }
            }
            for (TitanKind titan : TitanKind.values()) {
                keys.add("notebook.finalera.titan." + titan.getSerializedName() + ".real");
                keys.add("notebook.finalera.titan." + titan.getSerializedName() + ".invented");
            }
            for (String key : keys) {
                helper.assertTrue(lang.has(key) && !lang.get(key).getAsString().isBlank(), "Falta " + key + " en " + name);
                helper.assertTrue(texts.add(lang.get(key).getAsString()), "Repetido " + key + " en " + name);
            }
            for (String key : lang.keySet()) {
                if (key.startsWith("notebook.finalera.move.") || key.startsWith("notebook.finalera.secret.")) {
                    helper.assertTrue(keys.contains(key), "Sobra " + key);
                }
            }
        }
        List<String> pictures = new ArrayList<>();
        for (TitanMove move : TitanMove.values()) {
            pictures.add(move.id());
        }
        for (TitanSecret secret : TitanSecret.values()) {
            pictures.add(secret.id());
        }
        for (TitanKind titan : TitanKind.values()) {
            pictures.add(titan.getSerializedName() + "_full");
            pictures.add(titan.getSerializedName() + "_shadow");
        }
        for (String picture : pictures) {
            helper.assertTrue(TitanLibroTests.class.getResource("/assets/finalera/textures/gui/titans/" + picture + ".png") != null, "Falta el dibujo de " + picture);
        }
        for (TitanKind titan : TitanKind.values()) {
            helper.assertTrue(TitanMove.of(titan).stream().filter(move -> move.sure).count() == 1L, "Tiene que haber un solo ataque que no se esquive en " + titan);
            for (int phase = 1; phase <= 3; phase++) {
                helper.assertTrue(TitanSecret.of(titan, phase).phase == phase, "Los puntos débiles de " + titan + " están desordenados");
            }
        }
        helper.succeed();
    }

    /** Verlo, morir una vez, morir otra, esquivarlo; tres muertes en la misma fase; ganarle. */
    @GameTest(template = "prueba_vacia", batch = BATCH)
    public static void seAprendeDeAPoco(GameTestHelper helper) {
        TitanLore lore = TitanLore.EMPTY.seen(TitanMove.BITE);
        helper.assertTrue(lore.level(TitanMove.BITE) == TitanLore.SEEN && lore.seen(TitanMove.BITE) == lore && lore.fresh().size() == 1, "Verlo dos veces lo anotó dos veces");
        TitanLore dead = lore.killed(TitanKind.PHOLIDERPETON, 1, TitanMove.BITE);
        helper.assertTrue(dead.level(TitanMove.BITE) == TitanLore.CLUE && dead.level(TitanSecret.MEAT) == 0, "Una muerte: solo la pista");
        TitanLore twice = dead.killed(TitanKind.PHOLIDERPETON, 1, TitanMove.BITE);
        helper.assertTrue(twice.level(TitanMove.BITE) == TitanLore.KNOWN && twice.level(TitanSecret.MEAT) == 0, "Dos muertes: cómo evitarlo");
        TitanLore third = twice.killed(TitanKind.PHOLIDERPETON, 1, TitanMove.WAVE);
        helper.assertTrue(third.level(TitanSecret.MEAT) == TitanLore.HINT && third.level(TitanSecret.STRANDED) == 0 && third.level(TitanMove.WAVE) == TitanLore.CLUE, "Tres muertes en la fase: la pista del punto débil");
        helper.assertTrue(third.found(TitanSecret.MEAT).killed(TitanKind.PHOLIDERPETON, 1, null).level(TitanSecret.MEAT) == TitanLore.FOUND, "La pista pisó lo descubierto");
        helper.assertTrue(lore.dodged(TitanMove.BITE).level(TitanMove.BITE) == TitanLore.KNOWN, "Esquivarlo enseña");
        helper.assertTrue(third.fresh().size() == new HashSet<>(third.fresh()).size(), "Lo nuevo se repite: " + third.fresh());
        helper.assertFalse(third.glows(), "Brilla antes de tiempo");
        TitanLore lit = third.glowing();
        helper.assertTrue(lit.glows() && !lit.fresh().isEmpty() && !lit.read().glows() && lit.read().fresh().isEmpty() && lit.read().marks().equals(third.marks()), "Leerlo apaga el brillo y no borra nada");
        TitanLore won = lit.won(TitanKind.PHOLIDERPETON);
        helper.assertTrue(TitanMove.of(TitanKind.PHOLIDERPETON).stream().allMatch(move -> won.level(move) == TitanLore.KNOWN) && TitanSecret.of(TitanKind.PHOLIDERPETON).stream().allMatch(secret -> won.level(secret) == TitanLore.FOUND)
                && won.beat(TitanKind.PHOLIDERPETON) && !won.beat(TitanKind.MEGANEURA) && won.level(TitanMove.PASS) == 0, "Al vencerlo no se completó su página, y solo la suya");
        // Lo que esta versión no conoce, también se guarda.
        TitanLore odd = new TitanLore(java.util.Map.of("move.del_futuro", 2, "move.bite", 1), List.of("move.del_futuro"), true);
        TitanLore back = TitanLore.CODEC.parse(NbtOps.INSTANCE, TitanLore.CODEC.encodeStart(NbtOps.INSTANCE, odd).getOrThrow()).getOrThrow();
        helper.assertTrue(back.equals(odd), "Se guardó distinto: " + back);
        helper.succeed();
    }

    /** Una muerte de verdad se anota con lo que la causó, y cada uno tiene lo suyo. */
    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 600)
    public static void laMuerteSeAnotaConSuAtaque(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = new BlockPos(20000 + 3 * 320, 120, 32000);
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                level.setChunkForced((center.getX() >> 4) + x, (center.getZ() >> 4) + z, true);
            }
        }
        TitanArenas.Site site = TitanGround.build(level, TitanKind.ARTHROPLEURA, center);
        Titan titan = TitanWatch.spawn(level, site);
        NovatoBot near = new NovatoBot(level, Vec3.atBottomCenterOf(center.offset(3, 0, 0)), titan);
        NovatoBot far = new NovatoBot(level, Vec3.atBottomCenterOf(center.offset(0, 0, -30)), titan);
        near.setHealth(1.0F);
        helper.runAfterDelay(20, () -> {
            titan.skipTo(3);
            near.setPos(titan.position().add(2.0, 0.0, 0.0));
            titan.force(TitanMove.THRASH);
        });
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(!near.isAlive() && far.isAlive(), "Tenía que morir uno solo");
            helper.assertTrue(TitanLore.of(near).level(TitanMove.THRASH) == TitanLore.CLUE && TitanLore.of(near).deaths(TitanKind.ARTHROPLEURA) == 1, "Anotó " + TitanLore.of(near));
            helper.assertTrue(TitanLore.of(far).level(TitanMove.THRASH) == TitanLore.SEEN && TitanLore.of(far).deaths(TitanKind.ARTHROPLEURA) == 0, "Al otro le anotó " + TitanLore.of(far));
            helper.assertFalse(TitanLore.of(near).glows(), "Brilla antes de reaparecer");
            TitanNotes.announce(near);
            helper.assertTrue(TitanLore.of(near).glows(), "No brilla después");
            TitanGround.clear(level, site);
            helper.succeed();
        });
    }

    /** Morir no lo borra. */
    @GameTest(template = "prueba_vacia", batch = BATCH)
    public static void noSePierdeAlMorir(GameTestHelper helper) {
        Player before = helper.makeMockPlayer(GameType.SURVIVAL);
        Player after = helper.makeMockPlayer(GameType.SURVIVAL);
        TitanNotes.seen(before, TitanMove.TEMPEST);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.PlayerEvent.Clone(after, before, true));
        helper.assertTrue(TitanLore.of(after).level(TitanMove.TEMPEST) == TitanLore.SEEN, "Al reaparecer no se acuerda");
        helper.succeed();
    }
}
