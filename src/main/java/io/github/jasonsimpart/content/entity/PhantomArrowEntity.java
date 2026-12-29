package io.github.jasonsimpart.content.entity;

import io.github.jasonsimpart.mixin.minecraft.AbstractArrowAccessor;
import io.github.jasonsimpart.registry.ModEntities;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public class PhantomArrowEntity extends AbstractArrow {
    private static final EntityDataAccessor<Float> PHANTOM_ARROW_DAMAGE = SynchedEntityData.defineId(PhantomArrowEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> PHANTOM_ARROW_TRIGGER = SynchedEntityData.defineId(PhantomArrowEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> PHANTOM_ARROW_IMMU = SynchedEntityData.defineId(PhantomArrowEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> PHANTOM_ARROW_TICK = SynchedEntityData.defineId(PhantomArrowEntity.class, EntityDataSerializers.INT);
    private static final byte PIERCE_LEVEL = 64;

    private int phantomTickCount;

    public PhantomArrowEntity(EntityType<? extends PhantomArrowEntity> entityType, Level level) {
        super(entityType, level);
        initArrow();
    }

    public PhantomArrowEntity(Level level, LivingEntity shooter) {
        super(ModEntities.PHANTOM_ARROW.get(), shooter, level, ItemStack.EMPTY, ItemStack.EMPTY);
        initArrow();
    }

    public PhantomArrowEntity(Level level, double x, double y, double z) {
        super(ModEntities.PHANTOM_ARROW.get(), x, y, z, level, ItemStack.EMPTY, ItemStack.EMPTY);
        initArrow();
    }

    private void initArrow() {
        setNoGravity(true);
        ((AbstractArrowAccessor) this).createdelightcore$setPierceLevel(PIERCE_LEVEL);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PHANTOM_ARROW_IMMU, false);
        builder.define(PHANTOM_ARROW_TICK, 10);
        builder.define(PHANTOM_ARROW_DAMAGE, 2.0F);
        builder.define(PHANTOM_ARROW_TRIGGER, true);
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return ItemStack.EMPTY;
    }

    @Override
    protected ItemStack getPickupItem() {
        return ItemStack.EMPTY;
    }

    @Override
    public void tick() {
        if (phantomTickCount++ == getPhantomArrowTick()) {
            setDeltaMovement(getDeltaMovement().scale(200.0D));
        }
        super.tick();
        if (inGround || phantomTickCount > getPhantomArrowTick() + 100) {
            discard();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult entityHitResult) {
        Vec3 motion = getDeltaMovement();
        super.onHitEntity(entityHitResult);
        if (isAlive()) {
            setDeltaMovement(motion);
        }
    }

    public float getPhantomArrowDamage() {
        return entityData.get(PHANTOM_ARROW_DAMAGE);
    }

    public void setPhantomArrowDamage(float damage) {
        entityData.set(PHANTOM_ARROW_DAMAGE, damage);
    }

    public boolean getPhantomArrowImmu() {
        return entityData.get(PHANTOM_ARROW_IMMU);
    }

    public boolean getPhantomArrowTrigger() {
        return entityData.get(PHANTOM_ARROW_TRIGGER);
    }

    public int getPhantomArrowTick() {
        return entityData.get(PHANTOM_ARROW_TICK);
    }

    public void setPhantomArrowTick(int tick) {
        entityData.set(PHANTOM_ARROW_TICK, tick);
    }

    public void setPhantomArrowTrigger(boolean trigger) {
        entityData.set(PHANTOM_ARROW_TRIGGER, trigger);
    }

    public void setPhantomArrowImmu(boolean immu) {
        entityData.set(PHANTOM_ARROW_IMMU, immu);
    }
}
