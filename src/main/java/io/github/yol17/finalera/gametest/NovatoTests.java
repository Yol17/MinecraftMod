package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.titan.Titan;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** Con la quitina común, el que no sabe ningún truco tiene que perder, en los tres. */
final class NovatoTests {
    static void lose(GameTestHelper helper, Titan titan, Vec3 start, Runnable done) {
        NovatoBot bot = new NovatoBot(helper.getLevel(), start, titan);
        bot.getAttribute(Attributes.ARMOR).setBaseValue(15.0);
        int[] ticks = {0};
        helper.onEachTick(() -> {
            if (ticks[0] < 0) {
                return;
            }
            ticks[0]++;
            bot.play();
            if (ticks[0] == 5800) {
                // En casi cinco minutos, ni lo rasguñó: tampoco es ganar.
                helper.assertTrue(titan.phase() == 1 && bot.hitsGiven < 4, "El novato llegó a la fase " + titan.phase() + " con " + bot.hitsGiven + " golpes");
                FinalEra.LOGGER.info("TITAN novato contra {}: sigue vivo, fase {}, vida del titán {}, dados {}, recibidos {}", titan.kind(), titan.phase(), titan.getHealth() / titan.getMaxHealth(), bot.hitsGiven, bot.hitsTaken);
                ticks[0] = -1;
                done.run();
                return;
            }
            if (!bot.isAlive()) {
                FinalEra.LOGGER.info("TITAN novato contra {}: murió a los {} segundos, fase {}, golpes dados {}, recibidos {}", titan.kind(), ticks[0] / 20, titan.phase(), bot.hitsGiven, bot.hitsTaken);
                helper.assertTrue(titan.phase() < 3 && titan.isAlive(), "El novato llegó a la fase " + titan.phase());
                ticks[0] = -1;
                done.run();
            }
        });
    }

    private NovatoTests() {
    }
}
