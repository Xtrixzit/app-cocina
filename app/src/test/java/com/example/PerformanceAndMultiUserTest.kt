package com.example

import android.content.ComponentName
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.core.app.ApplicationProvider
import com.example.auth.SessionPreferences
import com.example.data.local.CookingDatabase
import com.example.data.model.PantryItem
import com.example.data.model.ProductionLog
import com.example.data.model.Recipe
import com.example.data.model.RecipeIngredient
import com.example.data.model.ShoppingItem
import com.example.data.repository.CookingRepository
import com.example.data.sync.AiReadableExportFormatter
import com.example.data.sync.FullBackupManager
import com.example.data.sync.FullBackupPayload
import com.example.settings.AppSettingsPreferences
import com.example.settings.DriveSyncInfo
import com.example.ui.MainViewModel
import com.example.ui.UiState
import com.example.ui.screens.PantryScreen
import com.example.ui.screens.RecipesScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.util.ImageUtils
import com.example.util.LocaleHelper
import com.example.util.SampleContentLocalizer
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PerformanceAndMultiUserTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun initFirebaseAndGuest(context: Context): CookingRepository {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        FirebaseAuth.getInstance().signOut()
        AppSettingsPreferences.setLanguageCode(context, "es")
        SessionPreferences.setGuestMode(context, true)
        CookingDatabase.resetDatabase(context)
        return CookingRepository(context)
    }

    private fun waitUntil(timeoutMs: Long = 8_000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!predicate() && System.currentTimeMillis() < deadline) {
            ShadowLooper.idleMainLooper()
            composeRule.waitForIdle()
            Thread.sleep(20)
        }
        ShadowLooper.idleMainLooper()
        composeRule.waitForIdle()
    }

    // -------------------------------------------------------------------------
    // 1. PERFORMANCE BENCHMARKS
    // -------------------------------------------------------------------------

    @Test
    fun `benchmark feasibility matching with 300 recipes x 12 ingredients x 300 pantry items`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = initFirebaseAndGuest(context)
        val viewModel = MainViewModel(
            repository = repo,
            currentUserId = CookingRepository.GUEST_USER_ID,
            currentUserName = "PerfUser",
            isGuestMode = true
        )

        val pantry = (0 until 300).map { i ->
            val name = when (i) {
                0 -> "Eggs" // multilingual match against "Huevos"
                1 -> "Milk" // multilingual match against "Leche"
                else -> "Ingrediente_$i"
            }
            PantryItem(
                id = "pan_$i",
                userId = CookingRepository.GUEST_USER_ID,
                name = name,
                quantity = 2000.0,
                unit = if (i == 1) "ml" else "g",
                cost = 10.0
            )
        }

        val recipes = (0 until 300).map { r ->
            val ings = (0 until 12).map { j ->
                val ingName = when {
                    j == 0 -> "Huevos"
                    j == 1 -> "Leche"
                    j == 11 && r % 2 == 1 -> "IngredienteInexistente_$r"
                    else -> "Ingrediente_${(r + j) % 290 + 2}"
                }
                RecipeIngredient(
                    name = ingName,
                    amount = 100.0,
                    unit = if (j == 1) "ml" else "g"
                )
            }
            Recipe(
                id = "rec_$r",
                userId = CookingRepository.GUEST_USER_ID,
                title = "Receta Benchmark $r",
                servings = 4,
                ingredients = ings
            )
        }

        val startMs = SystemClock.elapsedRealtime()
        val index = SampleContentLocalizer.indexPantry(pantry)
        assertNotNull(index.findMatch("huevos"))
        assertNotNull(index.findMatch("leche"))

        val feasibilities = viewModel.calculateRecipeFeasibilities(recipes, pantry)
        val elapsedMs = SystemClock.elapsedRealtime() - startMs

        assertEquals(300, feasibilities.size)
        val evenMatch = feasibilities.first { it.recipe.id == "rec_0" }.matchPercentage
        val oddMatch = feasibilities.first { it.recipe.id == "rec_1" }.matchPercentage
        assertEquals(100, evenMatch)
        assertTrue("Expected rec_1 matchPercentage in 90..92, was $oddMatch", oddMatch in 90..92)
        assertTrue(
            "Expected indexed feasibility scan over 300x12x300 under 1500ms, took ${elapsedMs}ms",
            elapsedMs < 1_500L
        )

        CookingDatabase.resetDatabase(context)
    }

    @Test
    fun `benchmark json backup and ai readable formatters on large dataset`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        initFirebaseAndGuest(context)

        val recipes = (0 until 250).map { r ->
            Recipe(
                id = "rec_exp_$r",
                userId = CookingRepository.GUEST_USER_ID,
                title = "Plato Exportación $r",
                category = "Comidas",
                servings = 4,
                prepTimeMinutes = 15,
                cookTimeMinutes = 25,
                ingredients = (0 until 6).map { j ->
                    RecipeIngredient(name = "Insumo_${(r + j) % 50}", amount = 150.0, unit = "g")
                },
                instructions = listOf("Paso 1 preparar base", "Paso 2 cocinar"),
                imageUrl = "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD/"
            )
        }
        val pantry = (0 until 250).map { i ->
            PantryItem(id = "pan_exp_$i", userId = CookingRepository.GUEST_USER_ID, name = "Insumo_$i", quantity = 1000.0, unit = "g", cost = 5.0)
        }
        val shopping = (0 until 150).map { i ->
            ShoppingItem(id = "shop_exp_$i", userId = CookingRepository.GUEST_USER_ID, name = "Compra_$i", quantity = 2.0, unit = "kg")
        }
        val logs = (0 until 100).map { i ->
            ProductionLog(id = "log_exp_$i", userId = CookingRepository.GUEST_USER_ID, recipeId = "rec_exp_$i", recipeTitle = "Plato Exportación $i", targetServings = 4, scaleFactor = 1.0, totalCost = 12.0, currencyCode = "USD", marginPercent = 30, suggestedPrice = 15.6, deductedIngredientsCount = 6)
        }

        val startMs = SystemClock.elapsedRealtime()
        val json = FullBackupManager.exportToJson(recipes, pantry, shopping, logs, "USD", 30)
        val parsed = FullBackupManager.parseFromJson(json)
        val md = AiReadableExportFormatter.exportToMarkdown(context, recipes, pantry, shopping, logs, "USD", 30)
        val csv = AiReadableExportFormatter.exportToCsv(context, recipes, pantry, shopping)
        val html = AiReadableExportFormatter.exportToGoogleDocHtml(context, recipes, pantry, shopping, logs, "USD", 30)
        val elapsedMs = SystemClock.elapsedRealtime() - startMs

        assertNotNull(parsed)
        assertEquals(250, parsed!!.recipes.size)
        assertEquals(250, parsed.pantry.size)
        assertEquals(150, parsed.shopping.size)
        assertEquals(100, parsed.productionLogs.size)
        assertFalse("AI Markdown must strip Base64 blobs", md.contains("data:image/jpeg;base64"))
        assertTrue(csv.isNotBlank() && html.contains("Plato Exportación 249"))
        assertTrue("Expected large export + formatting under 4000ms, took ${elapsedMs}ms", elapsedMs < 4_000L)

        CookingDatabase.resetDatabase(context)
    }

    @Test
    fun `imageUtils encodes compact base64 data uri and caches decoded byte array model`() {
        val bitmap = Bitmap.createBitmap(1200, 900, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(android.graphics.Color.rgb(210, 120, 60))

        val dataUri = ImageUtils.encodeBitmapToDataUri(bitmap, recycleSource = true)
        assertTrue(dataUri.startsWith("data:image/jpeg;base64,"))
        assertTrue("Encoded image should fit safely under Firestore doc ceiling, was ${dataUri.length}", dataUri.length <= 60_000)

        val firstModel = ImageUtils.toImageModel(dataUri)
        val secondModel = ImageUtils.toImageModel(dataUri)
        assertTrue(firstModel is ByteArray)
        assertSame("Repeated toImageModel calls should hit LRU cache and return identical instance", firstModel, secondModel)
    }

    @Test
    fun `benchmark room transactional bulk backup import and inventory import`(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = initFirebaseAndGuest(context)

        val payload = FullBackupPayload(
            recipes = (0 until 200).map { i ->
                Recipe(
                    id = "bk_rec_$i",
                    title = "Receta Bulk $i",
                    category = "Comidas",
                    servings = 4,
                    ingredients = listOf(RecipeIngredient(name = "Insumo_${i % 200}", amount = 100.0, unit = "g"))
                )
            },
            pantry = (0 until 200).map { i ->
                PantryItem(id = "bk_pan_$i", name = "Insumo_$i", quantity = 500.0, unit = "g")
            },
            shopping = (0 until 100).map { i ->
                ShoppingItem(id = "bk_shop_$i", name = "Faltante_$i", quantity = 1.0, unit = "kg")
            },
            productionLogs = emptyList(),
            currencyCode = "EUR",
            marginPercent = 25
        )

        val startMs = SystemClock.elapsedRealtime()
        val importRes = repo.importFullBackup(
            userId = CookingRepository.GUEST_USER_ID,
            payload = payload,
            replaceExisting = true,
            isGuestMode = true
        )
        assertTrue(importRes.isSuccess)

        val mergeRes = repo.importInventory(
            userId = CookingRepository.GUEST_USER_ID,
            importedItems = (0 until 50).map { i ->
                PantryItem(id = "imp_$i", name = "Insumo_$i", quantity = 250.0, unit = "g")
            },
            mergeMode = true,
            isGuestMode = true
        )
        assertTrue(mergeRes.isSuccess)
        val elapsedMs = SystemClock.elapsedRealtime() - startMs

        val pantryAfter = repo.getPantryItemsSnapshot(CookingRepository.GUEST_USER_ID, isGuestMode = true)
        assertEquals(200, pantryAfter.size)
        val mergedItem = pantryAfter.first { it.name == "Insumo_0" }
        val preservedItem = pantryAfter.first { it.name == "Insumo_199" }
        assertEquals(250.0, mergedItem.quantity, 0.001)
        assertEquals(500.0, preservedItem.quantity, 0.001)
        assertTrue("Expected bulk Room transaction under 5000ms, took ${elapsedMs}ms", elapsedMs < 5_000L)

        CookingDatabase.resetDatabase(context)
    }

    @Test
    fun `compose lazy list scroll benchmark on 120 recipes and 120 pantry items renders smoothly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = initFirebaseAndGuest(context)

        val pantry120 = (0 until 120).map { i ->
            PantryItem(id = "p_scroll_$i", userId = CookingRepository.GUEST_USER_ID, name = "Producto Scroll $i", quantity = 5.0, unit = "kg")
        }
        val recipes120 = (0 until 120).map { i ->
            Recipe(
                id = "r_scroll_$i",
                userId = CookingRepository.GUEST_USER_ID,
                title = "Receta Scroll $i",
                category = "Comidas",
                servings = 4,
                ingredients = listOf(RecipeIngredient(name = "Producto Scroll ${i % 120}", amount = 1.0, unit = "kg"))
            )
        }

        runBlocking {
            repo.importFullBackup(
                userId = CookingRepository.GUEST_USER_ID,
                payload = FullBackupPayload(recipes120, pantry120, emptyList(), emptyList()),
                replaceExisting = true,
                isGuestMode = true
            ).getOrThrow()
        }

        val viewModel = MainViewModel(
            repository = repo,
            currentUserId = CookingRepository.GUEST_USER_ID,
            currentUserName = "ScrollPerf",
            isGuestMode = true
        )

        var showPantry by mutableStateOf(false)
        val startMs = SystemClock.elapsedRealtime()
        composeRule.setContent {
            MyApplicationTheme {
                if (!showPantry) {
                    RecipesScreen(
                        viewModel = viewModel,
                        pantryItems = pantry120,
                        onSelectRecipe = {},
                        onAddNewRecipe = {}
                    )
                } else {
                    PantryScreen(
                        viewModel = viewModel,
                        onAddNewItem = {}
                    )
                }
            }
        }

        waitUntil { (viewModel.recipesState.value as? UiState.Success)?.data?.size == 120 }
        composeRule.onNodeWithTag("recipes_lazy_list").performScrollToIndex(60)
        composeRule.onNodeWithTag("recipes_lazy_list").performScrollToIndex(115)
        composeRule.onNodeWithTag("recipes_lazy_list").assertIsDisplayed()

        composeRule.runOnUiThread { showPantry = true }
        waitUntil { (viewModel.pantryState.value as? UiState.Success)?.data?.size == 120 }
        composeRule.onNodeWithTag("pantry_lazy_list").performScrollToIndex(60)
        composeRule.onNodeWithTag("pantry_lazy_list").performScrollToIndex(115)
        composeRule.onNodeWithTag("pantry_lazy_list").assertIsDisplayed()

        val elapsedMs = SystemClock.elapsedRealtime() - startMs
        assertTrue("Expected 120-item Compose scroll benchmark under 8000ms, took ${elapsedMs}ms", elapsedMs < 8_000L)

        CookingDatabase.resetDatabase(context)
    }

    // -------------------------------------------------------------------------
    // 2. MULTI-USER ISOLATION & CONCURRENCY TESTS
    // -------------------------------------------------------------------------

    @Test
    fun `multi-user license and drive sync preferences are strictly isolated across accounts and guest`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        initFirebaseAndGuest(context)

        // Clean slate
        AppSettingsPreferences.clearActiveLicenseScope(context)
        AppSettingsPreferences.clearLicenseKey(context, "user_alice")
        AppSettingsPreferences.clearLicenseKey(context, "user_bob")
        AppSettingsPreferences.clearLicenseKey(context, CookingRepository.GUEST_USER_ID)

        // Alice activates her license
        AppSettingsPreferences.syncLicenseScope(context, "user_alice", isGuestMode = false)
        AppSettingsPreferences.setLicenseKey(context, "user_alice", "REC-ALICE-001")
        AppSettingsPreferences.saveDriveSyncInfo(
            context,
            DriveSyncInfo(folderId = "folder_alice", linkedEmail = "alice@example.com")
        )
        assertEquals("REC-ALICE-001", AppSettingsPreferences.getLicenseKey(context))
        assertEquals("REC-ALICE-001", AppSettingsPreferences.getLicenseKey(context, "user_alice"))

        // Switch session to Bob -> must NOT see Alice's active license
        AppSettingsPreferences.syncLicenseScope(context, "user_bob", isGuestMode = false)
        assertEquals("", AppSettingsPreferences.getLicenseKey(context))
        assertEquals("", AppSettingsPreferences.getLicenseKey(context, "user_bob"))

        // Switch to Guest mode -> must NOT see Alice's license either
        AppSettingsPreferences.syncLicenseScope(context, CookingRepository.GUEST_USER_ID, isGuestMode = true)
        assertEquals("", AppSettingsPreferences.getLicenseKey(context))

        // Switch back to Alice -> Alice's license is still bound to her account
        AppSettingsPreferences.syncLicenseScope(context, "user_alice", isGuestMode = false)
        assertEquals("REC-ALICE-001", AppSettingsPreferences.getLicenseKey(context))

        // Zero-trust guard: instantiating cloud MainViewModel without signed-in FirebaseAuth user matching UID must reject
        var spoofError: Throwable? = null
        try {
            MainViewModel(
                repository = CookingRepository(context),
                currentUserId = "user_alice",
                currentUserName = "Alice",
                isGuestMode = false
            )
        } catch (t: Throwable) {
            spoofError = t
        }
        assertTrue("Expected IllegalStateException when cloud UID is unauthenticated", spoofError is IllegalStateException)

        // Signing out via prepareSignOut or clearActiveLicenseScope clears active scope while leaving Alice's per-UID key untouched until account deletion
        AppSettingsPreferences.syncLicenseScope(context, "user_alice", isGuestMode = false)
        val guestVm = MainViewModel(
            repository = CookingRepository(context),
            currentUserId = CookingRepository.GUEST_USER_ID,
            currentUserName = "Guest",
            isGuestMode = true
        )
        runBlocking {
            guestVm.prepareSignOut()
        }
        assertEquals("", AppSettingsPreferences.getLicenseKey(context))

        AppSettingsPreferences.clearLicenseKey(context, "user_alice")
        AppSettingsPreferences.clearDriveSyncInfo(context)
        assertEquals("", AppSettingsPreferences.getLicenseKey(context, "user_alice"))
        assertEquals("", AppSettingsPreferences.getDriveSyncInfo(context).folderId)
        assertEquals("", AppSettingsPreferences.getDriveSyncInfo(context).linkedEmail)
    }

    @Test
    fun `production deduction and shortage calculations accumulate duplicate identical ingredients accurately`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = initFirebaseAndGuest(context)

        val sugarItem = PantryItem(id = "pan_sugar", userId = CookingRepository.GUEST_USER_ID, name = "Azúcar", quantity = 500.0, unit = "g", cost = 5.0)
        val initialPantry = runBlocking {
            repo.savePantryItem(CookingRepository.GUEST_USER_ID, sugarItem, isGuestMode = true).getOrThrow()
            repo.getPantryItemsSnapshot(CookingRepository.GUEST_USER_ID, isGuestMode = true)
        }

        // Recipe uses Azúcar twice (e.g., 100g for dough + 50g for topping)
        val multiSugarRecipe = Recipe(
            id = "rec_multi_sugar",
            userId = CookingRepository.GUEST_USER_ID,
            title = "Pastel Glaseado",
            servings = 4,
            ingredients = listOf(
                RecipeIngredient(name = "Azúcar", amount = 100.0, unit = "g"),
                RecipeIngredient(name = "Azúcar", amount = 50.0, unit = "g")
            )
        )

        val viewModel = MainViewModel(
            repository = repo,
            currentUserId = CookingRepository.GUEST_USER_ID,
            currentUserName = "Chef",
            isGuestMode = true
        )

        viewModel.deductPantryStockForProduction(multiSugarRecipe, scaleFactor = 1.0, currentPantry = initialPantry, targetServings = 4)
        waitUntil {
            val qty = runBlocking { repo.getPantryItemsSnapshot(CookingRepository.GUEST_USER_ID, isGuestMode = true).firstOrNull()?.quantity }
            qty != null && kotlin.math.abs(qty - 350.0) < 0.001
        }
        val remaining = runBlocking { repo.getPantryItemsSnapshot(CookingRepository.GUEST_USER_ID, isGuestMode = true).first().quantity }
        assertEquals("Expected 500 - (100 + 50) = 350g cumulative deduction", 350.0, remaining, 0.001)

        // Now test cumulative shortage (needs 300g + 200g = 500g against remaining 350g -> line 1 uses 300g leaving 50g, line 2 short by 150g)
        runBlocking {
            val remainingPantry = repo.getPantryItemsSnapshot(CookingRepository.GUEST_USER_ID, isGuestMode = true)
            val addShortageCount = repo.addMissingRecipeIngredientsToShoppingList(
                userId = CookingRepository.GUEST_USER_ID,
                recipe = multiSugarRecipe.copy(
                    ingredients = listOf(
                        RecipeIngredient(name = "Azúcar", amount = 300.0, unit = "g"),
                        RecipeIngredient(name = "Azúcar", amount = 200.0, unit = "g")
                    )
                ),
                targetServings = 4,
                currentPantry = remainingPantry,
                isGuestMode = true
            ).getOrThrow()

            assertEquals(1, addShortageCount)
            val shoppingSnapshot = CookingDatabase.getDatabase(context).shoppingDao().getAllShoppingItemsList().map { it.toDomain() }
            assertEquals(1, shoppingSnapshot.size)
            assertEquals(
                "Cumulative shortage should be 150g (350g - 300g covered leaving 50g, next 200g short by 150g)",
                150.0,
                shoppingSnapshot.first().quantity,
                0.001
            )
        }

        CookingDatabase.resetDatabase(context)
    }

    @Test
    fun `transferPurchasedToPantry accumulates multiple shopping rows targeting same pantry ingredient`(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = initFirebaseAndGuest(context)

        val flourItem = PantryItem(id = "pan_flour", userId = CookingRepository.GUEST_USER_ID, name = "Harina", quantity = 1000.0, unit = "g")
        repo.savePantryItem(CookingRepository.GUEST_USER_ID, flourItem, isGuestMode = true).getOrThrow()
        val currentPantry = repo.getPantryItemsSnapshot(CookingRepository.GUEST_USER_ID, isGuestMode = true)

        val purchased = listOf(
            ShoppingItem(id = "s1", userId = CookingRepository.GUEST_USER_ID, name = "Harina", quantity = 250.0, unit = "g", isPurchased = true),
            ShoppingItem(id = "s2", userId = CookingRepository.GUEST_USER_ID, name = "Harina", quantity = 150.0, unit = "g", isPurchased = true)
        )
        purchased.forEach { repo.saveShoppingItem(CookingRepository.GUEST_USER_ID, it, isGuestMode = true, syncToPantry = false).getOrThrow() }

        repo.transferPurchasedToPantry(
            userId = CookingRepository.GUEST_USER_ID,
            purchasedItems = purchased,
            currentPantry = currentPantry,
            isGuestMode = true
        ).getOrThrow()

        val updatedPantry = repo.getPantryItemsSnapshot(CookingRepository.GUEST_USER_ID, isGuestMode = true)
        assertEquals(1, updatedPantry.size)
        assertEquals("1000 + 250 + 150 must accumulate to 1400g", 1400.0, updatedPantry.first().quantity, 0.001)

        CookingDatabase.resetDatabase(context)
    }

    @Test
    fun `concurrent guest repository operations across 30 coroutines complete safely without data corruption`(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = initFirebaseAndGuest(context)

        val jobs = (1..30).map { idx ->
            async(Dispatchers.IO) {
                val r = repo.saveRecipe(
                    CookingRepository.GUEST_USER_ID,
                    Recipe(id = "conc_rec_$idx", title = "Conc Receta $idx", servings = 2),
                    isGuestMode = true
                )
                val p = repo.savePantryItem(
                    CookingRepository.GUEST_USER_ID,
                    PantryItem(id = "conc_pan_$idx", name = "Conc Insumo $idx", quantity = idx.toDouble(), unit = "g"),
                    isGuestMode = true
                )
                val s = repo.saveShoppingItem(
                    CookingRepository.GUEST_USER_ID,
                    ShoppingItem(id = "conc_shop_$idx", name = "Conc Compra $idx", quantity = 1.0, unit = "unidades"),
                    isGuestMode = true,
                    syncToPantry = false
                )
                r.isSuccess && p.isSuccess && s.isSuccess
            }
        }
        val results = jobs.awaitAll()
        assertTrue("All 30 concurrent save transactions should succeed", results.all { it })

        val db = CookingDatabase.getDatabase(context)
        assertEquals(30, db.recipeDao().getAllRecipesList().size)
        assertEquals(30, db.pantryDao().getAllPantryItemsList().size)
        assertEquals(30, db.shoppingDao().getAllShoppingItemsList().size)

        CookingDatabase.resetDatabase(context)
    }

    // -------------------------------------------------------------------------
    // 3. GOOGLE PLAY PUBLISHING READINESS AUDIT
    // -------------------------------------------------------------------------

    @Test
    fun `manifest permissions app_name and providers comply with Google Play policy`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pm = context.packageManager
        val pkgName = context.packageName
        @Suppress("DEPRECATION")
        val pkgInfo = pm.getPackageInfo(
            pkgName,
            PackageManager.GET_PERMISSIONS or PackageManager.GET_PROVIDERS or PackageManager.GET_RECEIVERS
        )

        val appInfo = pkgInfo.applicationInfo!!
        assertTrue(
            "targetSdkVersion must be >= 35 (Android 15) for Google Play, was ${appInfo.targetSdkVersion}",
            appInfo.targetSdkVersion >= 35
        )
        assertEquals("allowBackup must be disabled for clean multi-user isolation", 0, appInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP)

        val requested = pkgInfo.requestedPermissions?.toSet().orEmpty()
        val prohibited = setOf(
            "android.permission.READ_EXTERNAL_STORAGE",
            "android.permission.WRITE_EXTERNAL_STORAGE",
            "android.permission.READ_MEDIA_IMAGES",
            "android.permission.READ_MEDIA_VIDEO",
            "android.permission.REQUEST_INSTALL_PACKAGES",
            "android.permission.QUERY_ALL_PACKAGES"
        )
        val violations = requested.intersect(prohibited)
        assertTrue("Play Policy prohibited permissions present: $violations", violations.isEmpty())

        val fileProvider = pm.getProviderInfo(ComponentName(pkgName, "androidx.core.content.FileProvider"), 0)
        assertFalse("FileProvider must NOT be exported", fileProvider.exported)

        val timerReceiver = pm.getReceiverInfo(ComponentName(pkgName, "com.example.util.TimerAlarmReceiver"), 0)
        assertFalse("TimerAlarmReceiver must NOT be exported", timerReceiver.exported)

        for (lang in listOf("es", "en", "pt", "fr")) {
            AppSettingsPreferences.setLanguageCode(context, lang)
            val loc = LocaleHelper.localizedContext(context)
            val appName = loc.getString(R.string.app_name)
            assertTrue("App name for $lang exceeds 30 chars: $appName", appName.length <= 30)
            assertFalse("App name must not be ALL CAPS or empty", appName.isBlank() || appName == appName.uppercase())
        }
        AppSettingsPreferences.setLanguageCode(context, "")
    }
}
