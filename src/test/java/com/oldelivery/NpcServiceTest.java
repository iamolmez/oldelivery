package com.oldelivery;

import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Villager;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Dependency-light unit tests for NpcService's "exactly one NPC" guarantee.
 *
 * <p>Drives the package-private core routines ({@link NpcService#respawnAt} and
 * {@link NpcService#removeAll(java.util.Collection)}) with dynamic-proxy fakes of the
 * Bukkit world/entity surface, so no live server is required. The fakes model the two
 * things that previously caused NPC duplication: entities living in other worlds, and
 * entities saved in chunks that are not currently loaded.</p>
 */
public final class NpcServiceTest {
    private static final NamespacedKey KEY = new NamespacedKey("oldelivery", "delivery_npc");

    public static void main(String[] args) {
        int failures = 0;
        failures += run("repeated spawn at the same location keeps exactly one NPC", NpcServiceTest::testRepeatedSpawn);
        failures += run("moving to another world leaves exactly one NPC", NpcServiceTest::testWorldChange);
        failures += run("leftover NPC in an unloaded chunk is cleaned before respawn", NpcServiceTest::testUnloadedChunkLeftover);
        failures += run("removeAll clears tagged NPCs from every loaded world", NpcServiceTest::testRemoveAllAcrossWorlds);
        if (failures > 0) { System.out.println(failures + " NPC test(s) FAILED."); System.exit(1); }
        System.out.println("All NpcService tests passed.");
    }

    private static void testRepeatedSpawn() {
        FakeWorld fake = new FakeWorld("world");
        World world = fake.proxy();
        NpcService service = new NpcService(KEY);

        service.respawnAt(world, List.of(world), 0, 64, 0, 0, 0);
        check(tagged(fake.loaded) == 1, "expected 1 NPC after first spawn, got " + tagged(fake.loaded));
        Entity first = fake.loaded.get(0);

        service.respawnAt(world, List.of(world), 0, 64, 0, 0, 0);
        check(tagged(fake.loaded) == 1, "expected 1 NPC after second spawn, got " + tagged(fake.loaded));
        check(fake.spawns == 2, "expected 2 spawns total, got " + fake.spawns);
        check(fake.loaded.get(0) != first, "the NPC must be a fresh entity, not the old one");

        service.respawnAt(world, List.of(world), 0, 64, 0, 0, 0);
        check(tagged(fake.loaded) == 1, "expected exactly 1 NPC after three spawns, got " + tagged(fake.loaded));
    }

    private static void testWorldChange() {
        FakeWorld oldWorld = new FakeWorld("old");
        oldWorld.addLoadedNpc();
        FakeWorld newWorld = new FakeWorld("new");
        World oldProxy = oldWorld.proxy();
        World newProxy = newWorld.proxy();
        NpcService service = new NpcService(KEY);

        check(tagged(oldWorld.loaded) == 1, "setup: old world should hold 1 NPC");
        service.respawnAt(newProxy, List.of(oldProxy, newProxy), 10, 64, 10, 0, 0);
        check(tagged(oldWorld.loaded) == 0, "old world NPC must be removed, got " + tagged(oldWorld.loaded));
        check(tagged(newWorld.loaded) == 1, "new world must contain exactly 1 NPC, got " + tagged(newWorld.loaded));
    }

    private static void testUnloadedChunkLeftover() {
        FakeWorld fake = new FakeWorld("world");
        fake.addUnloadedNpc(); // NPC saved in a chunk that is not loaded yet (e.g. after a restart)
        World world = fake.proxy();
        NpcService service = new NpcService(KEY);

        check(tagged(fake.loaded) == 0, "setup: unloaded leftover must not be visible to getEntities()");
        service.respawnAt(world, List.of(world), 0, 64, 0, 0, 0);
        check(fake.chunkLoads >= 1, "the target chunk must be loaded before cleanup");
        check(tagged(fake.loaded) == 1, "expected exactly 1 NPC after cleanup + spawn, got " + tagged(fake.loaded));
        check(fake.unloaded.isEmpty(), "no NPC may remain in the unloaded chunk");
    }

    private static void testRemoveAllAcrossWorlds() {
        FakeWorld a = new FakeWorld("a");
        FakeWorld b = new FakeWorld("b");
        a.addLoadedNpc();
        b.addLoadedNpc();
        NpcService service = new NpcService(KEY);

        service.removeAll(List.of(a.proxy(), b.proxy()));
        check(tagged(a.loaded) == 0, "world a must be clean, got " + tagged(a.loaded));
        check(tagged(b.loaded) == 0, "world b must be clean, got " + tagged(b.loaded));
    }

    /** Fake world: getEntities() sees only {@link #loaded}; {@link #unloaded} models a saved, not-yet-loaded chunk. */
    private static final class FakeWorld {
        final String name;
        final List<Entity> loaded = new ArrayList<>();
        final List<Entity> unloaded = new ArrayList<>();
        int chunkLoads = 0;
        int spawns = 0;

        FakeWorld(String name) { this.name = name; }

        World proxy() {
            return (World) Proxy.newProxyInstance(NpcServiceTest.class.getClassLoader(), new Class<?>[]{World.class}, (proxy, method, args) -> {
                switch (method.getName()) {
                    case "getEntities": return new ArrayList<>(loaded); // snapshot, like Bukkit
                    case "getChunkAt": {
                        chunkLoads++;
                        loaded.addAll(unloaded);
                        unloaded.clear();
                        return null; // the returned Chunk is unused by NpcService
                    }
                    case "spawnEntity": {
                        spawns++;
                        Villager villager = newVillager();
                        loaded.add(villager);
                        return villager;
                    }
                    case "equals": return proxy == args[0];
                    case "hashCode": return System.identityHashCode(proxy);
                    case "toString": return "FakeWorld(" + name + ")";
                    default: return defaultValue(method.getReturnType());
                }
            });
        }

        void addLoadedNpc() { loaded.add(newVillager()); }
        void addUnloadedNpc() { unloaded.add(newVillager()); }

        private Villager newVillager() {
            Map<NamespacedKey, Object> data = new HashMap<>();
            data.put(KEY, (byte) 1);
            PersistentDataContainer pdc = (PersistentDataContainer) Proxy.newProxyInstance(NpcServiceTest.class.getClassLoader(),
                    new Class<?>[]{PersistentDataContainer.class}, (proxy, method, args) -> {
                        switch (method.getName()) {
                            case "has": return data.containsKey(args[0]);
                            case "set": data.put((NamespacedKey) args[0], args[2]); return null;
                            case "getKeys": return data.keySet();
                            case "isEmpty": return data.isEmpty();
                            case "remove": data.remove(args[0]); return null;
                            default: return defaultValue(method.getReturnType());
                        }
                    });
            return (Villager) Proxy.newProxyInstance(NpcServiceTest.class.getClassLoader(), new Class<?>[]{Villager.class}, (proxy, method, args) -> {
                switch (method.getName()) {
                    case "getPersistentDataContainer": return pdc;
                    case "remove": loaded.remove(proxy); unloaded.remove(proxy); return null;
                    case "isValid": return loaded.contains(proxy) || unloaded.contains(proxy);
                    case "equals": return proxy == args[0];
                    case "hashCode": return System.identityHashCode(proxy);
                    case "toString": return "FakeVillager";
                    default: return defaultValue(method.getReturnType());
                }
            });
        }
    }

    private static long tagged(List<? extends Entity> entities) {
        long count = 0;
        for (Entity entity : entities) {
            if (entity.getPersistentDataContainer().has(KEY, PersistentDataType.BYTE)) count++;
        }
        return count;
    }

    private static int run(String name, Runnable test) {
        try { test.run(); System.out.println("PASS: " + name); return 0; }
        catch (AssertionError | RuntimeException error) {
            System.out.println("FAIL: " + name + " -> " + error.getMessage());
            return 1;
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static Object defaultValue(Class<?> type) {
        if (type == boolean.class) return false;
        if (type == byte.class) return (byte) 0;
        if (type == short.class) return (short) 0;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == float.class) return 0f;
        if (type == double.class) return 0d;
        if (type == char.class) return '\0';
        return null;
    }
}
