package com.qwert04ek.yourgirlfriend;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class GirlfriendEntity extends TamableAnimal {
    private static final EntityDataAccessor<Integer> AFFECTION = SynchedEntityData.defineId(GirlfriendEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> GF_NAME = SynchedEntityData.defineId(GirlfriendEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Boolean> STAYING = SynchedEntityData.defineId(GirlfriendEntity.class, EntityDataSerializers.BOOLEAN);

    private long lastGiftTick = -99999L;
    private long lastChatGainTick = -99999L;
    private long lastSpontaneousTick = 0L;
    private boolean wasNight = false;

    public GirlfriendEntity(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
        this.setTame(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return TamableAnimal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.34D)
                .add(Attributes.ATTACK_DAMAGE, 6.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(AFFECTION, 5);
        this.entityData.define(GF_NAME, "Лера");
        this.entityData.define(STAYING, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.2D, true));
        this.goalSelector.addGoal(4, new FollowOwnerGoal(this, 1.1D, 4.0F, 2.0F, false));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.9D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        this.targetSelector.addGoal(3, new HurtByTargetGoal(this));
    }

    public int getAffection() {
        return this.entityData.get(AFFECTION);
    }

    public void addAffection(int delta) {
        this.entityData.set(AFFECTION, Math.max(0, Math.min(150, getAffection() + delta)));
        updateNameTag();
    }

    public void tryGainChatAffection() {
        long now = this.level().getGameTime();
        if (now - lastChatGainTick >= 600L) { // +1% за живое общение не чаще раза в 30 сек
            lastChatGainTick = now;
            addAffection(1);
        }
    }

    public String getGirlfriendName() {
        return this.entityData.get(GF_NAME);
    }

    public void setStaying(boolean stay) {
        this.entityData.set(STAYING, stay);
        this.setOrderedToSit(stay);
    }

    public String getRelationshipTitle() {
        int a = getAffection();
        if (a > 100) return "§d§l♥ Любовь переполняет её";
        if (a >= 75) return "§dВторая половинка";
        if (a >= 50) return "§aБлизкая подруга";
        if (a >= 25) return "§eЗнакомая";
        return "§7Незнакомка";
    }

    public void updateNameTag() {
        this.setCustomName(Component.literal("§f" + getGirlfriendName() + " §7[" + getRelationshipTitle() + " §f" + getAffection() + "%§7]"));
        this.setCustomNameVisible(true);
    }

    @Override
    public boolean killedEntity(ServerLevel level, LivingEntity victim) {
        // Победа над врагом в бою повышает доверие!
        addAffection(1);
        return super.killedEntity(level, victim);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // Если сам игрок случайно ударил Леру — она обижается!
        if (source.getEntity() instanceof Player && amount > 0.5F) {
            addAffection(-4);
            if (!this.level().isClientSide && source.getEntity() instanceof ServerPlayer sp) {
                sp.displayClientMessage(Component.literal("§c[" + getGirlfriendName() + "]: Ай! Ты чего дерёшься?! (-4% доверия)"), true);
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && this.tickCount % 40 == 0) {
            updateNameTag();

            if (this.getOwner() instanceof ServerPlayer owner && this.distanceTo(owner) < 20.0F) {
                long now = this.level().getGameTime();

                // Медленный рост доверия просто за то, что вы путешествуете вместе (раз в 2 минуты)
                if (this.tickCount % 2400 == 0) {
                    addAffection(1);
                }

                // Боевой режим «Ярость ради тебя» на >100% если у игрока меньше 3 сердец!
                if (getAffection() > 100 && owner.getHealth() < 6.0F) {
                    this.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 80, 2, false, false));
                    this.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 80, 1, false, false));
                    this.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 80, 0, false, false));
                    if (this.level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 1.0, this.getZ(), 8, 0.3, 0.5, 0.3, 0.02);
                    }
                }

                // Живая инициатива Леры (раз в 90 секунд при важных событиях)
                if (now - lastSpontaneousTick > 1800L) {
                    boolean isNight = !this.level().isDay();
                    List<Creeper> creepers = this.level().getEntitiesOfClass(Creeper.class, this.getBoundingBox().inflate(8.0));

                    if (!creepers.isEmpty()) {
                        lastSpontaneousTick = now;
                        GeminiBrain.askGirlfriend(owner, this, "Рядом подкрался крипер! Предупреди игрока!", true);
                    } else if (owner.getHealth() <= 6.0F) {
                        lastSpontaneousTick = now;
                        GeminiBrain.askGirlfriend(owner, this, "У игрока осталось очень мало здоровья, он сильно ранен!", true);
                    } else if (isNight && !wasNight) {
                        lastSpontaneousTick = now;
                        GeminiBrain.askGirlfriend(owner, this, "Только что наступила ночь и стало темно.", true);
                    }
                    wasNight = isNight;
                }
            }
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (this.level().isClientSide) return InteractionResult.SUCCESS;

        if (this.getOwnerUUID() == null) {
            this.tame(player);
        }

        // Если переименовали биркой — запоминаем новое имя!
        if (stack.is(Items.NAME_TAG) && stack.hasCustomHoverName()) {
            this.entityData.set(GF_NAME, stack.getHoverName().getString());
            if (!player.getAbilities().instabuild) stack.shrink(1);
            updateNameTag();
            player.displayClientMessage(Component.literal("§d♥ Теперь её зовут §f" + getGirlfriendName()), true);
            return InteractionResult.SUCCESS;
        }

        // Лечение Леры едой, если у неё неполное здоровье (+2% доверия за заботу!)
        if (stack.isEdible() && this.getHealth() < this.getMaxHealth()) {
            float heal = stack.getFoodProperties(this) != null ? stack.getFoodProperties(this).getNutrition() : 4.0F;
            this.heal(heal);
            if (!player.getAbilities().instabuild) stack.shrink(1);
            addAffection(2);
            spawnHearts(6);
            this.playSound(SoundEvents.GENERIC_EAT, 1.0F, 1.1F);
            player.displayClientMessage(Component.literal("§a♥ Ты покормил " + getGirlfriendName() + "! Здоровье восстановлено (+2% доверия)"), true);
            return InteractionResult.SUCCESS;
        }

        // Честная система подарков (кулдаун 3 минуты, чтобы нельзя было нафармить за 10 секунд!)
        if (!stack.isEmpty()) {
            int giftBonus = 0;
            if (stack.is(Items.POPPY) || stack.is(Items.DANDELION) || stack.is(Items.PINK_TULIP)) giftBonus = 2;
            else if (stack.is(Items.CAKE) || stack.is(Items.COOKIE) || stack.is(Items.GOLDEN_APPLE)) giftBonus = 4;
            else if (stack.is(Items.DIAMOND) || stack.is(Items.EMERALD)) giftBonus = 6;

            if (giftBonus > 0) {
                long now = this.level().getGameTime();
                if (now - lastGiftTick < 3600L) {
                    player.displayClientMessage(Component.literal("§e[" + getGirlfriendName() + "]: Спасибо, но мне не нужны одни подарки... Побудь лучше рядом и поговори со мной!"), true);
                    return InteractionResult.SUCCESS;
                }
                lastGiftTick = now;
                if (!player.getAbilities().instabuild) stack.shrink(1);
                addAffection(giftBonus);
                spawnHearts(10);
                this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.3F);
                player.displayClientMessage(Component.literal("§d♥ " + getGirlfriendName() + " искренне обрадовалась подарку! Доверие: §e" + getAffection() + "%"), true);
                return InteractionResult.SUCCESS;
            }
        }

        if (player.isShiftKeyDown()) {
            setStaying(!this.entityData.get(STAYING));
            player.displayClientMessage(Component.literal(this.entityData.get(STAYING) ? "§e" + getGirlfriendName() + " ждёт тебя здесь." : "§a" + getGirlfriendName() + " идёт за тобой!"), true);
            return InteractionResult.SUCCESS;
        }

        int love = getAffection();
        if (love < 25) {
            player.displayClientMessage(Component.literal("§7[" + getGirlfriendName() + "]: Эй, соблюдай дистанцию! Мы почти не знакомы (нужно 25%+)."), true);
        } else if (love < 50) {
            player.removeEffect(MobEffects.DIG_SLOWDOWN);
            spawnHearts(5);
            player.displayClientMessage(Component.literal("§e✦ Вы погладили " + getGirlfriendName() + " по голове! Она смущённо улыбнулась."), true);
        } else if (love < 75) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 0));
            spawnHearts(10);
            player.displayClientMessage(Component.literal("§a♥ Вы тепло обняли " + getGirlfriendName() + "! Получена Защита."), true);
        } else {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 900, 0));
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 300, 1));
            spawnHearts(18);
            player.displayClientMessage(Component.literal("§d§l♥ Нежный поцелуй с " + getGirlfriendName() + "! Получены Сила и Регенерация!"), true);
        }
        return InteractionResult.SUCCESS;
    }

    private void spawnHearts(int count) {
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 1.5, this.getZ(), count, 0.4, 0.4, 0.4, 0.1);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Affection", getAffection());
        tag.putString("GfName", getGirlfriendName());
        tag.putBoolean("Staying", this.entityData.get(STAYING));
        tag.putLong("LastGift", lastGiftTick);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Affection")) this.entityData.set(AFFECTION, tag.getInt("Affection"));
        if (tag.contains("GfName")) this.entityData.set(GF_NAME, tag.getString("GfName"));
        if (tag.contains("Staying")) setStaying(tag.getBoolean("Staying"));
        if (tag.contains("LastGift")) lastGiftTick = tag.getLong("LastGift");
        updateNameTag();
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return null;
    }
}
