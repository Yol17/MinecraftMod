package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.registry.CreativeSection;
import io.github.yol17.finalera.registry.ModCreativeTabs;
import io.github.yol17.finalera.registry.ModItems;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** El menú creativo: que no falte ni se repita nada, y que cada cosa esté con las suyas. */
@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class MenuTests {
    @GameTest(template = "prueba_vacia")
    public static void elMenuTieneTodoUnaSolaVez(GameTestHelper helper) {
        List<ItemStack> all = ModCreativeTabs.sorted();
        for (var item : ModItems.ITEMS.getEntries()) {
            helper.assertTrue(all.stream().anyMatch(stack -> stack.is(item.get())), "Falta " + item.getId());
        }
        for (int i = 0; i < all.size(); i++) {
            for (int j = i + 1; j < all.size(); j++) {
                helper.assertTrue(!ItemStack.isSameItemSameComponents(all.get(i), all.get(j)), "Está dos veces: " + all.get(i));
            }
        }
        // Lo que falta ordenar se avisa pero no hace fallar: en el juego aparece en «Sin ordenar».
        FinalEra.LOGGER.info("MENU {} sin ordenar {}", all.stream().collect(Collectors.groupingBy(stack -> CreativeSection.of(stack.getItem()), java.util.TreeMap::new, Collectors.counting())),
                all.stream().filter(stack -> CreativeSection.of(stack.getItem()) == CreativeSection.UNSORTED).toList());
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia")
    public static void lasSeccionesVanJuntasYEnOrden(GameTestHelper helper) {
        CreativeSection before = CreativeSection.values()[0];
        for (ItemStack stack : ModCreativeTabs.sorted()) {
            CreativeSection now = CreativeSection.of(stack.getItem());
            helper.assertTrue(now.compareTo(before) >= 0, stack + " quedó en el medio de otra sección");
            before = now;
        }
        helper.assertTrue(CreativeSection.of(ModItems.MEGANEURA_SPAWN_EGG.get()) == CreativeSection.CREATURES, "El huevo de Meganeura no está con las criaturas");
        for (CreativeSection section : CreativeSection.values()) {
            helper.assertTrue(!section.icon().isEmpty(), "No tiene dibujo " + section);
        }
        helper.succeed();
    }
}
