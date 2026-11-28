package com.denberg28.buildmaker.domain

import com.denberg28.buildmaker.content.EliteModifier
import com.denberg28.buildmaker.content.WorldCatalog
import com.denberg28.buildmaker.content.ZoneDefinition
import com.denberg28.buildmaker.model.Difficulty
import kotlin.math.abs
import kotlin.random.Random

// World — Tile types rendered in IsometricArenaCanvas and tested by GameEngine collision
enum class TileType {
    WALL,
    FLOOR,
    ROAD,
    WATER_HAZARD
}

enum class PropKind(val label: String) {
    WAYPOINT("Waypoint"),
    NEXT_PORTAL("Next Zone"),
    PREV_PORTAL("Return"),
    TOWN_PORTAL("Town Portal"),
    COW_PORTAL("Secret Cow Portal"),
    CHEST("Treasure Chest"),
    BARREL("Barrel"),
    SHRINE_EXPERIENCE("Experience Shrine"),
    SHRINE_COMBAT("Combat Shrine"),
    SHRINE_ARMOR("Armor Shrine"),
    SHRINE_RESIST("Resist Shrine"),
    SHRINE_MANA("Mana Recharge Shrine"),
    SHRINE_SKILL("Skill Shrine"),
    SHRINE_GEM("Gem Shrine"),
    NPC_CAIN("Deckard Cain"),
    NPC_HEALER("Akara / Healer"),
    NPC_BLACKSMITH("Charsi / Blacksmith"),
    NPC_GAMBLER("Gheed / Gambler"),
    NPC_MERC("Mercenary Captain"),
    STASH_CHEST("Personal & Shared Stash")
}

data class WorldProp(
    val id: String,
    val kind: PropKind,
    val x: Double,
    val y: Double,
    val used: Boolean = false,
    val targetZoneId: String? = null
)

data class MonsterSpawnPlan(
    val archetypeId: String,
    val x: Double,
    val y: Double,
    val isChampion: Boolean = false,
    val isUniqueElite: Boolean = false,
    val eliteTitle: String? = null,
    val modifiers: List<EliteModifier> = emptyList()
)

data class GeneratedDungeon(
    val zone: ZoneDefinition,
    val seed: Long,
    val width: Int,
    val height: Int,
    val tiles: Array<TileType>,
    val spawnX: Double,
    val spawnY: Double,
    val props: List<WorldProp>,
    val monsterSpawns: List<MonsterSpawnPlan>
) {
    fun tileAt(tx: Int, ty: Int): TileType {
        if (tx !in 0 until width || ty !in 0 until height) return TileType.WALL
        return tiles[ty * width + tx]
    }

    fun isWalkable(x: Double, y: Double): Boolean {
        val tx = x.toInt()
        val ty = y.toInt()
        val tile = tileAt(tx, ty)
        return tile == TileType.FLOOR || tile == TileType.ROAD
    }
}

// Dungeon — Seeded procedural generator creating towns and connected isometric dungeons
object DungeonGenerator {

    private val elitePrefixes = listOf("Rakanishu", "Bishibosh", "Treehead", "Coldcrow", "Bloodwitch", "Fangskin", "Pindleskin", "Eldritch", "Shenk", "Nihlathak")
    private val eliteSuffixes = listOf("the Foul", "the Burning", "the Relentless", "Woodfist", "the Cursed", "the Ripper", "the Grim")

    fun generate(zone: ZoneDefinition, difficulty: Difficulty, seed: Long): GeneratedDungeon {
        val rng = Random(seed)
        val w = zone.mapWidth
        val h = zone.mapHeight
        val tiles = Array(w * h) { TileType.WALL }

        if (zone.isTown) {
            return buildTown(zone, seed, w, h, tiles)
        }

        // Carve 7-10 connected rooms so every dungeon layout feels distinct yet guaranteed navigable
        data class Room(val x: Int, val y: Int, val rw: Int, val rh: Int) {
            val cx: Int get() = x + rw / 2
            val cy: Int get() = y + rh / 2
        }

        val rooms = mutableListOf<Room>()
        val targetRooms = if (zone.id == "secret_cow_level") 10 else 8
        var attempts = 0
        while (rooms.size < targetRooms && attempts < 140) {
            attempts++
            val rw = rng.nextInt(5, 9)
            val rh = rng.nextInt(5, 9)
            val rx = rng.nextInt(2, (w - rw - 2).coerceAtLeast(3))
            val ry = rng.nextInt(2, (h - rh - 2).coerceAtLeast(3))
            val candidate = Room(rx, ry, rw, rh)
            val overlaps = rooms.any { other ->
                rx < other.x + other.rw + 1 && rx + rw + 1 > other.x &&
                    ry < other.y + other.rh + 1 && ry + rh + 1 > other.y
            }
            if (!overlaps) {
                rooms.add(candidate)
                for (yy in ry until ry + rh) {
                    for (xx in rx until rx + rw) {
                        tiles[yy * w + xx] = TileType.FLOOR
                    }
                }
            }
        }

        // Fallback central courtyard if RNG placed fewer than 2 rooms
        if (rooms.size < 2) {
            rooms.clear()
            rooms.add(Room(3, 3, 7, 7))
            rooms.add(Room(w - 11, h - 11, 8, 8))
            rooms.forEach { r ->
                for (yy in r.y until r.y + r.rh) {
                    for (xx in r.x until r.x + r.rw) {
                        tiles[yy * w + xx] = TileType.FLOOR
                    }
                }
            }
        }

        // Connect consecutive rooms with wide 2-tile corridors
        for (i in 1 until rooms.size) {
            val a = rooms[i - 1]
            val b = rooms[i]
            carveCorridor(tiles, w, h, a.cx, a.cy, b.cx, b.cy)
        }
        // Extra loop corridor for classic D2 dungeon exploration
        if (rooms.size >= 4) {
            carveCorridor(tiles, w, h, rooms.first().cx, rooms.first().cy, rooms[rooms.size / 2].cx, rooms[rooms.size / 2].cy)
        }

        val startRoom = rooms.first()
        val endRoom = rooms.maxByOrNull { abs(it.cx - startRoom.cx) + abs(it.cy - startRoom.cy) } ?: rooms.last()
        val spawnX = startRoom.cx + 0.5
        val spawnY = startRoom.cy + 0.5

        val props = mutableListOf<WorldProp>()
        if (zone.hasWaypoint) {
            props.add(WorldProp("wp_${zone.id}", PropKind.WAYPOINT, startRoom.cx + 1.5, startRoom.cy - 0.5))
        }
        if (zone.prevZoneId != null) {
            props.add(WorldProp("prev_${zone.id}", PropKind.PREV_PORTAL, startRoom.cx - 1.2, startRoom.cy - 0.5, targetZoneId = zone.prevZoneId))
        }
        if (zone.nextZoneId != null) {
            props.add(WorldProp("next_${zone.id}", PropKind.NEXT_PORTAL, endRoom.cx + 0.5, endRoom.cy + 0.5, targetZoneId = zone.nextZoneId))
        }

        // Place Shrines, Chests, and destructible Barrels in middle rooms
        val shrineKinds = listOf(
            PropKind.SHRINE_EXPERIENCE, PropKind.SHRINE_COMBAT, PropKind.SHRINE_ARMOR,
            PropKind.SHRINE_RESIST, PropKind.SHRINE_MANA, PropKind.SHRINE_SKILL, PropKind.SHRINE_GEM
        )
        val middleRooms = rooms.drop(1)
        middleRooms.forEachIndexed { idx, room ->
            if (idx % 3 == 0) {
                props.add(WorldProp("shrine_${zone.id}_$idx", shrineKinds.random(rng), room.cx - 1.0, room.cy + 1.0))
            }
            if (idx % 2 == 0) {
                props.add(WorldProp("chest_${zone.id}_$idx", PropKind.CHEST, room.cx + 1.2, room.cy - 1.0))
            }
            props.add(WorldProp("barrel_${zone.id}_$idx", PropKind.BARREL, room.cx - 1.4, room.cy - 1.2))
        }

        // Populate monster packs, Champion/Unique Elite packs, and Zone Boss
        val spawns = mutableListOf<MonsterSpawnPlan>()
        val pool = zone.monsterPool.ifEmpty { listOf("fallen") }
        val nonStartRooms = rooms.filter { it != startRoom }.ifEmpty { listOf(endRoom) }

        repeat(zone.packCount) { packIdx ->
            val room = nonStartRooms[packIdx % nonStartRooms.size]
            val archId = pool.random(rng)
            val isElitePack = packIdx == 1 || packIdx == 4 || (packIdx == 7 && difficulty != Difficulty.NORMAL)
            val packSize = if (zone.id == "secret_cow_level") 5 else rng.nextInt(3, 5)
            repeat(packSize) { mIdx ->
                val ox = rng.nextDouble(-1.8, 1.8)
                val oy = rng.nextDouble(-1.8, 1.8)
                val sx = (room.cx + ox).coerceIn(room.x + 0.7, room.x + room.rw - 0.7)
                val sy = (room.cy + oy).coerceIn(room.y + 0.7, room.y + room.rh - 0.7)
                val makeUniqueLeader = isElitePack && mIdx == 0
                val makeChampion = isElitePack && mIdx > 0 && mIdx <= 2
                val modCount = when {
                    makeUniqueLeader && difficulty == Difficulty.HELL -> 3
                    makeUniqueLeader && difficulty == Difficulty.NIGHTMARE -> 2
                    makeUniqueLeader -> 1
                    else -> 0
                }
                val mods = if (modCount > 0) EliteModifier.entries.shuffled(rng).take(modCount) else emptyList()
                val title = if (makeUniqueLeader) "${elitePrefixes.random(rng)} ${eliteSuffixes.random(rng)}" else null
                spawns.add(
                    MonsterSpawnPlan(
                        archetypeId = archId,
                        x = sx,
                        y = sy,
                        isChampion = makeChampion,
                        isUniqueElite = makeUniqueLeader,
                        eliteTitle = title,
                        modifiers = mods
                    )
                )
            }
        }

        // Place Act / Zone Boss in the farthest room
        val bossId = zone.bossId
        if (bossId != null && WorldCatalog.monsters.containsKey(bossId)) {
            val bossMods = when (difficulty) {
                Difficulty.NORMAL -> listOf(EliteModifier.EXTRA_STRONG)
                Difficulty.NIGHTMARE -> listOf(EliteModifier.EXTRA_STRONG, EliteModifier.EXTRA_FAST)
                Difficulty.HELL -> listOf(EliteModifier.EXTRA_STRONG, EliteModifier.EXTRA_FAST, EliteModifier.FIRE_ENCHANTED)
            }
            spawns.add(
                MonsterSpawnPlan(
                    archetypeId = bossId,
                    x = endRoom.cx - 0.5,
                    y = endRoom.cy - 0.5,
                    isUniqueElite = true,
                    modifiers = bossMods
                )
            )
        }

        return GeneratedDungeon(
            zone = zone,
            seed = seed,
            width = w,
            height = h,
            tiles = tiles,
            spawnX = spawnX,
            spawnY = spawnY,
            props = props,
            monsterSpawns = spawns
        )
    }

    private fun buildTown(
        zone: ZoneDefinition,
        seed: Long,
        w: Int,
        h: Int,
        tiles: Array<TileType>
    ): GeneratedDungeon {
        for (y in 2 until h - 2) {
            for (x in 2 until w - 2) {
                val isCrossRoad = abs(x - w / 2) <= 1 || abs(y - h / 2) <= 1
                tiles[y * w + x] = if (isCrossRoad) TileType.ROAD else TileType.FLOOR
            }
        }
        val cx = w / 2.0
        val cy = h / 2.0
        val props = mutableListOf(
            WorldProp("wp_${zone.id}", PropKind.WAYPOINT, cx - 4.0, cy),
            WorldProp("stash_${zone.id}", PropKind.STASH_CHEST, cx, cy - 3.5),
            WorldProp("npc_cain_${zone.id}", PropKind.NPC_CAIN, cx + 2.5, cy - 2.5),
            WorldProp("npc_healer_${zone.id}", PropKind.NPC_HEALER, cx - 3.0, cy - 3.0),
            WorldProp("npc_smith_${zone.id}", PropKind.NPC_BLACKSMITH, cx + 4.0, cy + 1.0),
            WorldProp("npc_gambler_${zone.id}", PropKind.NPC_GAMBLER, cx - 3.0, cy + 3.5),
            WorldProp("npc_merc_${zone.id}", PropKind.NPC_MERC, cx + 2.5, cy + 3.5)
        )
        if (zone.nextZoneId != null) {
            props.add(WorldProp("exit_${zone.id}", PropKind.NEXT_PORTAL, cx + 7.0, cy, targetZoneId = zone.nextZoneId))
        }
        return GeneratedDungeon(
            zone = zone,
            seed = seed,
            width = w,
            height = h,
            tiles = tiles,
            spawnX = cx,
            spawnY = cy + 0.5,
            props = props,
            monsterSpawns = emptyList()
        )
    }

    private fun carveCorridor(tiles: Array<TileType>, w: Int, h: Int, x1: Int, y1: Int, x2: Int, y2: Int) {
        var cx = x1
        var cy = y1
        while (cx != x2) {
            markRoad(tiles, w, h, cx, cy)
            cx += if (x2 > cx) 1 else -1
        }
        while (cy != y2) {
            markRoad(tiles, w, h, cx, cy)
            cy += if (y2 > cy) 1 else -1
        }
        markRoad(tiles, w, h, x2, y2)
    }

    private fun markRoad(tiles: Array<TileType>, w: Int, h: Int, x: Int, y: Int) {
        for (dy in 0..1) {
            for (dx in 0..1) {
                val tx = (x + dx).coerceIn(1, w - 2)
                val ty = (y + dy).coerceIn(1, h - 2)
                if (tiles[ty * w + tx] == TileType.WALL) {
                    tiles[ty * w + tx] = TileType.ROAD
                }
            }
        }
    }
}
