package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.GameMode
import com.example.data.GamePreferences
import com.example.data.MissionType
import com.example.data.ShopCatalog
import com.example.data.SkinRarity
import com.example.data.SpecialFoodType
import com.example.game.GameEngine
import com.example.game.SkinVisualEffects
import com.example.game.SnakeSkins
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertTrue("Expected non-blank app_name", appName.isNotBlank())
        assertEquals("انتخاب این مار", context.getString(R.string.skin_select_this_snake))
        assertEquals("فروشگاه", context.getString(R.string.shop_title))
        assertEquals("انتخاب پوسته مار", context.getString(R.string.skins_title))
        assertEquals("رایگان", context.getString(R.string.skin_free))
    }

    @Test
    fun `all 66 skins have Persian names rarities and permanent prices inside required ranges`() {
        assertEquals(66, SnakeSkins.ALL.size)
        val ids = SnakeSkins.ALL.map { it.id }
        assertEquals("All skin IDs must be unique", ids.size, ids.toSet().size)

        // Every skin must have a non-blank Persian name
        for (skin in SnakeSkins.ALL) {
            assertTrue("Skin ${skin.id} must have Persian name", skin.nameFa.isNotBlank())
            assertTrue("Skin ${skin.id} price must be non-negative", skin.price >= 0)
        }

        // Exactly 4 free starter skins
        val freeSkins = SnakeSkins.ALL.filter { it.price == 0 }
        assertEquals("Must have exactly 4 free starter skins", 4, freeSkins.size)
        assertEquals(GamePreferences.FREE_STARTER_SKIN_IDS, freeSkins.map { it.id }.toSet())

        // All 62 paid skins must strictly match the agreed rarity ranges
        val paidSkins = SnakeSkins.ALL.filter { it.price > 0 }
        assertEquals("Must have exactly 62 priced skins (28 legacy + 34 reference)", 62, paidSkins.size)
        for (skin in paidSkins) {
            when (skin.rarity) {
                SkinRarity.COMMON -> assertTrue("${skin.id} price ${skin.price} out of 300..500", skin.price in 300..500)
                SkinRarity.RARE -> assertTrue("${skin.id} price ${skin.price} out of 700..1200", skin.price in 700..1200)
                SkinRarity.EPIC -> assertTrue("${skin.id} price ${skin.price} out of 1500..2200", skin.price in 1500..2200)
                SkinRarity.LEGENDARY -> assertTrue("${skin.id} price ${skin.price} out of 2800..3500", skin.price in 2800..3500)
            }
        }

        // All 34 new reference skins must exist in catalog and be paid (not free)
        val newRefIds = GamePreferences.NEW_REFERENCE_SKIN_IDS
        assertEquals("Must list exactly 34 new reference skins (15 + 19)", 34, newRefIds.size)
        val newRefSkins = SnakeSkins.ALL.filter { it.id in newRefIds }
        assertEquals("All 34 new reference skin IDs must exist in catalog", 34, newRefSkins.size)
        assertTrue("All 34 new reference skins must have isReferenceSkin = true", newRefSkins.all { it.isReferenceSkin })
        assertTrue("All 34 new reference skins must be priced > 0", newRefSkins.all { it.price > 0 })

        // Total reference skins across original sheet (14) + Image 1 (15) + Image 2 (19) = 48
        val allRefSkins = SnakeSkins.ALL.filter { it.isReferenceSkin }
        assertEquals(48, allRefSkins.size)
    }

    @Test
    fun `fresh player only has 4 free starter skins and all 62 paid skins start locked`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val rawPrefs = context.getSharedPreferences("marstan_local_prefs", Context.MODE_PRIVATE)
        rawPrefs.edit().clear().commit()

        val prefs = GamePreferences(context)
        assertEquals(GamePreferences.INITIAL_COINS, prefs.loadCoins())
        assertEquals(GamePreferences.FREE_STARTER_SKIN_IDS, prefs.loadUnlockedSkins())

        for (skin in SnakeSkins.ALL.filter { it.price > 0 }) {
            assertFalse("Paid skin ${skin.id} must start locked", prefs.loadUnlockedSkins().contains(skin.id))
        }
    }

    @Test
    fun `coin deduction duplicate prevention insufficient balance and persistence across restarts`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val rawPrefs = context.getSharedPreferences("marstan_local_prefs", Context.MODE_PRIVATE)
        rawPrefs.edit().clear()
            .putInt("coins_balance", 500)
            .putStringSet("unlocked_skin_ids", setOf("persian_emerald", "tiger_orange"))
            .putString("selected_skin_id", "tiger_orange")
            .commit()

        val prefs = GamePreferences(context)
        assertEquals(500, prefs.loadCoins())
        assertEquals("tiger_orange", prefs.loadSelectedSkinId())
        assertTrue(prefs.loadUnlockedSkins().contains("tiger_orange"))

        // 1. Insufficient coins: trying to buy Legendary fire_dragon_snake (3500 coins) fails cleanly
        val dragon = SnakeSkins.byId("fire_dragon_snake")
        assertEquals(3500, dragon.price)
        assertFalse(prefs.loadUnlockedSkins().contains(dragon.id))
        assertFalse(prefs.purchaseSkin(dragon.id, dragon.price))
        assertEquals(500, prefs.loadCoins())
        assertFalse(prefs.loadUnlockedSkins().contains(dragon.id))

        // Locked skin cannot be equipped directly
        prefs.saveSelectedSkinId("marstan_aurora")
        assertEquals("tiger_orange", prefs.loadSelectedSkinId())

        // 2. Duplicate purchase guard: buying already-owned starter or owned skin fails with zero deduction
        assertFalse(prefs.purchaseSkin("persian_emerald", 0))
        assertFalse(prefs.purchaseSkin("tiger_orange", SnakeSkins.byId("tiger_orange").price))
        assertEquals(500, prefs.loadCoins())

        // 3. Valid purchase: buy white_cat_snake (450 coins) -> balance becomes 50, unlocked & equipped
        val whiteCat = SnakeSkins.byId("white_cat_snake")
        assertEquals(450, whiteCat.price)
        assertTrue(prefs.purchaseSkin(whiteCat.id, whiteCat.price))
        assertEquals(50, prefs.loadCoins())
        assertTrue(prefs.loadUnlockedSkins().contains(whiteCat.id))
        assertEquals(whiteCat.id, prefs.loadSelectedSkinId())

        // 4. Attempting to buy white_cat_snake again fails and does NOT deduct coins
        assertFalse(prefs.purchaseSkin(whiteCat.id, whiteCat.price))
        assertEquals(50, prefs.loadCoins())

        // 5. Simulate app restart with fresh GamePreferences instance
        val reloaded = GamePreferences(context)
        assertEquals(50, reloaded.loadCoins())
        assertTrue(reloaded.loadUnlockedSkins().contains("white_cat_snake"))
        assertTrue(reloaded.loadUnlockedSkins().contains("tiger_orange"))
        assertEquals("white_cat_snake", reloaded.loadSelectedSkinId())
        assertEquals(450, SnakeSkins.byId("white_cat_snake").price)
        assertEquals(3500, SnakeSkins.byId("fire_dragon_snake").price)
    }

    @Test
    fun `audio settings persist master mute sfx and music volumes independently`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val rawPrefs = context.getSharedPreferences("marstan_local_prefs", Context.MODE_PRIVATE)
        rawPrefs.edit().clear().commit()

        val prefs = GamePreferences(context)
        val updated = prefs.loadSettings().copy(
            masterMuted = true,
            soundEnabled = false,
            soundVolume = 0.35f,
            musicEnabled = true,
            musicVolume = 0.62f
        )
        prefs.saveSettings(updated)

        val reloaded = GamePreferences(context).loadSettings()
        assertTrue(reloaded.masterMuted)
        assertFalse(reloaded.soundEnabled)
        assertEquals(0.35f, reloaded.soundVolume, 0.001f)
        assertTrue(reloaded.musicEnabled)
        assertEquals(0.62f, reloaded.musicVolume, 0.001f)
    }

    @Test
    fun `match stats duplicate guard cumulative stats missions and achievements work safely`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val rawPrefs = context.getSharedPreferences("marstan_local_prefs", Context.MODE_PRIVATE)
        rawPrefs.edit().clear().commit()

        val prefs = GamePreferences(context)
        val startCoins = prefs.loadCoins()

        // First match recorded
        val unlocked1 = prefs.recordMatchStatsOnce(
            matchId = "match_abc_1",
            score = 1200,
            maxLength = 520,
            rank = 1,
            coinsEarned = 80,
            foodCollected = 110,
            eliminations = 3
        )
        assertTrue("First match should unlock at least First Match, First Victory, and 500 Length", unlocked1 >= 3)
        assertTrue(prefs.hasSubmittedMatch("match_abc_1"))

        // Duplicate submission with SAME matchId must be completely ignored
        val dupUnlocked = prefs.recordMatchStatsOnce(
            matchId = "match_abc_1",
            score = 99999,
            maxLength = 1200,
            rank = 1,
            coinsEarned = 9999,
            foodCollected = 500,
            eliminations = 20
        )
        assertEquals(0, dupUnlocked)
        val statsAfterDup = prefs.loadPlayerStats()
        assertEquals(1, statsAfterDup.totalMatches)
        assertEquals(1, statsAfterDup.totalVictories)
        assertEquals(1200, statsAfterDup.highestScore)
        assertEquals(520, statsAfterDup.longestSnake)
        assertEquals(110, statsAfterDup.totalFoodCollected)
        assertEquals(80, statsAfterDup.totalCoinsEarned)
        assertEquals(3, statsAfterDup.totalEliminations)

        // Second distinct match accumulates properly
        prefs.recordMatchStatsOnce(
            matchId = "match_abc_2",
            score = 800,
            maxLength = 300,
            rank = 4,
            coinsEarned = 40,
            foodCollected = 90,
            eliminations = 2
        )
        val statsAfter2 = prefs.loadPlayerStats()
        assertEquals(2, statsAfter2.totalMatches)
        assertEquals(1, statsAfter2.totalVictories)
        assertEquals(1200, statsAfter2.highestScore)
        assertEquals(2000L, statsAfter2.totalScoreAccumulated)
        assertEquals(200, statsAfter2.totalFoodCollected)
        assertEquals(120, statsAfter2.totalCoinsEarned)
        assertEquals(5, statsAfter2.totalEliminations)

        // Achievement duplicate claim guard
        val firstAchReward = prefs.claimAchievementReward("ach_first_match")
        assertEquals(100, firstAchReward)
        assertEquals(startCoins + 100, prefs.loadCoins())
        assertEquals(0, prefs.claimAchievementReward("ach_first_match"))
        assertEquals(startCoins + 100, prefs.loadCoins())

        // Daily missions include PLAY_MATCHES and REACH_LENGTH with duplicate claim guard & UTC day reset
        val missionsDay1 = prefs.loadDailyMissions("2026-12-19")
        assertTrue(missionsDay1.any { it.type == MissionType.PLAY_MATCHES })
        assertTrue(missionsDay1.any { it.type == MissionType.REACH_LENGTH })
        assertEquals(7, missionsDay1.size)

        prefs.recordMatchMissionProgress(
            foodEaten = 100,
            bestScoreInRun = 5000,
            survivedSec = 300,
            coinsCollected = 300,
            eliminations = 3,
            maxLengthInRun = 500,
            matchesPlayedDelta = 3,
            dateKeyOverride = "2026-12-19"
        )
        val mClaim = prefs.claimMissionReward("m_play_3", "2026-12-19")
        assertEquals(120, mClaim)
        assertEquals(0, prefs.claimMissionReward("m_play_3", "2026-12-19"))

        // Next UTC day resets progress cleanly
        val missionsDay2 = prefs.loadDailyMissions("2026-12-20")
        assertTrue(missionsDay2.all { it.progress == 0 && !it.claimed })

        // Verify all 4 special food types exist alongside NONE
        assertEquals(5, SpecialFoodType.entries.size)
        assertTrue(SpecialFoodType.entries.containsAll(listOf(
            SpecialFoodType.NONE, SpecialFoodType.GOLDEN, SpecialFoodType.RARE,
            SpecialFoodType.ENERGY, SpecialFoodType.BONUS
        )))
    }

    @Test
    fun `all 66 skins have unique visual effects with Persian labels`() {
        assertEquals("Every skin must have an explicit effect mapping", 66, SkinVisualEffects.allConfiguredIds().size)
        val seenSignatures = HashSet<String>(66)
        for (skin in SnakeSkins.ALL) {
            assertTrue(
                "Skin ${skin.id} missing explicit effect mapping",
                SkinVisualEffects.allConfiguredIds().contains(skin.id)
            )
            val cfg = SkinVisualEffects.effectConfigFor(skin)
            assertTrue("Skin ${skin.id} effect label must be non-blank", cfg.labelFa.isNotBlank())
            val sig = "${cfg.type.name}|${cfg.primaryColor}|${cfg.secondaryColor}"
            assertTrue(
                "Skin ${skin.id} must have a unique visual effect signature (duplicate: $sig)",
                seenSignatures.add(sig)
            )
        }
        assertEquals(66, seenSignatures.size)
    }

    @Test
    fun `food magnet pulls nearby food without increasing snake speed and auto expires`() {
        val engine = GameEngine()
        engine.startOfflineMatch("سهراب", SnakeSkins.byId("persian_emerald"))
        val player = engine.getPlayer()!!
        // Keep test deterministic: isolate player from random AI deaths or random power-up pickups
        for (s in engine.snakes) {
            if (!s.isPlayer) s.alive = false
        }
        player.shieldTimer = 20f
        for (p in engine.powerUpPool) p.active = false

        // Configurable radius works
        engine.foodMagnetRadius = 300f

        // Clear food pool and place one test food orb 180 units to the right of player
        for (f in engine.foodPool) f.active = false
        val targetFood = engine.foodPool[0]
        targetFood.active = true
        targetFood.x = player.headX + 180f
        targetFood.y = player.headY
        targetFood.radius = 6f
        targetFood.value = 1
        targetFood.isDeathOrb = false

        // Measure baseline speed without Food Magnet
        engine.step(0.05f)
        val baselineSpeed = player.speed
        val distBefore = kotlin.math.hypot(targetFood.x - player.headX, targetFood.y - player.headY)

        // Activate Food Magnet
        assertTrue(engine.activateFoodMagnet())
        assertTrue(player.hasFoodMagnet())
        assertTrue(player.foodMagnetCooldownTimer > 0f)
        // Cannot re-activate while active or cooling down
        assertFalse(engine.activateFoodMagnet())

        // Step forward briefly: food moves closer while snake speed does NOT exceed normal baseline
        engine.step(0.05f)
        val speedWithMagnet = player.speed
        val distAfter = kotlin.math.hypot(targetFood.x - player.headX, targetFood.y - player.headY)
        assertTrue("Food magnet must pull food closer ($distAfter < $distBefore)", distAfter < distBefore)
        assertTrue(
            "Food magnet must NOT increase snake movement speed ($speedWithMagnet vs $baselineSpeed)",
            speedWithMagnet <= baselineSpeed + 2f
        )

        // Clear any ambient power-ups spawned while stepping so only duration expiry is tested
        repeat(155) {
            for (p in engine.powerUpPool) p.active = false
            engine.step(0.05f)
        } // 7.75s > 7.0s duration
        assertFalse("Food magnet must auto-deactivate after duration expires (remaining=${player.foodMagnetTimer})", player.hasFoodMagnet())
    }

    @Test
    fun `main menu labels use پوسته wording, coin-only catalog, and offline start mode`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("انتخاب پوسته", context.getString(R.string.menu_select_skin))
        assertEquals("بازی آنلاین", context.getString(R.string.menu_online))
        assertFalse(context.getString(R.string.shop_tab_skins).contains("اسکین"))
        assertTrue(ShopCatalog.defaultCoinPackages.none { it.titleFa.contains("الماس") })

        val engine = GameEngine()
        engine.startOfflineMatch("بازیکن", SnakeSkins.ALL.first())
        assertEquals(GameMode.OFFLINE, engine.gameMode)
        assertFalse(engine.isDemoMode)
    }

    @Test
    fun `game over screen strings match all 7 required statistics and 3 action buttons`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("سکه‌های دریافت شده", context.getString(R.string.game_over_coins_earned))
        assertEquals("طول نهایی مار", context.getString(R.string.game_over_max_length))
        assertEquals("امتیاز نهایی", context.getString(R.string.game_over_final_score))
        assertEquals("رتبه بازیکن", context.getString(R.string.game_over_final_rank))
        assertEquals("شکار حریفان", context.getString(R.string.game_over_eliminations))
        assertEquals("غذاهای جمع شده", context.getString(R.string.game_over_food_collected))
        assertEquals("مدت بازی", context.getString(R.string.game_over_duration))
        assertEquals("بازی دوباره", context.getString(R.string.game_over_play_again))
        assertEquals("مشاهده رتبه", context.getString(R.string.game_over_view_records))
        assertEquals("بازگشت به منو", context.getString(R.string.game_over_main_menu))
    }
}
