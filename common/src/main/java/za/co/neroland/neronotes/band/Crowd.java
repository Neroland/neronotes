package za.co.neroland.neronotes.band;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import za.co.neroland.neronotes.NeroNotesCommon;
import za.co.neroland.neronotes.config.NeroNotesConfig;

/**
 * The listeners of one concert: whoever is near and likes music walks over, faces the stage and bobs to the beat, and
 * walks home at the end. Nobody is spawned or teleported and no chunk is loaded. All of it is memory only.
 */
final class Crowd {

    private static final TagKey<EntityType<?>> AUDIENCE = tag("audience");
    /** Those of the audience who come only in the evening. */
    private static final TagKey<EntityType<?>> EVENING_AUDIENCE = tag("evening_audience");

    private static final int LOOK_TICKS = 10;
    private static final int A_LOOK = 2;
    private static final float WALK = 0.6F;
    private static final double BOB = 0.2;
    /** Whoever can't get there in this time goes back to what they did. */
    private static final int LONGEST_WALK_TICKS = 600;
    private static final double HOME = 3;
    private static final int REST_TICKS = 1200;
    /** How far somebody may be pushed before they walk back to their place. */
    private static final double PUSHED = 2;

    private static final class Listener {
        private final BlockPos home;
        private final double distance;
        private final long since;
        private boolean there;

        private Listener(BlockPos home, double distance, long since) {
            this.home = home;
            this.distance = distance;
            this.since = since;
        }
    }

    private final ServerLevel level;
    private final BlockPos stage;
    private final Map<UUID, Listener> listeners = new LinkedHashMap<>();
    /** On their way back, each with where to and since when. */
    private final Map<UUID, Listener> leaving = new HashMap<>();
    private final Map<UUID, Integer> resting = new HashMap<>();
    private int ticks;
    private long bob;

    Crowd(ServerLevel level, BlockPos stage) {
        this.level = level;
        this.stage = stage;
    }

    private static TagKey<EntityType<?>> tag(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(NeroNotesCommon.MOD_ID, name));
    }

    /** How many stand at the stage by now. */
    int size() {
        int there = 0;
        for (Listener listener : listeners.values()) {
            there += listener.there ? 1 : 0;
        }
        return there;
    }

    boolean has(UUID mob) {
        return listeners.containsKey(mob) || leaving.containsKey(mob);
    }

    /**
     * @param front how far from the desk the first row stands
     * @param most  how many may listen at this applause
     * @param bobs  the running number of the beat they bob to
     */
    void tick(double front, int most, long bobs, boolean happy) {
        boolean look = ticks++ % LOOK_TICKS == 0;
        boolean beat = bobs != bob && bobs > 0;
        bob = bobs;
        if (look) {
            resting.values().removeIf(until -> until <= ticks);
            thin(most);
            if (listeners.size() < most) {
                invite(front, Math.min(A_LOOK, most - listeners.size()));
            }
        }
        int number = 0;
        Iterator<Map.Entry<UUID, Listener>> all = listeners.entrySet().iterator();
        while (all.hasNext()) {
            Map.Entry<UUID, Listener> entry = all.next();
            Listener listener = entry.getValue();
            number++;
            if (!(level.getEntity(entry.getKey()) instanceof Mob mob) || !mob.isAlive()) {
                all.remove();
                continue;
            }
            if (look && !free(mob) || !listener.there && ticks - listener.since > LONGEST_WALK_TICKS) {
                resting.put(entry.getKey(), ticks + REST_TICKS);
                all.remove();
                continue;
            }
            attend(mob, listener, look);
            if (beat && listener.there && mob.onGround() && (number + bobs) % 2 == 0) {
                Vec3 motion = mob.getDeltaMovement();
                mob.setDeltaMovement(motion.x, BOB, motion.z);
                if (happy && level.getRandom().nextInt(4) == 0) {
                    level.sendParticles(ParticleTypes.NOTE, mob.getX(), mob.getEyeY() + 0.6, mob.getZ(), 1, 0.2, 0.1, 0.2, 1);
                }
            }
        }
    }

    /** Sees those who left on their way home. Runs on after the concert, until the last one is there. */
    void walkHome() {
        leaving.entrySet().removeIf(entry -> {
            Listener listener = entry.getValue();
            if (!(level.getEntity(entry.getKey()) instanceof Mob mob) || !free(mob) || trading(mob)
                    || mob.blockPosition().closerThan(listener.home, HOME)
                    || level.getGameTime() - listener.since > LONGEST_WALK_TICKS) {
                return true;
            }
            if (level.getGameTime() % LOOK_TICKS == 0) {
                walk(mob, listener.home, 1);
            }
            return false;
        });
    }

    boolean gone() {
        return listeners.isEmpty() && leaving.isEmpty();
    }

    private static boolean trading(Mob mob) {
        return mob instanceof Merchant merchant && merchant.getTradingPlayer() != null;
    }

    /** Listens, or walks to the stage. */
    private void attend(Mob mob, Listener listener, boolean look) {
        double x = mob.getX() - stage.getX() - 0.5;
        double z = mob.getZ() - stage.getZ() - 0.5;
        double away = Math.sqrt(x * x + z * z);
        listener.there = away <= listener.distance + (listener.there ? PUSHED : 0);
        if (trading(mob)) {
            return;
        }
        if (!listener.there) {
            if (look) {
                walk(mob, stage, (int) listener.distance - 1);
            }
            return;
        }
        if (remembers(mob, MemoryModuleType.WALK_TARGET)) {
            mob.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        }
        mob.getNavigation().stop();
        if (remembers(mob, MemoryModuleType.LOOK_TARGET)) {
            mob.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(stage.above()));
        } else {
            mob.getLookControl().setLookAt(stage.getX() + 0.5, stage.getY() + 1.6, stage.getZ() + 0.5);
        }
    }

    private static boolean remembers(Mob mob, MemoryModuleType<?> memory) {
        return mob.getBrain().checkMemory(memory, MemoryStatus.REGISTERED);
    }

    private static void walk(Mob mob, BlockPos to, int near) {
        if (remembers(mob, MemoryModuleType.WALK_TARGET)) {
            mob.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(to, WALK, near));
        } else {
            mob.getNavigation().moveTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5, 1);
        }
    }

    /** The last to come are the first to go when the applause drops. */
    private void thin(int most) {
        List<UUID> ids = new ArrayList<>(listeners.keySet());
        for (int i = ids.size() - 1; i >= 0 && i >= most; i--) {
            resting.put(ids.get(i), ticks + REST_TICKS);
            home(ids.get(i), listeners.remove(ids.get(i)));
        }
    }

    private void invite(double front, int more) {
        int range = NeroNotesConfig.CONCERT_RANGE.get();
        Vec3 centre = Vec3.atCenterOf(stage);
        List<Mob> near = level.getEntitiesOfClass(Mob.class, new AABB(stage).inflate(range, 8, range),
                mob -> !listeners.containsKey(mob.getUUID()) && !leaving.containsKey(mob.getUUID()) && !resting.containsKey(mob.getUUID())
                        && mob.distanceToSqr(centre) <= (double) range * range && free(mob)
                        && Stages.live().stream().noneMatch(other -> other.hears(mob.getUUID())));
        near.sort(Comparator.comparingDouble(mob -> mob.distanceToSqr(centre)));
        for (Mob mob : near.subList(0, Math.min(more, near.size()))) {
            listeners.put(mob.getUUID(), new Listener(mob.blockPosition(), CrowdRules.distance(front, listeners.size()), ticks));
        }
    }

    /** Likes music and has time: not asleep, led, riding, fleeing or due in bed. */
    private boolean free(Mob mob) {
        if (!is(mob, AUDIENCE) || !mob.isAlive() || mob.isNoAi() || mob.isSleeping() || mob.isPassenger()
                || mob.isLeashed() || mob.getTarget() != null) {
            return false;
        }
        if (is(mob, EVENING_AUDIENCE) && !CrowdRules.evening(time())) {
            return false;
        }
        return !mob.getBrain().isActive(Activity.REST) && !mob.getBrain().isActive(Activity.PANIC)
                && !mob.getBrain().isActive(Activity.HIDE) && !mob.getBrain().isActive(Activity.RAID);
    }

    private static boolean is(Entity entity, TagKey<EntityType<?>> tag) {
        //? if >=26.1 {
        return entity.typeHolder().is(tag);
        //?} else {
        /*return entity.getType().is(tag);
        *///?}
    }

    /** The time of day. A world without a day clock throws on 26.x, so the game time stands in there. */
    private long time() {
        //? if >=26.1 {
        try {
            return level.getDefaultClockTime();
        } catch (RuntimeException noClock) {
            return level.getGameTime();
        }
        //?} else {
        /*return level.getDayTime();
        *///?}
    }

    /** Everybody walks back to where they came from. */
    void goHome() {
        listeners.forEach(this::home);
        listeners.clear();
        resting.clear();
    }

    private void home(UUID id, Listener listener) {
        leaving.put(id, new Listener(listener.home, 0, level.getGameTime()));
    }

    /** Forgets everybody and touches nothing, so it is safe while a chunk unloads. */
    void forget() {
        listeners.clear();
        leaving.clear();
        resting.clear();
    }
}
