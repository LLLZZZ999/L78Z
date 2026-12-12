package io.github.l78z.armor;

import io.github.l78z.L78Z;
import io.github.l78z.L78ZConfig;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid = L78Z.ID)
public final class AshenGoldSet {
    private static final String STATE = "l78z:ashen_gold";
    private static final String WARD_UNTIL = "ward_until";
    private static final String WARD_READY = "ward_ready";
    private static final String LAST_SPIKE = "last_spike";
    private static final String LEGACY_SPIKES_READY = "spikes_ready";
    private static final String VULNERABLE_UNTIL = "l78z:ashen_gold_vulnerable_until";
    private static final int WARD_DURATION = 5 * 20;
    private static final int WARD_COOLDOWN = 3 * 20;
    private static final int SPIKE_COOLDOWN = 15 * 20;
    private static final int LEGACY_SPIKE_COOLDOWN = 60 * 20;
    private static final int VULNERABILITY_DURATION = 30 * 20;
    private static final float SPIKE_THRESHOLD = 12.0F;
    private static final float SPIKE_DAMAGE = 4.0F;
    private static final int MAX_SPIKE_TARGETS = 6;
    private static final ResourceKey<DamageType> SPIKE_DAMAGE_TYPE = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(L78Z.ID, "ashen_gold_spikes"));
    private static final DustParticleOptions WARD_PARTICLE =
            new DustParticleOptions(new Vector3f(1.0F, 0.78F, 0.2F), 0.65F);

    private AshenGoldSet() {}

    private static boolean hasFullSet(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator()
                && player.getItemBySlot(EquipmentSlot.HEAD).is(L78Z.ASHEN_GOLD_HELMET.get())
                && player.getItemBySlot(EquipmentSlot.CHEST).is(L78Z.ASHEN_GOLD_CHESTPLATE.get())
                && player.getItemBySlot(EquipmentSlot.LEGS).is(L78Z.ASHEN_GOLD_LEGGINGS.get())
                && player.getItemBySlot(EquipmentSlot.FEET).is(L78Z.ASHEN_GOLD_BOOTS.get());
    }

    public static boolean canEarnWard(ServerPlayer player, LivingEntity target) {
        if (!L78ZConfig.SERVER.ashenGoldSetEffects()) {
            return false;
        }
        boolean enemy = target instanceof Enemy
                || target instanceof Player defender && defender != player && player.canHarmPlayer(defender);
        if (!enemy || !hasFullSet(player)) {
            return false;
        }
        CompoundTag saved = state(player);
        return saved == null || saved.getLong(WARD_READY) <= clock(player.serverLevel());
    }

    public static void grantWard(ServerPlayer player, LivingEntity target) {
        if (canEarnWard(player, target)) {
            long ends = clock(player.serverLevel()) + WARD_DURATION;
            CompoundTag state = writableState(player);
            state.putLong(WARD_UNTIL, ends);
            state.putLong(WARD_READY, ends + WARD_COOLDOWN);
            showWard(player);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity target = event.getEntity();
        if (!L78ZConfig.SERVER.ashenGoldSetEffects() || !(target.level() instanceof ServerLevel level)
                || !(event.getAmount() > 0.0F)) {
            return;
        }

        long now = clock(level);
        if (target instanceof ServerPlayer player && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            CompoundTag state = state(player);
            if (state != null && state.getLong(WARD_UNTIL) > now) {
                endWard(state, now);
                if (hasFullSet(player)) {
                    event.setCanceled(true);
                    return;
                }
            }
        }

        float damage = event.getAmount();
        if (event.getSource().getEntity() instanceof ServerPlayer attacker
                && (event.getSource().is(DamageTypes.PLAYER_ATTACK) || isProjectile(event.getSource()))
                && hasFullSet(attacker)) {
            damage *= 1.0F + Mth.clamp(1.0F - attacker.getHealth() / attacker.getMaxHealth(), 0.0F, 0.5F);
        }
        if (target.getPersistentData().getLong(VULNERABLE_UNTIL) > now) {
            damage *= 1.2F;
        }
        event.setAmount(damage);
    }

    public static void afterDamage(LivingEntity target, DamageSource source, float healthBefore, float absorptionBefore) {
        boolean tookDamage = target.getHealth() < healthBefore || target.getAbsorptionAmount() < absorptionBefore;
        if (!tookDamage || !L78ZConfig.SERVER.ashenGoldSetEffects()) {
            return;
        }
        if (source.getEntity() instanceof ServerPlayer attacker && isProjectile(source)) {
            grantWard(attacker, target);
        }
        if (target instanceof ServerPlayer player && player.getHealth() <= SPIKE_THRESHOLD && hasFullSet(player)) {
            long now = clock(player.serverLevel());
            CompoundTag saved = state(player);
            // Older saves stored the end of the original cooldown.
            long lastSpike = -LEGACY_SPIKE_COOLDOWN;
            if (saved != null) {
                lastSpike = saved.contains(LAST_SPIKE, Tag.TAG_LONG) ? saved.getLong(LAST_SPIKE)
                        : saved.getLong(LEGACY_SPIKES_READY) - LEGACY_SPIKE_COOLDOWN;
            }
            if (now - lastSpike >= SPIKE_COOLDOWN) {
                releaseSpikes(player, now);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || !L78ZConfig.SERVER.ashenGoldSetEffects()) {
            return;
        }
        CompoundTag saved = state(player);
        if (saved == null) {
            return;
        }
        long now = clock(player.serverLevel());
        if (saved.getLong(WARD_UNTIL) > now) {
            if (!hasFullSet(player)) {
                endWard(saved, now);
            } else if (player.tickCount % 4 == 0) {
                showWard(player);
            }
        }
    }

    public static boolean isProjectile(DamageSource source) {
        return source.getDirectEntity() instanceof Projectile && source.is(DamageTypeTags.IS_PROJECTILE);
    }

    private static void endWard(CompoundTag state, long now) {
        state.remove(WARD_UNTIL);
        state.putLong(WARD_READY, now + WARD_COOLDOWN);
    }

    @Nullable
    private static CompoundTag state(ServerPlayer player) {
        if (player.getPersistentData().get(Player.PERSISTED_NBT_TAG) instanceof CompoundTag persisted
                && persisted.get(STATE) instanceof CompoundTag saved) {
            return saved;
        }
        return null;
    }

    private static CompoundTag writableState(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        CompoundTag persisted = root.getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag state = persisted.getCompound(STATE);
        if (!persisted.contains(STATE, Tag.TAG_COMPOUND)) {
            persisted.put(STATE, state);
        }
        if (!root.contains(Player.PERSISTED_NBT_TAG, Tag.TAG_COMPOUND)) {
            root.put(Player.PERSISTED_NBT_TAG, persisted);
        }
        return state;
    }

    private static long clock(ServerLevel level) {
        return level.getServer().overworld().getGameTime();
    }

    private static void showWard(ServerPlayer player) {
        player.serverLevel().sendParticles(WARD_PARTICLE, player.getX(), player.getY(0.55), player.getZ(),
                5, player.getBbWidth() * 0.55, player.getBbHeight() * 0.30, player.getBbWidth() * 0.55, 0.01);
    }

    private static void releaseSpikes(ServerPlayer player, long now) {
        ServerLevel level = player.serverLevel();
        Vec3 chest = AshenGoldSpikes.chest(player);
        DamageSource source = new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(SPIKE_DAMAGE_TYPE), player);
        List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(AshenGoldSpikes.RANGE), target -> canTarget(player, target, source));
        nearby.sort(Comparator.comparingDouble(player::distanceToSqr));
        List<SpikeTarget> targets = new ArrayList<>(MAX_SPIKE_TARGETS);
        for (LivingEntity target : nearby) {
            Vec3 center = target.getBoundingBox().getCenter();
            Vec3 contact = target.getBoundingBox().clip(chest, center).orElse(center);
            if (contact.distanceToSqr(chest) < 1.0E-8) {
                contact = chest.add(0, 0.05, 0);
            }
            if (unobstructed(level, player, chest, contact)) {
                targets.add(new SpikeTarget(target, contact));
                if (targets.size() == MAX_SPIKE_TARGETS) {
                    break;
                }
            }
        }
        if (targets.isEmpty()) {
            return;
        }

        CompoundTag saved = writableState(player);
        saved.putLong(LAST_SPIKE, now);
        saved.remove(LEGACY_SPIKES_READY);
        AshenGoldSpikes.show(player, targets.stream().map(SpikeTarget::contact).toList());
        for (SpikeTarget hit : targets) {
            LivingEntity target = hit.entity();
            if (target.hurt(source, SPIKE_DAMAGE)) {
                target.getPersistentData().putLong(VULNERABLE_UNTIL, now + VULNERABILITY_DURATION);
            }
        }
    }

    private static boolean canTarget(ServerPlayer player, LivingEntity target, DamageSource source) {
        if (target == player || !target.isAlive()
                || target.isInvulnerableTo(source) || player.distanceToSqr(target) > AshenGoldSpikes.RANGE * AshenGoldSpikes.RANGE) {
            return false;
        }
        if (target instanceof Player defender) {
            return !defender.isSpectator() && !defender.getAbilities().invulnerable && player.canHarmPlayer(defender);
        }
        return target instanceof Enemy && !player.isAlliedTo(target);
    }

    private record SpikeTarget(LivingEntity entity, Vec3 contact) {}

    private static boolean unobstructed(ServerLevel level, ServerPlayer player, Vec3 start, Vec3 end) {
        return level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
                .getType() == HitResult.Type.MISS;
    }
}
