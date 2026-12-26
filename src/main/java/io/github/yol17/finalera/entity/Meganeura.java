package io.github.yol17.finalera.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Libélula gigante: caza otros insectos en pleno vuelo y se posa en los troncos secos. A la gente la ignora, salvo que le pegue. */
public class Meganeura extends Mazothairos {
    public Meganeura(EntityType<? extends Meganeura> type, Level level) {
        super(type, level, "attack");
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 14.0).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FLYING_SPEED, 0.8).add(Attributes.ATTACK_DAMAGE, 3.0).add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.4, true));
        goalSelector.addGoal(3, new TrunkGoal(this, true, 260));
        goalSelector.addGoal(4, new WaterAvoidingRandomFlyingGoal(this, 1.0));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, WildAnimal.class, 260, true, false, prey -> prey instanceof Stenodictya || prey instanceof Arthrolycosa || prey.getClass() == Mazothairos.class));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (getTarget() instanceof Player && tickCount % 200 == 0) {
            setTarget(null);
            setLastHurtByMob(null);
        }
    }

    @Override
    public float getVoicePitch() {
        return 0.9F + (random.nextFloat() - 0.5F) * 0.2F;
    }

    @Override
    protected float getSoundVolume() {
        return 0.8F;
    }
}
