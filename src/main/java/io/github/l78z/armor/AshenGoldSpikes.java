package io.github.l78z.armor;

import com.mojang.math.Transformation;
import io.github.l78z.L78Z;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid = L78Z.ID)
public final class AshenGoldSpikes {
    static final double RANGE = 6.0;
    private static final double[] LENGTH_FRACTIONS = {0.0, 0.26, 0.49, 0.69, 0.86, 1.0};
    private static final float[] WIDTHS = {0.22F, 0.17F, 0.125F, 0.08F, 0.04F};
    private static final int SEGMENTS = WIDTHS.length;
    private static final int TICKS_PER_SEGMENT = 2;
    private static final int HOLD_TICKS = 6;
    private static final int GROWTH_TICKS = (SEGMENTS - 1) * TICKS_PER_SEGMENT;
    private static final int RETRACT_AT = GROWTH_TICKS + HOLD_TICKS;
    private static final int LIFETIME = RETRACT_AT + GROWTH_TICKS;
    private static final double WALL_CLEARANCE = 1.0 / 64.0;
    private static final Map<ServerLevel, List<Wave>> WAVES = new HashMap<>();

    private AshenGoldSpikes() {}

    static Vec3 chest(ServerPlayer player) {
        return new Vec3(player.getX(), player.getY(0.70), player.getZ());
    }

    static void show(ServerPlayer player, List<Vec3> contacts) {
        ServerLevel level = player.serverLevel();
        Wave wave = new Wave(player, contacts);
        wave.update(level, 1);
        WAVES.computeIfAbsent(level, ignored -> new ArrayList<>()).add(wave);
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) {
            return;
        }
        List<Wave> waves = WAVES.get(level);
        if (waves == null) {
            return;
        }
        waves.removeIf(wave -> wave.finishOrUpdate(level));
        if (waves.isEmpty()) {
            WAVES.remove(level);
        }
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        List<Wave> waves = WAVES.remove(event.getLevel());
        if (waves != null) {
            waves.forEach(Wave::discard);
        }
    }

    private static final class Wave {
        private final ServerPlayer player;
        private final long started;
        private final List<Vec3> contacts;
        private final Segment[][] displays;

        private Wave(ServerPlayer player, List<Vec3> contacts) {
            this.player = player;
            this.contacts = contacts;
            started = player.serverLevel().getGameTime();
            displays = new Segment[contacts.size()][SEGMENTS];
        }

        private boolean finishOrUpdate(ServerLevel level) {
            long age = level.getGameTime() - started;
            if (age >= LIFETIME || !player.isAlive() || player.isRemoved() || player.level() != level) {
                discard();
                return true;
            }
            int elapsed = (int) age;
            int visibleSegments = elapsed < RETRACT_AT
                    ? Math.min(SEGMENTS, 1 + elapsed / TICKS_PER_SEGMENT)
                    : SEGMENTS - 1 - (elapsed - RETRACT_AT) / TICKS_PER_SEGMENT;
            update(level, visibleSegments);
            return false;
        }

        private void update(ServerLevel level, int visibleSegments) {
            Vec3 chest = chest(player);
            for (int direction = 0; direction < contacts.size(); direction++) {
                Vec3 path = contacts.get(direction).subtract(chest);
                double pathLength = path.length();
                Vec3 axis = pathLength > 0.0 ? path.scale(1.0 / pathLength) : Vec3.ZERO;
                double distance = Math.min(pathLength, RANGE);
                double extended = distance * LENGTH_FRACTIONS[visibleSegments];
                Vec3 end = chest.add(axis.scale(extended));
                var obstruction = level.clip(new ClipContext(chest, end, ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE, player));
                double reach = obstruction.getType() == HitResult.Type.MISS
                        ? extended : chest.distanceTo(obstruction.getLocation()) - WALL_CLEARANCE;
                for (int i = SEGMENTS - 1; i >= 0; i--) {
                    double startDistance = distance * LENGTH_FRACTIONS[i];
                    float length = (float) (Math.min(distance * LENGTH_FRACTIONS[i + 1], reach) - startDistance);
                    Segment display = displays[direction][i];
                    if (length <= 0.0F) {
                        if (display != null) {
                            display.discard();
                            displays[direction][i] = null;
                        }
                        continue;
                    }
                    Vec3 start = chest.add(axis.scale(startDistance));
                    if (display == null || display.isRemoved()) {
                        display = new Segment(level, WIDTHS[i]);
                        display.update(start, axis, length);
                        if (level.addFreshEntity(display)) {
                            displays[direction][i] = display;
                        }
                    } else {
                        display.update(start, axis, length);
                    }
                }
            }
        }

        private void discard() {
            for (Segment[] direction : displays) {
                for (Segment display : direction) {
                    if (display != null) {
                        display.discard();
                    }
                }
            }
        }
    }

    private static final class Segment extends Display.BlockDisplay {
        private final CompoundTag displayData = new CompoundTag();
        private final float width;
        private Vec3 axis;
        private float length;

        private Segment(ServerLevel level, float width) {
            super(EntityType.BLOCK_DISPLAY, level);
            this.width = width;
            displayData.put("block_state", NbtUtils.writeBlockState(Blocks.OBSIDIAN.defaultBlockState()));
        }

        private void update(Vec3 start, Vec3 direction, float newLength) {
            setPos(start.x, start.y, start.z);
            if (newLength != length || !direction.equals(axis)) {
                axis = direction;
                length = newLength;
                Quaternionf rotation = new Quaternionf().rotationTo(0.0F, 0.0F, 1.0F,
                        (float) axis.x, (float) axis.y, (float) axis.z);
                Vector3f offset = new Vector3f(-width / 2.0F, -width / 2.0F, 0.0F).rotate(rotation);
                Transformation transform = new Transformation(offset, rotation, new Vector3f(width, width, length), null);
                displayData.put("transformation", Transformation.CODEC.encodeStart(NbtOps.INSTANCE, transform).result().orElseThrow());
                readAdditionalSaveData(displayData);
            }
        }

        @Override
        public boolean shouldBeSaved() {
            return false;
        }
    }
}
