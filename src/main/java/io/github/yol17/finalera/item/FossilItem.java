package io.github.yol17.finalera.item;

import io.github.yol17.finalera.entity.Species;
import io.github.yol17.finalera.fossil.BoneCondition;
import io.github.yol17.finalera.fossil.FossilBone;
import io.github.yol17.finalera.registry.ModDataComponents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;

/** Hueso suelto o enyesado: muestra qué pieza es y en qué estado está. */
public class FossilItem extends Item {
    /** Nulo en los objetos que guardan la especie como dato. */
    @Nullable
    private final Species species;

    @Nullable
    private final FossilBone bone;

    public FossilItem(@Nullable Species species, @Nullable FossilBone bone, Properties properties) {
        super(properties);
        this.species = species;
        this.bone = bone;
    }

    public FossilItem(Properties properties) {
        this(null, null, properties);
    }

    /** La pieza suelta que es, o nulo si está enyesada o rota. */
    @Nullable
    public FossilBone bone() {
        return bone;
    }

    public Species speciesOf(ItemStack stack) {
        return species != null ? species : stack.getOrDefault(ModDataComponents.SPECIES.get(), Species.GASPARINISAURA);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        FossilBone bone = stack.get(ModDataComponents.BONE.get());
        if (bone != null) {
            tooltip.add(Component.translatable("item.finalera." + speciesOf(stack).getSerializedName() + "_" + bone.getSerializedName())
                    .withStyle(ChatFormatting.GRAY));
        } else if (species == null) {
            // Un fósil roto solo permite saber de qué animal era.
            tooltip.add(speciesOf(stack).displayName().copy().withStyle(ChatFormatting.GRAY));
            return;
        }
        BoneCondition condition = stack.getOrDefault(ModDataComponents.CONDITION.get(), BoneCondition.INTACT);
        tooltip.add(Component.translatable("condition.finalera." + condition.getSerializedName())
                .withStyle(condition == BoneCondition.INTACT ? ChatFormatting.GREEN : ChatFormatting.GOLD));
    }
}
