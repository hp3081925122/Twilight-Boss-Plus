package com.twilightbossplus.common;

import com.twilightbossplus.TwilightBossPlus;
import com.twilightbossplus.config.GeneralConfig;
import com.twilightbossplus.network.BossNetwork;
import com.twilightbossplus.network.VfxPacket;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;

import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.hp.hpslib.entity.HpsCombatUtil;
import net.minecraft.world.phys.shapes.VoxelShape;

public abstract class BossBrain<E extends Mob> {
    protected final E mob;
    private final List<BossHazard> hazards = new ArrayList<>();
    private final List<BossHazard> pendingHazards = new ArrayList<>();
    private boolean tickingHazards;

    protected BossBrain(E mob) {
        this.mob = mob;
    }

    public E mob() {
        return this.mob;
    }

    public ServerLevel level() {
        return (ServerLevel) this.mob.level();
    }

    protected abstract double skillKnockback();

    protected abstract boolean isAlly(LivingEntity entity);

    protected void tickHazards() {
        this.tickingHazards = true;
        this.hazards.removeIf(hazard -> !hazard.tick(this));
        this.tickingHazards = false;
        if (!this.pendingHazards.isEmpty()) {
            TwilightBossPlus.debug("Boss {} queued {} hazards spawned during hazard tick", this.mob.getId(), this.pendingHazards.size());
            this.hazards.addAll(this.pendingHazards);
            this.pendingHazards.clear();
        }
    }

    public void addHazard(BossHazard hazard) {
        if (this.tickingHazards) {
            this.pendingHazards.add(hazard);
            return;
        }
        this.hazards.add(hazard);
    }

    protected void clearHazards() {
        this.hazards.clear();
        this.pendingHazards.clear();
    }

    protected void syncAwakened() {
        if (GeneralConfig.REQUIRE_TROPHY_ACTIVATION.get() && this.mob.tickCount % 40 == 0) {
            BossActivation.syncClient(this.mob);
        }
    }

    protected void applyModifier(Holder<Attribute> attribute, UUID id, String name, double amount, boolean keepRatio) {
        if (!this.mob.addTag("tbp_attr_" + id)) {
            return;
        }
        AttributeInstance instance = this.mob.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        var modifierId = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(TwilightBossPlus.MODID, id.toString());
        AttributeModifier existing = instance.getModifier(modifierId);
        if (existing != null && Math.abs(existing.amount() - amount) < 1.0E-6) {
            return;
        }
        float ratio = this.healthRatio();
        instance.removeModifier(modifierId);
        if (Math.abs(amount) > 1.0E-6) {
            instance.addPermanentModifier(new AttributeModifier(modifierId, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        if (keepRatio) {
            this.mob.setHealth(this.mob.getMaxHealth() * ratio);
        }
    }

    protected void applyTransient(Holder<Attribute> attribute, UUID id, String name, double amount) {
        AttributeInstance instance = this.mob.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        var modifierId = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(TwilightBossPlus.MODID, id.toString());
        instance.removeModifier(modifierId);
        if (amount > 0.0) {
            instance.addTransientModifier(new AttributeModifier(modifierId, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    public float healthRatio() {
        return HpsCombatUtil.healthRatio(this.mob);
    }

    @Nullable
    public LivingEntity target() {
        LivingEntity target = this.mob.getTarget();
        if (target == null || !target.isAlive() || target.isRemoved()) {
            return null;
        }
        if (target instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return null;
        }
        return target;
    }

    public double attack() {
        return HpsCombatUtil.attackDamage(this.mob, 0.0D);
    }

    // 统一按子类可覆写的 attack() 计算技能伤害，避免无 ATTACK_DAMAGE 属性的 Boss（如九头蛇、暮色恶魂）回退为 0 伤害
    public float scaledDamage(double multiplier) {
        if (!Double.isFinite(multiplier) || multiplier <= 0.0D) {
            return 0.0F;
        }
        double total = this.attack() * multiplier;
        if (!Double.isFinite(total) || total <= 0.0D) {
            return 0.0F;
        }
        return (float) Math.min(Float.MAX_VALUE, total);
    }

    public boolean damage(LivingEntity victim, double multiplier) {
        float amount = this.scaledDamage(multiplier);
        TwilightBossPlus.debug("Boss {} dealing skill damage {} (base={}, mult={}) to {}", this.mob.getId(), amount, this.attack(), multiplier, victim.getName().getString());
        return HpsCombatUtil.hurtEntity(victim, this.mob.damageSources().mobAttack(this.mob), amount);
    }

    public boolean damageNoKnockback(LivingEntity victim, double multiplier) {
        float amount = this.scaledDamage(multiplier);
        TwilightBossPlus.debug("Boss {} dealing no-knockback skill damage {} (base={}, mult={}) to {}", this.mob.getId(), amount, this.attack(), multiplier, victim.getName().getString());
        return HpsCombatUtil.hurtNoKnockback(victim, this.mob.damageSources().mobAttack(this.mob), amount);
    }

    public double knockScale(LivingEntity victim) {
        return this.skillKnockback() * HpsCombatUtil.knockbackResistFactor(victim);
    }

    public void knock(LivingEntity victim, double dirX, double dirZ, double horizontal, double vertical) {
        double scale = this.knockScale(victim);
        if (scale <= 0.0) {
            return;
        }
        double length = Math.sqrt(dirX * dirX + dirZ * dirZ);
        if (length < 1.0E-4) {
            float angle = this.mob.getRandom().nextFloat() * Mth.TWO_PI;
            dirX = Mth.cos(angle);
            dirZ = Mth.sin(angle);
            length = 1.0;
        }
        victim.push(dirX / length * horizontal * scale, vertical * scale, dirZ / length * horizontal * scale);
        victim.hurtMarked = true;
    }

    public void knockFrom(LivingEntity victim, Vec3 from, double horizontal, double vertical) {
        this.knock(victim, victim.getX() - from.x, victim.getZ() - from.z, horizontal, vertical);
    }

    public List<LivingEntity> victims(AABB box) {
        return this.level().getEntitiesOfClass(LivingEntity.class, box, this::isVictim);
    }

    public List<LivingEntity> victimsAround(Vec3 center, double radius, double height) {
        AABB box = new AABB(center.x - radius, center.y - height, center.z - radius, center.x + radius, center.y + height, center.z + radius);
        List<LivingEntity> result = new ArrayList<>();
        for (LivingEntity entity : this.victims(box)) {
            double dx = entity.getX() - center.x;
            double dz = entity.getZ() - center.z;
            if (dx * dx + dz * dz <= radius * radius) {
                result.add(entity);
            }
        }
        return result;
    }

    public List<LivingEntity> victimsOnSegment(Vec3 a, Vec3 b, double radius) {
        return HpsCombatUtil.findTargetsOnSegment(this.level(), this.mob, a, b, radius, e -> !this.isAlly(e));
    }

    private boolean isVictim(LivingEntity entity) {
        if (entity == this.mob || !entity.isAlive() || this.isAlly(entity)) {
            return false;
        }
        if (entity instanceof Player player) {
            return !player.isCreative() && !player.isSpectator();
        }
        return true;
    }

    public double groundY(double x, double z, double reference) {
        return HpsCombatUtil.findGroundY(this.level(), x, reference, z, 2, 10);
    }

    public Vec3 ground(Vec3 pos) {
        return new Vec3(pos.x, this.groundY(pos.x, pos.z, pos.y), pos.z);
    }

    public void send(int type, CompoundTag data) {
        BossNetwork.sendAround(this.mob, new VfxPacket(type, data));
    }

    public static void putVec(CompoundTag tag, String key, Vec3 vec) {
        tag.putDouble(key + "x", vec.x);
        tag.putDouble(key + "y", vec.y);
        tag.putDouble(key + "z", vec.z);
    }

    public void shake(Vec3 center, float strength, float radius, int duration) {
        CompoundTag data = new CompoundTag();
        putVec(data, "c", center);
        data.putFloat("s", strength);
        data.putFloat("r", radius);
        data.putInt("d", duration);
        this.send(VfxPacket.SHAKE, data);
    }
}
