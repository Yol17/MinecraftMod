package io.github.yol17.finalera.item;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.Dinosaur;
import io.github.yol17.finalera.entity.ThrownDart;
import io.github.yol17.finalera.registry.ModDataComponents;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.titan.Titan;
import io.github.yol17.finalera.titan.TitanPart;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Un dardo hueco con punta de púa de milpiés: saca sangre de un animal salvaje. A mano, mucha; tirado, poca. */
public class DnaDartItem extends Item {
    /** Cuánta sangre da cada manera, de 100. */
    public static final int BY_HAND = 40;
    public static final int THROWN = 15;
    /** Un mismo animal se puede pinchar una vez por día. */
    private static final int REST = 24000;
    private static final String NEXT = "finalera_blood";

    public DnaDartItem(Properties properties) {
        super(properties);
    }

    /**
     * Le saca sangre, si se puede. Si no, le explica por qué al jugador.
     *
     * @return el dardo lleno, o vacío si no sirvió
     */
    public static ItemStack draw(Entity target, Player who, int amount, DamageSource sting) {
        String no = refusal(target);
        if (no != null) {
            if (who != null) {
                who.displayClientMessage(Component.translatable("message.finalera." + no), true);
            }
            return ItemStack.EMPTY;
        }
        LivingEntity animal = (LivingEntity) target;
        animal.getPersistentData().putLong(NEXT, animal.level().getGameTime() + REST);
        ItemStack blood = ModItems.BLOOD_DART.toStack();
        blood.set(ModDataComponents.ANIMAL.get(), BuiltInRegistries.ENTITY_TYPE.getKey(animal.getType()));
        blood.set(ModDataComponents.GENOME.get(), amount);
        if (who != null) {
            who.displayClientMessage(Component.translatable("message.finalera.dart_done", animal.getType().getDescription(), amount), true);
        }
        // Pincha y lo enoja, pero no mata a los más chicos.
        if (animal.getHealth() > 2.0F) {
            animal.hurt(sting, 1.0F);
        } else if (who != null) {
            animal.setLastHurtByMob(who);
        }
        return blood;
    }

    private static String refusal(Entity target) {
        if (target instanceof Titan || target instanceof TitanPart) {
            return "dart_titan";
        }
        ResourceLocation type = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType());
        if (!(target instanceof LivingEntity animal) || !type.getNamespace().equals(FinalEra.MOD_ID)) {
            return "dart_wrong";
        }
        if (animal instanceof Dinosaur dinosaur && dinosaur.isClone()) {
            return "dart_clone";
        }
        return animal.getPersistentData().getLong(NEXT) > animal.level().getGameTime() ? "dart_dry" : null;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!player.level().isClientSide) {
            ItemStack blood = draw(target, player, BY_HAND, player.damageSources().playerAttack(player));
            if (!blood.isEmpty()) {
                player.level().playSound(null, target.blockPosition(), SoundEvents.BEE_STING, SoundSource.PLAYERS, 0.8F, 0.8F);
                player.getItemInHand(hand).consume(1, player);
                player.getInventory().placeItemBackInInventory(blood);
            }
        }
        // Aunque no sirva: si no, el juego lo toma como que se quiere tirar.
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        level.playSound(null, player.blockPosition(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 0.6F, 1.5F);
        player.getCooldowns().addCooldown(this, 15);
        if (!level.isClientSide) {
            ThrownDart dart = new ThrownDart(level, player);
            dart.setItem(stack);
            dart.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.9F, 0.5F);
            level.addFreshEntity(dart);
        }
        stack.consume(1, player);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.finalera.dna_dart").withStyle(ChatFormatting.GRAY));
    }
}
