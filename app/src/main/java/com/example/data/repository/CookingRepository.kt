package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.local.CookingDatabase
import com.example.data.local.entity.PantryEntity
import com.example.data.local.entity.ProductionLogEntity
import com.example.data.local.entity.RecipeEntity
import com.example.data.local.entity.ShoppingEntity
import com.example.data.model.DistributionConfig
import com.example.data.model.LicenseRecord
import com.example.data.model.PantryItem
import com.example.data.model.ProductionLog
import com.example.data.model.Recipe
import com.example.data.model.RecipeIngredient
import com.example.data.model.ShoppingItem
import com.example.data.sync.FullBackupPayload
import com.example.data.util.OperationType
import com.example.data.util.handleFirestoreError
import com.example.settings.AppSettingsPreferences
import com.example.settings.CurrencyOption
import com.example.util.AppShortcutsUpdater
import com.example.util.ImageUtils
import com.example.util.LocaleHelper
import com.example.util.SampleContentLocalizer
import com.example.util.SecurityUtils
import com.example.util.UnitConverter
import androidx.room.withTransaction
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.WriteBatch
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.UUID

class CookingRepository(
    private val firestore: FirebaseFirestore,
    private val appContext: Context,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        firestore = createConfiguredFirestore(context.applicationContext),
        appContext = context.applicationContext
    )

    companion object {
        private const val TAG = "CookingRepository"
        const val GUEST_USER_ID = "local_guest"

        fun createConfiguredFirestore(context: Context): FirebaseFirestore {
            val databaseId = context.applicationContext.getString(R.string.firestore_database_id)
            val instance = FirebaseFirestore.getInstance(databaseId)
            try {
                val settings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                    .build()
                instance.firestoreSettings = settings
            } catch (_: IllegalStateException) {
                // Settings were already applied on this Firestore instance
            }
            return instance
        }
    }

    val context: Context get() = appContext

    private val localDb by lazy { CookingDatabase.getDatabase(appContext) }
    private val recipeDao get() = localDb.recipeDao()
    private val pantryDao get() = localDb.pantryDao()
    private val shoppingDao get() = localDb.shoppingDao()
    private val productionLogDao get() = localDb.productionLogDao()

    private val bootstrapMutex = Mutex()
    private var bootstrappedKey: String? = null

    private fun loc(): Context = LocaleHelper.localizedContext(appContext)
    private fun defaultProductName(): String = loc().getString(R.string.default_product_name)
    private fun defaultRecipeName(): String = loc().getString(R.string.default_recipe_name)
    private fun untitledRecipeName(): String = loc().getString(R.string.untitled_recipe_name)

    private fun requireCloudUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: error("Debes iniciar sesión con tu cuenta de Google para almacenar o leer tus datos en la nube.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "La sesión de Google cambió; operación cancelada." }
        }
        return uid
    }

    private fun userProfileDoc(userId: String) =
        firestore.collection("users").document(userId)

    private fun recipesCol(userId: String) =
        userProfileDoc(userId).collection("recipes")

    private fun pantryCol(userId: String) =
        userProfileDoc(userId).collection("pantry")

    private fun shoppingCol(userId: String) =
        userProfileDoc(userId).collection("shopping_items")

    private fun productionLogsCol(userId: String) =
        userProfileDoc(userId).collection("production_logs")

    suspend fun clearSessionOnSignOut() = withContext(Dispatchers.IO) {
        bootstrappedKey = null
        AppShortcutsUpdater.clearShortcuts(appContext)
    }

    private suspend fun commitBatchedWrites(ops: List<(WriteBatch) -> Unit>) {
        if (ops.isEmpty()) return
        for (chunk in ops.chunked(450)) {
            val batch = firestore.batch()
            chunk.forEach { op -> op(batch) }
            batch.commit().await()
        }
    }

    // --- SNAPSHOT FETCHERS (Google Cloud vs Local Guest) ---

    suspend fun getPantryItemsSnapshot(
        userId: String,
        isGuestMode: Boolean,
        source: Source = Source.DEFAULT
    ): List<PantryItem> = withContext(Dispatchers.IO) {
        if (isGuestMode) {
            return@withContext pantryDao.getAllPantryItemsList().map { it.toDomain() }
        }
        val uid = requireCloudUserId(userId)
        val snapshot = pantryCol(uid).get(source).await()
        snapshot.toObjects(
            PantryItem::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        ).sortedBy { it.name.lowercase() }
    }

    suspend fun getRecipesSnapshot(
        userId: String,
        isGuestMode: Boolean,
        source: Source = Source.DEFAULT
    ): List<Recipe> = withContext(Dispatchers.IO) {
        if (isGuestMode) {
            return@withContext recipeDao.getAllRecipesList().map { it.toDomain() }
        }
        val uid = requireCloudUserId(userId)
        val snapshot = recipesCol(uid).get(source).await()
        snapshot.toObjects(
            Recipe::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    }

    suspend fun getShoppingItemsSnapshot(
        userId: String,
        isGuestMode: Boolean,
        source: Source = Source.DEFAULT
    ): List<ShoppingItem> = withContext(Dispatchers.IO) {
        if (isGuestMode) {
            return@withContext shoppingDao.getAllShoppingItemsList().map { it.toDomain() }
        }
        val uid = requireCloudUserId(userId)
        val snapshot = shoppingCol(uid).get(source).await()
        snapshot.toObjects(
            ShoppingItem::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        ).sortedWith(
            compareBy<ShoppingItem> { it.isPurchased }
                .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
        )
    }

    /**
     * Initializes either Guest Mode (local Room) or Google Mode (Cloud Firestore),
     * running a one-time cleanup of any untouched auto-seeded starter records left behind by
     * earlier app versions so the app starts 100% empty until the user enters data manually.
     */
    suspend fun ensureSessionBootstrapped(
        userId: String,
        isGuestMode: Boolean,
        forceRefresh: Boolean = false
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val targetKey = if (isGuestMode) GUEST_USER_ID else userId
        bootstrapMutex.withLock {
            if (!forceRefresh && bootstrappedKey == targetKey) return@withLock Result.success(Unit)
            try {
                if (isGuestMode) {
                    purgeLegacyGuestStartersIfNeeded()
                    val localPantry = pantryDao.getAllPantryItemsList()
                    AppShortcutsUpdater.notifyPantryUpdated(appContext, localPantry.map { it.toDomain() })
                    bootstrappedKey = GUEST_USER_ID
                    return@withLock Result.success(Unit)
                }

                val uid = requireCloudUserId(userId)
                val firebaseUser = auth.currentUser
                val profileExistedBefore = syncGoogleAccountProfile(
                    uid = uid,
                    email = firebaseUser?.email.orEmpty(),
                    displayName = firebaseUser?.displayName.orEmpty(),
                    photoUrl = firebaseUser?.photoUrl?.toString().orEmpty()
                )

                purgeLegacyCloudStartersIfNeeded(uid)

                val cloudRecipes = recipesCol(uid).limit(1).get(Source.DEFAULT).await()
                val cloudPantry = pantryCol(uid).limit(1).get(Source.DEFAULT).await()

                if (profileExistedBefore || !cloudRecipes.isEmpty || !cloudPantry.isEmpty) {
                    AppSettingsPreferences.setHasLoggedInBefore(appContext, true)
                }

                bootstrappedKey = uid
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isGuestMode) {
                    handleFirestoreError(e, OperationType.WRITE, "users/$userId")
                } else {
                    Log.e(TAG, "Guest local bootstrap failed", e)
                }
                Result.failure(e)
            }
        }
    }

    private suspend fun purgeLegacyGuestStartersIfNeeded() {
        if (AppSettingsPreferences.hasCleanedLegacyStarters(appContext, GUEST_USER_ID)) return
        val localRecipes = recipeDao.getAllRecipesList().map { it.toDomain() }
        for (recipe in localRecipes) {
            if (SampleContentLocalizer.isLegacyStarterRecipe(recipe) && recipe.id.isNotBlank()) {
                recipeDao.deleteById(recipe.id)
            }
        }
        val localPantry = pantryDao.getAllPantryItemsList().map { it.toDomain() }
        for (item in localPantry) {
            if (SampleContentLocalizer.isLegacyStarterPantryItem(item) && item.id.isNotBlank()) {
                pantryDao.deleteById(item.id)
            }
        }
        AppSettingsPreferences.markLegacyStartersCleaned(appContext, GUEST_USER_ID)
    }

    private suspend fun purgeLegacyCloudStartersIfNeeded(uid: String) {
        val scopeKey = "cloud:$uid"
        if (AppSettingsPreferences.hasCleanedLegacyStarters(appContext, scopeKey)) return
        val ops = mutableListOf<(WriteBatch) -> Unit>()
        val cloudRecipes = getRecipesSnapshot(uid, isGuestMode = false)
        for (recipe in cloudRecipes) {
            if (SampleContentLocalizer.isLegacyStarterRecipe(recipe) && SecurityUtils.isValidDocId(recipe.id)) {
                val docRef = recipesCol(uid).document(recipe.id)
                ops.add { batch -> batch.delete(docRef) }
            }
        }
        val cloudPantry = getPantryItemsSnapshot(uid, isGuestMode = false)
        for (item in cloudPantry) {
            if (SampleContentLocalizer.isLegacyStarterPantryItem(item) && SecurityUtils.isValidDocId(item.id)) {
                val docRef = pantryCol(uid).document(item.id)
                ops.add { batch -> batch.delete(docRef) }
            }
        }
        commitBatchedWrites(ops)
        AppSettingsPreferences.markLegacyStartersCleaned(appContext, scopeKey)
    }

    private suspend fun syncGoogleAccountProfile(
        uid: String,
        email: String,
        displayName: String,
        photoUrl: String
    ): Boolean {
        val docRef = userProfileDoc(uid)
        val safeEmail = email.trim().take(200)
        val safeName = displayName.trim().take(200)
        val safePhoto = photoUrl.trim().take(1000)

        val exists = try {
            docRef.get(Source.DEFAULT).await().exists()
        } catch (_: Exception) {
            false
        }

        if (exists) {
            docRef.update(
                mapOf(
                    "email" to safeEmail,
                    "displayName" to safeName,
                    "photoUrl" to safePhoto,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "email" to safeEmail,
                    "displayName" to safeName,
                    "photoUrl" to safePhoto,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        return exists
    }

    // --- RECIPES ---

    fun observeRecipes(userId: String, isGuestMode: Boolean): Flow<List<Recipe>> {
        if (isGuestMode) {
            return recipeDao.getAllRecipes().map { entities ->
                entities.map { it.toDomain() }
            }
        }
        requireCloudUserId(userId)
        return recipesCol(userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    Recipe::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
    }

    suspend fun saveRecipe(
        userId: String,
        recipe: Recipe,
        isGuestMode: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val docId = sanitizeId(recipe.id, "rec")
        val safeTitle = recipe.title.trim().ifBlank { untitledRecipeName() }.take(200)
        val safeIngredients = recipe.ingredients.take(150).map { ing ->
            ing.copy(
                name = ing.name.trim().take(100),
                amount = SecurityUtils.clampNonNegative(ing.amount),
                unit = ing.unit.trim().ifBlank { "g" }.take(30),
                category = ing.category.trim().ifBlank { "Despensa" }.take(50),
                manualUnitCost = SecurityUtils.clampNonNegative(ing.manualUnitCost)
            )
        }
        val sanitizedRecipe = recipe.copy(
            id = docId,
            title = safeTitle,
            category = recipe.category.trim().take(50),
            servings = recipe.servings.coerceIn(1, 1000),
            prepTimeMinutes = recipe.prepTimeMinutes.coerceIn(0, 1440),
            cookTimeMinutes = recipe.cookTimeMinutes.coerceIn(0, 1440),
            difficulty = recipe.difficulty.trim().take(30),
            ingredients = safeIngredients,
            instructions = recipe.instructions.take(150),
            notes = recipe.notes.take(5000),
            imageUrl = SecurityUtils.sanitizeImageUri(recipe.imageUrl)
        )
        if (isGuestMode) {
            return@withContext try {
                val toSave = sanitizedRecipe.copy(id = docId, userId = GUEST_USER_ID)
                recipeDao.insertOrUpdate(RecipeEntity.fromDomain(toSave))
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed saving recipe locally in guest mode", e)
                Result.failure(e)
            }
        }

        val isNew = recipe.id.isBlank()
        val path = "users/$userId/recipes/$docId"
        try {
            val uid = requireCloudUserId(userId)
            val docRef = recipesCol(uid).document(docId)
            val exists = if (isNew) false else docRef.get(Source.DEFAULT).await().exists()
            if (exists) {
                docRef.update(toRecipeUpdateMap(sanitizedRecipe)).await()
            } else {
                docRef.set(toRecipeCreateMap(uid, sanitizedRecipe)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRecipe(
        userId: String,
        recipeId: String,
        isGuestMode: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!SecurityUtils.isValidDocId(recipeId)) {
            return@withContext Result.failure(IllegalArgumentException("Invalid recipe ID"))
        }
        if (isGuestMode) {
            return@withContext try {
                recipeDao.deleteById(recipeId)
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        val path = "users/$userId/recipes/$recipeId"
        try {
            val uid = requireCloudUserId(userId)
            recipesCol(uid).document(recipeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- PANTRY ---

    fun observePantry(userId: String, isGuestMode: Boolean): Flow<List<PantryItem>> {
        if (isGuestMode) {
            return pantryDao.getAllPantryItems().map { entities ->
                val list = entities.map { it.toDomain() }
                withContext(Dispatchers.IO) {
                    AppShortcutsUpdater.notifyPantryUpdated(appContext, list)
                }
                list
            }
        }
        requireCloudUserId(userId)
        return pantryCol(userId)
            .snapshots()
            .map { snapshot ->
                val list = snapshot.toObjects(
                    PantryItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedBy { it.name.lowercase() }
                withContext(Dispatchers.IO) {
                    AppShortcutsUpdater.notifyPantryUpdated(appContext, list)
                }
                list
            }
    }

    suspend fun savePantryItem(
        userId: String,
        item: PantryItem,
        isGuestMode: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val docId = sanitizeId(item.id, "pan")
        if (isGuestMode) {
            return@withContext try {
                val safeName = item.name.trim().ifBlank { defaultProductName() }.take(100)
                val safeUnit = item.unit.trim().ifBlank { "unidades" }.take(30)
                val toSave = item.copy(
                    id = docId,
                    userId = GUEST_USER_ID,
                    name = safeName,
                    category = item.category.trim().ifBlank { "Despensa" }.take(50),
                    quantity = clampQuantity(item.quantity),
                    unit = safeUnit,
                    minQuantity = clampQuantity(item.minQuantity),
                    cost = SecurityUtils.clampNonNegative(item.cost),
                    costBaseQuantity = SecurityUtils.clampNonNegative(item.costBaseQuantity),
                    expirationDate = item.expirationDate.take(50)
                )
                pantryDao.insertOrUpdate(PantryEntity.fromDomain(toSave))
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        val isNew = item.id.isBlank()
        val path = "users/$userId/pantry/$docId"
        try {
            val uid = requireCloudUserId(userId)
            val docRef = pantryCol(uid).document(docId)
            val exists = if (isNew) false else docRef.get(Source.DEFAULT).await().exists()
            if (exists) {
                docRef.update(toPantryUpdateMap(item)).await()
            } else {
                docRef.set(toPantryCreateMap(uid, item)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePantryStock(
        userId: String,
        itemId: String,
        newQuantity: Double,
        isGuestMode: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!SecurityUtils.isValidDocId(itemId)) {
            return@withContext Result.failure(IllegalArgumentException("Invalid pantry item ID"))
        }
        val clamped = clampQuantity(newQuantity)
        if (isGuestMode) {
            return@withContext try {
                pantryDao.updateQuantity(itemId, clamped)
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        val path = "users/$userId/pantry/$itemId"
        try {
            val uid = requireCloudUserId(userId)
            pantryCol(uid).document(itemId).update(
                mapOf(
                    "quantity" to clamped,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePantryItem(
        userId: String,
        itemId: String,
        isGuestMode: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!SecurityUtils.isValidDocId(itemId)) {
            return@withContext Result.failure(IllegalArgumentException("Invalid pantry item ID"))
        }
        if (isGuestMode) {
            return@withContext try {
                pantryDao.deleteById(itemId)
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        val path = "users/$userId/pantry/$itemId"
        try {
            val uid = requireCloudUserId(userId)
            pantryCol(uid).document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- SHOPPING LIST ---

    fun observeShoppingList(userId: String, isGuestMode: Boolean): Flow<List<ShoppingItem>> {
        if (isGuestMode) {
            return shoppingDao.getAllShoppingItems().map { entities ->
                entities.map { it.toDomain() }
            }
        }
        requireCloudUserId(userId)
        return shoppingCol(userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    ShoppingItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedWith(
                    compareBy<ShoppingItem> { it.isPurchased }
                        .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                )
            }
    }

    suspend fun saveShoppingItem(
        userId: String,
        item: ShoppingItem,
        isGuestMode: Boolean,
        syncToPantry: Boolean = true
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val docId = sanitizeId(item.id, "shop")
        if (isGuestMode) {
            return@withContext try {
                val safeName = item.name.trim().ifBlank { defaultProductName() }.take(100)
                val safeUnit = item.unit.trim().ifBlank { "unidades" }.take(30)
                val toSave = item.copy(
                    id = docId,
                    userId = GUEST_USER_ID,
                    name = safeName,
                    category = item.category.trim().ifBlank { "Despensa" }.take(50),
                    quantity = clampQuantity(item.quantity),
                    unit = safeUnit,
                    recipeSource = item.recipeSource.take(200)
                )
                shoppingDao.insertOrUpdate(ShoppingEntity.fromDomain(toSave))

                if (syncToPantry && toSave.name.isNotBlank()) {
                    val existingPantry = pantryDao.getAllPantryItemsList().map { it.toDomain() }
                    val match = SampleContentLocalizer.indexPantry(existingPantry).findMatch(toSave.name)
                    if (match != null) {
                        val qtyInPantryUnit = UnitConverter.convert(toSave.quantity, toSave.unit, match.unit) ?: toSave.quantity
                        updatePantryStock(GUEST_USER_ID, match.id, qtyInPantryUnit, isGuestMode = true).getOrThrow()
                    } else {
                        savePantryItem(
                            GUEST_USER_ID,
                            PantryItem(
                                name = toSave.name,
                                category = toSave.category.ifBlank { "Despensa" },
                                quantity = toSave.quantity,
                                unit = toSave.unit.ifBlank { "unidades" },
                                minQuantity = 0.0
                            ),
                            isGuestMode = true
                        ).getOrThrow()
                    }
                }
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        val isNew = item.id.isBlank()
        val path = "users/$userId/shopping_items/$docId"
        try {
            val uid = requireCloudUserId(userId)
            val docRef = shoppingCol(uid).document(docId)
            val exists = if (isNew) false else docRef.get(Source.DEFAULT).await().exists()
            if (exists) {
                docRef.update(toShoppingUpdateMap(item)).await()
            } else {
                docRef.set(toShoppingCreateMap(uid, item)).await()
            }

            if (syncToPantry && item.name.isNotBlank()) {
                val existingPantry = pantryCol(uid).get(Source.DEFAULT).await()
                    .toObjects(PantryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                val match = SampleContentLocalizer.indexPantry(existingPantry).findMatch(item.name)
                if (match != null) {
                    val qtyInPantryUnit = UnitConverter.convert(item.quantity, item.unit, match.unit) ?: item.quantity
                    updatePantryStock(uid, match.id, qtyInPantryUnit, isGuestMode = false).getOrThrow()
                } else {
                    savePantryItem(
                        uid,
                        PantryItem(
                            name = item.name.trim(),
                            category = item.category.ifBlank { "Despensa" },
                            quantity = item.quantity,
                            unit = item.unit.ifBlank { "unidades" },
                            minQuantity = 0.0
                        ),
                        isGuestMode = false
                    ).getOrThrow()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleShoppingItemPurchased(
        userId: String,
        itemId: String,
        isPurchased: Boolean,
        isGuestMode: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!SecurityUtils.isValidDocId(itemId)) {
            return@withContext Result.failure(IllegalArgumentException("Invalid shopping item ID"))
        }
        if (isGuestMode) {
            return@withContext try {
                shoppingDao.updatePurchased(itemId, isPurchased)
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        val path = "users/$userId/shopping_items/$itemId"
        try {
            val uid = requireCloudUserId(userId)
            shoppingCol(uid).document(itemId).update(
                mapOf(
                    "isPurchased" to isPurchased,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteShoppingItem(
        userId: String,
        itemId: String,
        isGuestMode: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!SecurityUtils.isValidDocId(itemId)) {
            return@withContext Result.failure(IllegalArgumentException("Invalid shopping item ID"))
        }
        if (isGuestMode) {
            return@withContext try {
                shoppingDao.deleteById(itemId)
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        val path = "users/$userId/shopping_items/$itemId"
        try {
            val uid = requireCloudUserId(userId)
            shoppingCol(uid).document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateShoppingItemQuantity(
        userId: String,
        itemId: String,
        newQuantity: Double,
        isGuestMode: Boolean,
        itemName: String? = null,
        itemUnit: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!SecurityUtils.isValidDocId(itemId)) {
            return@withContext Result.failure(IllegalArgumentException("Invalid shopping item ID"))
        }
        val clamped = clampQuantity(newQuantity)
        if (isGuestMode) {
            return@withContext try {
                shoppingDao.updateQuantity(itemId, clamped)
                if (itemName != null) {
                    val existingPantry = pantryDao.getAllPantryItemsList().map { it.toDomain() }
                    val match = SampleContentLocalizer.indexPantry(existingPantry).findMatch(itemName)
                    if (match != null) {
                        val qtyInPantryUnit = if (!itemUnit.isNullOrBlank()) {
                            UnitConverter.convert(clamped, itemUnit, match.unit) ?: clamped
                        } else clamped
                        updatePantryStock(GUEST_USER_ID, match.id, qtyInPantryUnit, isGuestMode = true).getOrThrow()
                    }
                }
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        val path = "users/$userId/shopping_items/$itemId"
        try {
            val uid = requireCloudUserId(userId)
            shoppingCol(uid).document(itemId).update(
                mapOf(
                    "quantity" to clamped,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (itemName != null) {
                val existingPantry = pantryCol(uid).get(Source.DEFAULT).await()
                    .toObjects(PantryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                val match = SampleContentLocalizer.indexPantry(existingPantry).findMatch(itemName)
                if (match != null) {
                    val qtyInPantryUnit = if (!itemUnit.isNullOrBlank()) {
                        UnitConverter.convert(clamped, itemUnit, match.unit) ?: clamped
                    } else clamped
                    updatePantryStock(uid, match.id, qtyInPantryUnit, isGuestMode = false).getOrThrow()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adjustShoppingItemQuantity(
        userId: String,
        item: ShoppingItem,
        delta: Double,
        isGuestMode: Boolean
    ): Result<Unit> {
        val safeDelta = if (delta.isFinite()) delta else 0.0
        val newQty = clampQuantity(item.quantity + safeDelta)
        return updateShoppingItemQuantity(userId, item.id, newQty, isGuestMode, item.name, item.unit)
    }

    suspend fun clearPurchasedShoppingItems(
        userId: String,
        items: List<ShoppingItem>,
        isGuestMode: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (isGuestMode) {
            return@withContext try {
                shoppingDao.deletePurchased()
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        try {
            val uid = requireCloudUserId(userId)
            val ops = items
                .filter { it.isPurchased && SecurityUtils.isValidDocId(it.id) }
                .map { item ->
                    val ref = shoppingCol(uid).document(item.id)
                    val op: (WriteBatch) -> Unit = { batch -> batch.delete(ref) }
                    op
                }
            commitBatchedWrites(ops)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$userId/shopping_items")
            Result.failure(e)
        }
    }

    suspend fun transferPurchasedToPantry(
        userId: String,
        purchasedItems: List<ShoppingItem>,
        currentPantry: List<PantryItem>,
        isGuestMode: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val uid = if (isGuestMode) GUEST_USER_ID else requireCloudUserId(userId)
            val mutablePantry = currentPantry.toMutableList()
            val runningQtyById = currentPantry.associate { it.id to it.quantity }.toMutableMap()
            var pantryIndex = SampleContentLocalizer.indexPantry(mutablePantry)
            val updatedExistingIds = linkedSetOf<String>()
            val newItemsToCreate = mutableMapOf<String, PantryItem>()

            for (purchased in purchasedItems) {
                val matchingPantry = pantryIndex.findMatch(purchased.name)
                if (matchingPantry != null) {
                    val baseQty = runningQtyById[matchingPantry.id] ?: matchingPantry.quantity
                    val addedInPantryUnit = UnitConverter.convert(
                        amount = purchased.quantity,
                        fromUnit = purchased.unit,
                        toUnit = matchingPantry.unit
                    ) ?: purchased.quantity
                    val newQty = clampQuantity(baseQty + addedInPantryUnit)
                    runningQtyById[matchingPantry.id] = newQty
                    if (newItemsToCreate.containsKey(matchingPantry.id)) {
                        newItemsToCreate[matchingPantry.id] =
                            newItemsToCreate.getValue(matchingPantry.id).copy(quantity = newQty)
                    } else {
                        updatedExistingIds.add(matchingPantry.id)
                    }
                } else {
                    val newId = sanitizeId("", "pan")
                    val created = PantryItem(
                        id = newId,
                        userId = uid,
                        name = purchased.name,
                        category = purchased.category,
                        quantity = clampQuantity(purchased.quantity),
                        unit = purchased.unit,
                        minQuantity = 0.0
                    )
                    mutablePantry.add(created)
                    runningQtyById[newId] = created.quantity
                    newItemsToCreate[newId] = created
                    pantryIndex = SampleContentLocalizer.indexPantry(mutablePantry)
                }
            }

            if (isGuestMode) {
                localDb.withTransaction {
                    for (pantryId in updatedExistingIds) {
                        val qty = runningQtyById[pantryId] ?: continue
                        pantryDao.updateQuantity(pantryId, qty)
                    }
                    if (newItemsToCreate.isNotEmpty()) {
                        pantryDao.insertAll(
                            newItemsToCreate.values.map { p ->
                                PantryEntity.fromDomain(
                                    p.copy(
                                        name = p.name.trim().ifBlank { defaultProductName() }.take(100),
                                        category = p.category.trim().ifBlank { "Despensa" }.take(50),
                                        unit = p.unit.trim().ifBlank { "unidades" }.take(30)
                                    )
                                )
                            }
                        )
                    }
                    for (purchased in purchasedItems) {
                        if (SecurityUtils.isValidDocId(purchased.id)) {
                            shoppingDao.deleteById(purchased.id)
                        }
                    }
                }
            } else {
                val ops = mutableListOf<(WriteBatch) -> Unit>()
                for (pantryId in updatedExistingIds) {
                    if (!SecurityUtils.isValidDocId(pantryId)) continue
                    val qty = runningQtyById[pantryId] ?: continue
                    val ref = pantryCol(uid).document(pantryId)
                    ops.add { batch ->
                        batch.update(ref, mapOf("quantity" to qty, "updatedAt" to FieldValue.serverTimestamp()))
                    }
                }
                for (created in newItemsToCreate.values) {
                    val ref = pantryCol(uid).document(created.id)
                    val payload = toPantryCreateMap(uid, created)
                    ops.add { batch -> batch.set(ref, payload) }
                }
                for (purchased in purchasedItems) {
                    if (SecurityUtils.isValidDocId(purchased.id)) {
                        val ref = shoppingCol(uid).document(purchased.id)
                        ops.add { batch -> batch.delete(ref) }
                    }
                }
                commitBatchedWrites(ops)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isGuestMode) {
                handleFirestoreError(e, OperationType.WRITE, "users/$userId/pantry")
            }
            Result.failure(e)
        }
    }

    suspend fun importInventory(
        userId: String,
        importedItems: List<PantryItem>,
        mergeMode: Boolean,
        isGuestMode: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val uid = if (isGuestMode) GUEST_USER_ID else requireCloudUserId(userId)
            val existing = getPantryItemsSnapshot(uid, isGuestMode)

            fun sanitizeImported(item: PantryItem, forcedId: String): PantryItem = item.copy(
                id = forcedId,
                userId = uid,
                name = item.name.trim().ifBlank { defaultProductName() }.take(100),
                category = item.category.trim().ifBlank { "Despensa" }.take(50),
                quantity = clampQuantity(item.quantity),
                unit = item.unit.trim().ifBlank { "unidades" }.take(30),
                minQuantity = clampQuantity(item.minQuantity),
                cost = SecurityUtils.clampNonNegative(item.cost),
                costBaseQuantity = SecurityUtils.clampNonNegative(item.costBaseQuantity),
                expirationDate = item.expirationDate.take(50)
            )

            if (!mergeMode) {
                val prepared = importedItems.map { sanitizeImported(it, sanitizeId("", "pan")) }
                if (isGuestMode) {
                    localDb.withTransaction {
                        pantryDao.deleteAll()
                        if (prepared.isNotEmpty()) {
                            pantryDao.insertAll(prepared.map { PantryEntity.fromDomain(it) })
                        }
                    }
                } else {
                    val ops = mutableListOf<(WriteBatch) -> Unit>()
                    for (item in existing) {
                        if (SecurityUtils.isValidDocId(item.id)) {
                            val ref = pantryCol(uid).document(item.id)
                            ops.add { batch -> batch.delete(ref) }
                        }
                    }
                    for (item in prepared) {
                        val ref = pantryCol(uid).document(item.id)
                        val payload = toPantryCreateMap(uid, item)
                        ops.add { batch -> batch.set(ref, payload) }
                    }
                    commitBatchedWrites(ops)
                }
            } else {
                val pantryIndex = SampleContentLocalizer.indexPantry(existing)
                val updatedQtyById = mutableMapOf<String, Double>()
                val toInsert = mutableListOf<PantryItem>()

                for (imported in importedItems) {
                    val match = pantryIndex.findMatch(imported.name)
                    if (match != null) {
                        updatedQtyById[match.id] = clampQuantity(imported.quantity)
                    } else {
                        toInsert.add(sanitizeImported(imported, sanitizeId("", "pan")))
                    }
                }

                if (isGuestMode) {
                    localDb.withTransaction {
                        updatedQtyById.forEach { (id, qty) ->
                            pantryDao.updateQuantity(id, qty)
                        }
                        if (toInsert.isNotEmpty()) {
                            pantryDao.insertAll(toInsert.map { PantryEntity.fromDomain(it) })
                        }
                    }
                } else {
                    val ops = mutableListOf<(WriteBatch) -> Unit>()
                    updatedQtyById.forEach { (id, qty) ->
                        if (SecurityUtils.isValidDocId(id)) {
                            val ref = pantryCol(uid).document(id)
                            ops.add { batch ->
                                batch.update(ref, mapOf("quantity" to qty, "updatedAt" to FieldValue.serverTimestamp()))
                            }
                        }
                    }
                    toInsert.forEach { item ->
                        val ref = pantryCol(uid).document(item.id)
                        val payload = toPantryCreateMap(uid, item)
                        ops.add { batch -> batch.set(ref, payload) }
                    }
                    commitBatchedWrites(ops)
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isGuestMode) {
                handleFirestoreError(e, OperationType.WRITE, "users/$userId/pantry")
            }
            Result.failure(e)
        }
    }

    suspend fun addMissingRecipeIngredientsToShoppingList(
        userId: String,
        recipe: Recipe,
        targetServings: Int,
        currentPantry: List<PantryItem>,
        isGuestMode: Boolean
    ): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val uid = if (isGuestMode) GUEST_USER_ID else requireCloudUserId(userId)
            val scale = targetServings.toDouble() / recipe.servings.coerceAtLeast(1)
            val pantryIndex = SampleContentLocalizer.indexPantry(currentPantry)
            val remainingNativeQtyById = mutableMapOf<String, Double>()
            val itemsToAdd = mutableListOf<ShoppingItem>()

            for (ingredient in recipe.ingredients) {
                val neededAmount = Math.round(ingredient.amount * scale * 1000.0) / 1000.0
                val matching = pantryIndex.findMatch(ingredient.name)
                val remainingSnapshot = if (matching != null) {
                    val rem = remainingNativeQtyById[matching.id] ?: matching.quantity
                    matching.copy(quantity = rem)
                } else null
                val available = UnitConverter.availableInTargetUnit(remainingSnapshot, ingredient.unit)

                if (matching != null) {
                    val remNow = remainingNativeQtyById[matching.id] ?: matching.quantity
                    val deductNative = UnitConverter.deductAmountInPantryUnit(neededAmount, ingredient.unit, matching.unit) ?: neededAmount
                    remainingNativeQtyById[matching.id] = (remNow - deductNative).coerceAtLeast(0.0)
                }

                if (available + 0.0001 < neededAmount) {
                    val shortage = Math.round((neededAmount - available) * 1000.0) / 1000.0
                    itemsToAdd.add(
                        ShoppingItem(
                            id = sanitizeId("", "shop"),
                            userId = uid,
                            name = ingredient.name.trim().ifBlank { defaultProductName() }.take(100),
                            category = ingredient.category.trim().ifBlank { "Despensa" }.take(50),
                            quantity = clampQuantity(shortage),
                            unit = ingredient.unit.trim().ifBlank { "unidades" }.take(30),
                            isPurchased = false,
                            recipeSource = loc().getString(R.string.prod_short_servings_fmt, recipe.title, targetServings).take(200)
                        )
                    )
                }
            }

            if (itemsToAdd.isNotEmpty()) {
                if (isGuestMode) {
                    shoppingDao.insertAll(itemsToAdd.map { ShoppingEntity.fromDomain(it) })
                } else {
                    val ops = itemsToAdd.map { item ->
                        val ref = shoppingCol(uid).document(item.id)
                        val payload = toShoppingCreateMap(uid, item)
                        val op: (WriteBatch) -> Unit = { batch -> batch.set(ref, payload) }
                        op
                    }
                    commitBatchedWrites(ops)
                }
            }
            Result.success(itemsToAdd.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isGuestMode) {
                handleFirestoreError(e, OperationType.WRITE, "users/$userId/shopping_items")
            }
            Result.failure(e)
        }
    }

    // --- PRODUCTION LOGS (History & Profit Tracking) ---

    fun observeProductionLogs(userId: String, isGuestMode: Boolean): Flow<List<ProductionLog>> {
        if (isGuestMode) {
            return productionLogDao.getAllLogs().map { entities ->
                entities.map { it.toDomain() }
            }
        }
        requireCloudUserId(userId)
        return productionLogsCol(userId)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.map(::snapshotToProductionLog)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
    }

    suspend fun getProductionLogsSnapshot(
        userId: String,
        isGuestMode: Boolean,
        source: Source = Source.DEFAULT
    ): List<ProductionLog> = withContext(Dispatchers.IO) {
        if (isGuestMode) {
            return@withContext productionLogDao.getAllLogsList().map { it.toDomain() }
        }
        val uid = requireCloudUserId(userId)
        productionLogsCol(uid).get(source).await()
            .documents.map(::snapshotToProductionLog)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    }

    suspend fun recordProductionLog(
        userId: String,
        log: ProductionLog,
        isGuestMode: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val docId = sanitizeId(log.id, "log")
        val safeRecipeId = log.recipeId.trim().take(128).ifBlank { docId }
        val safeTitle = log.recipeTitle.trim().ifBlank { defaultRecipeName() }.take(200)
        val safeScale = SecurityUtils.clampPositive(log.scaleFactor, min = 0.01, max = 10_000.0, fallback = 1.0)
        val safeServings = log.targetServings.coerceIn(1, 100_000)
        val safeTotalCost = SecurityUtils.clampNonNegative(log.totalCost, SecurityUtils.MAX_PRODUCTION_CURRENCY_VALUE)
        val safeSuggestedPrice = SecurityUtils.clampNonNegative(log.suggestedPrice, SecurityUtils.MAX_PRODUCTION_CURRENCY_VALUE)
        val safeMargin = SecurityUtils.clampMarginPercent(log.marginPercent)
        val safeDeducted = log.deductedIngredientsCount.coerceIn(0, 500)
        val safeCurrency = log.currencyCode.trim().ifBlank { "USD" }.take(16)

        if (isGuestMode) {
            return@withContext try {
                val safeLog = log.copy(
                    id = docId,
                    userId = GUEST_USER_ID,
                    recipeId = safeRecipeId,
                    recipeTitle = safeTitle,
                    targetServings = safeServings,
                    scaleFactor = safeScale,
                    totalCost = safeTotalCost,
                    currencyCode = safeCurrency,
                    marginPercent = safeMargin,
                    suggestedPrice = safeSuggestedPrice,
                    deductedIngredientsCount = safeDeducted
                )
                productionLogDao.insertOrUpdate(ProductionLogEntity.fromDomain(safeLog))
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

        val path = "users/$userId/production_logs/$docId"
        try {
            val uid = requireCloudUserId(userId)
            val payload = mapOf(
                "userId" to uid,
                "recipeId" to safeRecipeId,
                "recipeTitle" to safeTitle,
                "servingsProduced" to safeServings,
                "scaleFactor" to safeScale,
                "totalCost" to safeTotalCost,
                "suggestedSellingPrice" to safeSuggestedPrice,
                "currencyCode" to safeCurrency,
                "deductedIngredientsCount" to safeDeducted,
                "createdAt" to FieldValue.serverTimestamp()
            )
            productionLogsCol(uid).document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun snapshotToProductionLog(doc: DocumentSnapshot): ProductionLog {
        val servings = (doc.get("servingsProduced") as? Number)?.toInt()
            ?: (doc.get("targetServings") as? Number)?.toInt()
            ?: 1
        val totalCost = (doc.get("totalCost") as? Number)?.toDouble() ?: 0.0
        val suggestedPrice = (doc.get("suggestedSellingPrice") as? Number)?.toDouble()
            ?: (doc.get("suggestedPrice") as? Number)?.toDouble()
            ?: 0.0
        val computedMargin = (doc.get("marginPercent") as? Number)?.toInt()
            ?: if (totalCost > 0.0 && suggestedPrice >= totalCost) {
                Math.round(((suggestedPrice - totalCost) / totalCost) * 100.0).toInt().coerceIn(0, 500)
            } else {
                0
            }
        return ProductionLog(
            id = doc.id,
            userId = doc.getString("userId").orEmpty(),
            recipeId = doc.getString("recipeId").orEmpty(),
            recipeTitle = doc.getString("recipeTitle").orEmpty(),
            targetServings = servings.coerceAtLeast(1),
            scaleFactor = (doc.get("scaleFactor") as? Number)?.toDouble() ?: 1.0,
            totalCost = totalCost,
            currencyCode = doc.getString("currencyCode").orEmpty().ifBlank { "USD" },
            marginPercent = computedMargin,
            suggestedPrice = suggestedPrice,
            deductedIngredientsCount = (doc.get("deductedIngredientsCount") as? Number)?.toInt() ?: 0,
            createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    // --- GUEST TO CLOUD MIGRATION & FULL BACKUP ---

    suspend fun getLocalGuestRecordCount(): Int = withContext(Dispatchers.IO) {
        try {
            recipeDao.getRecipeCount() +
                pantryDao.getAllPantryItemsList().size +
                shoppingDao.getAllShoppingItemsList().size +
                productionLogDao.getAllLogsList().size
        } catch (_: Exception) {
            0
        }
    }

    suspend fun migrateGuestDataToCloud(cloudUserId: String): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val uid = requireCloudUserId(cloudUserId)
            val ops = mutableListOf<(WriteBatch) -> Unit>()

            val localRecipes = recipeDao.getAllRecipesList().map { it.toDomain() }
            val cloudRecipes = getRecipesSnapshot(uid, isGuestMode = false)
            val cloudRecipeTitles = cloudRecipes.map { it.title.trim().lowercase() }.toHashSet()
            for (r in localRecipes) {
                if (r.title.trim().lowercase() !in cloudRecipeTitles) {
                    val docId = sanitizeId("", "rec")
                    val safeRecipe = sanitizeRecipeForStorage(r, docId, uid)
                    val ref = recipesCol(uid).document(docId)
                    val payload = toRecipeCreateMap(uid, safeRecipe)
                    ops.add { batch -> batch.set(ref, payload) }
                }
            }

            val localPantry = pantryDao.getAllPantryItemsList().map { it.toDomain() }
            val cloudPantry = getPantryItemsSnapshot(uid, isGuestMode = false)
            val cloudPantryNames = cloudPantry.map { it.name.trim().lowercase() }.toHashSet()
            for (p in localPantry) {
                if (p.name.trim().lowercase() !in cloudPantryNames) {
                    val docId = sanitizeId("", "pan")
                    val ref = pantryCol(uid).document(docId)
                    val payload = toPantryCreateMap(uid, p)
                    ops.add { batch -> batch.set(ref, payload) }
                }
            }

            val localShopping = shoppingDao.getAllShoppingItemsList().map { it.toDomain() }
            val cloudShopping = getShoppingItemsSnapshot(uid, isGuestMode = false)
            val cloudShoppingNames = cloudShopping.map { it.name.trim().lowercase() }.toHashSet()
            for (s in localShopping) {
                if (s.name.trim().lowercase() !in cloudShoppingNames) {
                    val docId = sanitizeId("", "shop")
                    val ref = shoppingCol(uid).document(docId)
                    val payload = toShoppingCreateMap(uid, s)
                    ops.add { batch -> batch.set(ref, payload) }
                }
            }

            val localLogs = productionLogDao.getAllLogsList().map { it.toDomain() }
            val cloudLogs = getProductionLogsSnapshot(uid, isGuestMode = false)
            val cloudLogIds = cloudLogs.map { it.id }.toHashSet()
            for (log in localLogs) {
                if (log.id !in cloudLogIds) {
                    val docId = sanitizeId(log.id, "log")
                    val ref = productionLogsCol(uid).document(docId)
                    val payload = toProductionLogCreateMap(uid, docId, log)
                    ops.add { batch -> batch.set(ref, payload) }
                }
            }

            commitBatchedWrites(ops)
            Result.success(ops.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$cloudUserId")
            Result.failure(e)
        }
    }

    suspend fun exportFullBackup(
        userId: String,
        isGuestMode: Boolean
    ): Result<FullBackupPayload> = withContext(Dispatchers.IO) {
        try {
            val recipes = getRecipesSnapshot(userId, isGuestMode)
            val pantry = getPantryItemsSnapshot(userId, isGuestMode)
            val shopping = getShoppingItemsSnapshot(userId, isGuestMode)
            val logs = getProductionLogsSnapshot(userId, isGuestMode)
            Result.success(
                FullBackupPayload(
                    recipes = recipes,
                    pantry = pantry,
                    shopping = shopping,
                    productionLogs = logs,
                    currencyCode = AppSettingsPreferences.getCurrency(appContext).code,
                    marginPercent = AppSettingsPreferences.getMarginPercent(appContext)
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun importFullBackup(
        userId: String,
        payload: FullBackupPayload,
        replaceExisting: Boolean,
        isGuestMode: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val uid = if (isGuestMode) GUEST_USER_ID else requireCloudUserId(userId)

            if (isGuestMode) {
                val preparedRecipes = payload.recipes.map { r ->
                    val docId = sanitizeId(if (replaceExisting) "" else r.id, "rec")
                    sanitizeRecipeForStorage(r, docId, GUEST_USER_ID)
                }
                val preparedPantry = payload.pantry.map { p ->
                    val docId = sanitizeId(if (replaceExisting) "" else p.id, "pan")
                    sanitizePantryForStorage(p, docId, GUEST_USER_ID)
                }
                val preparedShopping = payload.shopping.map { s ->
                    val docId = sanitizeId(if (replaceExisting) "" else s.id, "shop")
                    sanitizeShoppingForStorage(s, docId, GUEST_USER_ID)
                }
                val preparedLogs = payload.productionLogs.map { log ->
                    val docId = sanitizeId(log.id, "log")
                    sanitizeLogForStorage(log, docId, GUEST_USER_ID)
                }

                localDb.withTransaction {
                    if (replaceExisting) {
                        recipeDao.deleteAll()
                        pantryDao.deleteAll()
                        shoppingDao.deleteAll()
                    }
                    if (preparedRecipes.isNotEmpty()) {
                        recipeDao.insertAll(preparedRecipes.map { RecipeEntity.fromDomain(it) })
                    }
                    if (preparedPantry.isNotEmpty()) {
                        pantryDao.insertAll(preparedPantry.map { PantryEntity.fromDomain(it) })
                    }
                    if (preparedShopping.isNotEmpty()) {
                        shoppingDao.insertAll(preparedShopping.map { ShoppingEntity.fromDomain(it) })
                    }
                    if (preparedLogs.isNotEmpty()) {
                        productionLogDao.insertAll(preparedLogs.map { ProductionLogEntity.fromDomain(it) })
                    }
                }
            } else {
                val ops = mutableListOf<(WriteBatch) -> Unit>()
                if (replaceExisting) {
                    for (r in getRecipesSnapshot(uid, isGuestMode = false)) {
                        if (SecurityUtils.isValidDocId(r.id)) {
                            val ref = recipesCol(uid).document(r.id)
                            ops.add { batch -> batch.delete(ref) }
                        }
                    }
                    for (p in getPantryItemsSnapshot(uid, isGuestMode = false)) {
                        if (SecurityUtils.isValidDocId(p.id)) {
                            val ref = pantryCol(uid).document(p.id)
                            ops.add { batch -> batch.delete(ref) }
                        }
                    }
                    for (s in getShoppingItemsSnapshot(uid, isGuestMode = false)) {
                        if (SecurityUtils.isValidDocId(s.id)) {
                            val ref = shoppingCol(uid).document(s.id)
                            ops.add { batch -> batch.delete(ref) }
                        }
                    }
                }

                val existingRecipeIds = if (replaceExisting) emptySet() else getRecipesSnapshot(uid, false).map { it.id }.toHashSet()
                for (r in payload.recipes) {
                    val docId = sanitizeId(if (replaceExisting) "" else r.id, "rec")
                    val sanitized = sanitizeRecipeForStorage(r, docId, uid)
                    val ref = recipesCol(uid).document(docId)
                    if (docId in existingRecipeIds) {
                        val map = toRecipeUpdateMap(sanitized)
                        ops.add { batch -> batch.update(ref, map) }
                    } else {
                        val map = toRecipeCreateMap(uid, sanitized)
                        ops.add { batch -> batch.set(ref, map) }
                    }
                }

                val existingPantryIds = if (replaceExisting) emptySet() else getPantryItemsSnapshot(uid, false).map { it.id }.toHashSet()
                for (p in payload.pantry) {
                    val docId = sanitizeId(if (replaceExisting) "" else p.id, "pan")
                    val ref = pantryCol(uid).document(docId)
                    if (docId in existingPantryIds) {
                        val map = toPantryUpdateMap(p)
                        ops.add { batch -> batch.update(ref, map) }
                    } else {
                        val map = toPantryCreateMap(uid, p)
                        ops.add { batch -> batch.set(ref, map) }
                    }
                }

                val existingShoppingIds = if (replaceExisting) emptySet() else getShoppingItemsSnapshot(uid, false).map { it.id }.toHashSet()
                for (s in payload.shopping) {
                    val docId = sanitizeId(if (replaceExisting) "" else s.id, "shop")
                    val ref = shoppingCol(uid).document(docId)
                    if (docId in existingShoppingIds) {
                        val map = toShoppingUpdateMap(s)
                        ops.add { batch -> batch.update(ref, map) }
                    } else {
                        val map = toShoppingCreateMap(uid, s)
                        ops.add { batch -> batch.set(ref, map) }
                    }
                }

                for (log in payload.productionLogs) {
                    val docId = sanitizeId(log.id, "log")
                    val ref = productionLogsCol(uid).document(docId)
                    val map = toProductionLogCreateMap(uid, docId, log)
                    ops.add { batch -> batch.set(ref, map) }
                }
                commitBatchedWrites(ops)
            }

            payload.currencyCode?.takeIf { it.isNotBlank() }?.let { code ->
                AppSettingsPreferences.setCurrency(appContext, CurrencyOption.fromCode(code))
            }
            payload.marginPercent?.let { margin ->
                AppSettingsPreferences.setMarginPercent(appContext, margin)
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isGuestMode) {
                handleFirestoreError(e, OperationType.WRITE, "users/$userId")
            }
            Result.failure(e)
        }
    }

    // --- COMMERCIAL DISTRIBUTION: UPDATE CHECK, LICENSE & ACCOUNT DELETION ---

    suspend fun fetchDistributionConfig(): DistributionConfig? = withContext(Dispatchers.IO) {
        if (auth.currentUser == null) return@withContext null
        try {
            val doc = firestore.collection("app_config").document("distribution").get(Source.DEFAULT).await()
            if (doc.exists()) {
                DistributionConfig(
                    latestVersionCode = (doc.get("latestVersionCode") as? Number)?.toInt() ?: 0,
                    latestVersionName = doc.getString("latestVersionName").orEmpty(),
                    minRequiredVersionCode = (doc.get("minRequiredVersionCode") as? Number)?.toInt() ?: 0,
                    updateUrl = (doc.getString("updateUrl").orEmpty().ifBlank {
                        doc.getString("downloadUrl").orEmpty()
                    }).takeIf { SecurityUtils.isSafeHttpsUrl(it) }.orEmpty(),
                    updateNotes = doc.getString("updateNotes").orEmpty().ifBlank {
                        doc.getString("releaseNotes").orEmpty()
                    },
                    requireLicense = doc.getBoolean("requireLicense") ?: false,
                    supportContact = doc.getString("supportContact").orEmpty(),
                    githubRepo = doc.getString("githubRepo").orEmpty()
                )
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun verifyOrClaimLicense(userId: String, rawCode: String): Result<LicenseRecord> = withContext(Dispatchers.IO) {
        val cleanCode = rawCode.trim()
        if (!SecurityUtils.isValidDocId(cleanCode)) {
            return@withContext Result.failure(IllegalArgumentException("Invalid license key format"))
        }
        try {
            val uid = requireCloudUserId(userId)
            val docRef = firestore.collection("licenses").document(cleanCode)
            // Strict Source.SERVER verification — offline cache cannot spoof or bypass license checks
            val serverSnap = docRef.get(Source.SERVER).await()
            if (!serverSnap.exists()) {
                return@withContext Result.failure(IllegalStateException("License not found"))
            }

            val userEmail = (auth.currentUser?.email ?: "").trim().take(200)
            val claimedRecord = firestore.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (!snap.exists()) {
                    throw IllegalStateException("License not found")
                }
                val active = snap.getBoolean("active") ?: false
                if (!active) {
                    throw IllegalStateException("Inactive license")
                }
                val expiresAt = snap.getTimestamp("expiresAt")
                if (expiresAt != null && expiresAt.toDate().time <= System.currentTimeMillis()) {
                    throw IllegalStateException("License expired")
                }
                val assignedUid = snap.getString("assignedUid").orEmpty().ifBlank {
                    snap.getString("assignedUserId").orEmpty()
                }
                val assignedEmail = snap.getString("assignedEmail").orEmpty()
                val activatedAt = snap.getTimestamp("activatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                val tier = snap.getString("tier").orEmpty().ifBlank { "pro" }
                val notes = snap.getString("notes").orEmpty()

                if (assignedUid.isNotBlank() && assignedUid != uid) {
                    throw IllegalStateException("License already claimed")
                }
                if (assignedUid.isBlank()) {
                    tx.update(
                        docRef,
                        mapOf(
                            "assignedUid" to uid,
                            "assignedEmail" to userEmail,
                            "activatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                LicenseRecord(
                    code = cleanCode,
                    active = true,
                    assignedUid = uid,
                    assignedEmail = assignedEmail.ifBlank { userEmail },
                    activatedAt = activatedAt,
                    tier = tier,
                    notes = notes
                )
            }.await()

            AppSettingsPreferences.setLicenseKey(appContext, uid, cleanCode)
            Result.success(claimedRecord)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "licenses/$cleanCode")
            Result.failure(e)
        }
    }

    suspend fun deleteAccountAndCloudData(userId: String, isGuestMode: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (isGuestMode) {
                localDb.withTransaction {
                    recipeDao.deleteAll()
                    pantryDao.deleteAll()
                    shoppingDao.deleteAll()
                    productionLogDao.deleteAll()
                }
                bootstrappedKey = null
                AppSettingsPreferences.clearDriveSyncInfo(appContext)
                AppSettingsPreferences.clearActiveLicenseScope(appContext)
                AppShortcutsUpdater.clearShortcuts(appContext)
                return@withContext Result.success(Unit)
            }

            val uid = requireCloudUserId(userId)
            val cols = listOf(recipesCol(uid), pantryCol(uid), shoppingCol(uid), productionLogsCol(uid))
            val ops = mutableListOf<(WriteBatch) -> Unit>()
            for (col in cols) {
                val docs = col.get(Source.DEFAULT).await()
                for (d in docs.documents) {
                    val ref = d.reference
                    ops.add { batch -> batch.delete(ref) }
                }
            }
            commitBatchedWrites(ops)
            try {
                userProfileDoc(uid).delete().await()
            } catch (_: Exception) {
            }
            try {
                auth.currentUser?.delete()?.await()
            } catch (e: FirebaseAuthRecentLoginRequiredException) {
                Log.w(TAG, "Recent login required for Firebase Auth delete; cloud Firestore data already deleted", e)
                auth.signOut()
            }
            bootstrappedKey = null
            AppSettingsPreferences.clearDriveSyncInfo(appContext)
            AppSettingsPreferences.clearLicenseKey(appContext, uid)
            AppShortcutsUpdater.clearShortcuts(appContext)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isGuestMode) {
                handleFirestoreError(e, OperationType.DELETE, "users/$userId")
            }
            Result.failure(e)
        }
    }

    // --- PAYLOAD HELPERS (Strict 1:1 parity with firestore.rules) ---

    private fun sanitizeRecipeForStorage(recipe: Recipe, docId: String, uid: String): Recipe {
        val safeTitle = recipe.title.trim().ifBlank { untitledRecipeName() }.take(200)
        val safeIngredients = recipe.ingredients.take(150).map { ing ->
            ing.copy(
                name = ing.name.trim().take(100),
                amount = SecurityUtils.clampNonNegative(ing.amount),
                unit = ing.unit.trim().ifBlank { "g" }.take(30),
                category = ing.category.trim().ifBlank { "Despensa" }.take(50),
                manualUnitCost = SecurityUtils.clampNonNegative(ing.manualUnitCost)
            )
        }
        return recipe.copy(
            id = docId,
            userId = uid,
            title = safeTitle,
            category = recipe.category.trim().take(50),
            servings = recipe.servings.coerceIn(1, 1000),
            prepTimeMinutes = recipe.prepTimeMinutes.coerceIn(0, 1440),
            cookTimeMinutes = recipe.cookTimeMinutes.coerceIn(0, 1440),
            difficulty = recipe.difficulty.trim().take(30),
            ingredients = safeIngredients,
            instructions = recipe.instructions.take(150),
            notes = recipe.notes.take(5000),
            imageUrl = SecurityUtils.sanitizeImageUri(recipe.imageUrl)
        )
    }

    private fun sanitizePantryForStorage(item: PantryItem, docId: String, uid: String): PantryItem {
        val safeName = item.name.trim().ifBlank { defaultProductName() }.take(100)
        val safeUnit = item.unit.trim().ifBlank { "unidades" }.take(30)
        return item.copy(
            id = docId,
            userId = uid,
            name = safeName,
            category = item.category.trim().ifBlank { "Despensa" }.take(50),
            quantity = clampQuantity(item.quantity),
            unit = safeUnit,
            minQuantity = clampQuantity(item.minQuantity),
            cost = SecurityUtils.clampNonNegative(item.cost),
            costBaseQuantity = SecurityUtils.clampNonNegative(item.costBaseQuantity),
            expirationDate = item.expirationDate.take(50)
        )
    }

    private fun sanitizeShoppingForStorage(item: ShoppingItem, docId: String, uid: String): ShoppingItem {
        val safeName = item.name.trim().ifBlank { defaultProductName() }.take(100)
        val safeUnit = item.unit.trim().ifBlank { "unidades" }.take(30)
        return item.copy(
            id = docId,
            userId = uid,
            name = safeName,
            category = item.category.trim().ifBlank { "Despensa" }.take(50),
            quantity = clampQuantity(item.quantity),
            unit = safeUnit,
            recipeSource = item.recipeSource.take(200)
        )
    }

    private fun sanitizeLogForStorage(log: ProductionLog, docId: String, uid: String): ProductionLog {
        return log.copy(
            id = docId,
            userId = uid,
            recipeId = log.recipeId.trim().take(128).ifBlank { docId },
            recipeTitle = log.recipeTitle.trim().ifBlank { defaultRecipeName() }.take(200),
            targetServings = log.targetServings.coerceIn(1, 100_000),
            scaleFactor = SecurityUtils.clampPositive(log.scaleFactor, min = 0.01, max = 10_000.0, fallback = 1.0),
            totalCost = SecurityUtils.clampNonNegative(log.totalCost, SecurityUtils.MAX_PRODUCTION_CURRENCY_VALUE),
            currencyCode = log.currencyCode.trim().ifBlank { "USD" }.take(16),
            marginPercent = SecurityUtils.clampMarginPercent(log.marginPercent),
            suggestedPrice = SecurityUtils.clampNonNegative(log.suggestedPrice, SecurityUtils.MAX_PRODUCTION_CURRENCY_VALUE),
            deductedIngredientsCount = log.deductedIngredientsCount.coerceIn(0, 500)
        )
    }

    private fun toProductionLogCreateMap(uid: String, docId: String, log: ProductionLog): Map<String, Any> {
        val safe = sanitizeLogForStorage(log, docId, uid)
        return mapOf(
            "userId" to uid,
            "recipeId" to safe.recipeId,
            "recipeTitle" to safe.recipeTitle,
            "servingsProduced" to safe.targetServings,
            "scaleFactor" to safe.scaleFactor,
            "totalCost" to safe.totalCost,
            "suggestedSellingPrice" to safe.suggestedPrice,
            "currencyCode" to safe.currencyCode,
            "deductedIngredientsCount" to safe.deductedIngredientsCount,
            "createdAt" to FieldValue.serverTimestamp()
        )
    }

    private fun sanitizeId(rawId: String, prefix: String): String {
        val cleaned = rawId.trim().replace("[^a-zA-Z0-9_\\-]".toRegex(), "_")
        return if (cleaned.isNotBlank() && cleaned.length <= 128) {
            cleaned
        } else {
            "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        }
    }

    private fun clampQuantity(value: Double): Double {
        val nonNeg = SecurityUtils.clampNonNegative(value)
        return Math.round(nonNeg * 10_000.0) / 10_000.0
    }

    private fun toIngredientsList(ingredients: List<RecipeIngredient>): List<Map<String, Any>> {
        return ingredients.take(150).map { ing ->
            mapOf(
                "name" to ing.name.trim().take(100),
                "amount" to SecurityUtils.clampNonNegative(ing.amount),
                "unit" to ing.unit.trim().ifBlank { "g" }.take(30),
                "category" to ing.category.trim().ifBlank { "Despensa" }.take(50),
                "manualUnitCost" to SecurityUtils.clampNonNegative(ing.manualUnitCost)
            )
        }
    }

    private fun toRecipeCreateMap(uid: String, recipe: Recipe): Map<String, Any> {
        val safeTitle = recipe.title.trim().ifBlank { untitledRecipeName() }.take(200)
        return mapOf(
            "userId" to uid,
            "title" to safeTitle,
            "category" to recipe.category.trim().take(50),
            "servings" to recipe.servings.coerceIn(1, 1000),
            "prepTimeMinutes" to recipe.prepTimeMinutes.coerceIn(0, 1440),
            "cookTimeMinutes" to recipe.cookTimeMinutes.coerceIn(0, 1440),
            "difficulty" to recipe.difficulty.trim().take(30),
            "ingredients" to toIngredientsList(recipe.ingredients),
            "instructions" to recipe.instructions.take(150),
            "notes" to recipe.notes.take(5000),
            "imageUrl" to SecurityUtils.sanitizeImageUri(recipe.imageUrl),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    private fun toRecipeUpdateMap(recipe: Recipe): Map<String, Any> {
        val safeTitle = recipe.title.trim().ifBlank { untitledRecipeName() }.take(200)
        return mapOf(
            "title" to safeTitle,
            "category" to recipe.category.trim().take(50),
            "servings" to recipe.servings.coerceIn(1, 1000),
            "prepTimeMinutes" to recipe.prepTimeMinutes.coerceIn(0, 1440),
            "cookTimeMinutes" to recipe.cookTimeMinutes.coerceIn(0, 1440),
            "difficulty" to recipe.difficulty.trim().take(30),
            "ingredients" to toIngredientsList(recipe.ingredients),
            "instructions" to recipe.instructions.take(150),
            "notes" to recipe.notes.take(5000),
            "imageUrl" to SecurityUtils.sanitizeImageUri(recipe.imageUrl),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    private fun toPantryCreateMap(uid: String, item: PantryItem): Map<String, Any> {
        val safeName = item.name.trim().ifBlank { defaultProductName() }.take(100)
        val safeUnit = item.unit.trim().ifBlank { "unidades" }.take(30)
        return mapOf(
            "userId" to uid,
            "name" to safeName,
            "category" to item.category.trim().ifBlank { "Despensa" }.take(50),
            "quantity" to clampQuantity(item.quantity),
            "unit" to safeUnit,
            "minQuantity" to clampQuantity(item.minQuantity),
            "cost" to SecurityUtils.clampNonNegative(item.cost),
            "costBaseQuantity" to SecurityUtils.clampNonNegative(item.costBaseQuantity),
            "expirationDate" to item.expirationDate.take(50),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    private fun toPantryUpdateMap(item: PantryItem): Map<String, Any> {
        val safeName = item.name.trim().ifBlank { defaultProductName() }.take(100)
        val safeUnit = item.unit.trim().ifBlank { "unidades" }.take(30)
        return mapOf(
            "name" to safeName,
            "category" to item.category.trim().ifBlank { "Despensa" }.take(50),
            "quantity" to clampQuantity(item.quantity),
            "unit" to safeUnit,
            "minQuantity" to clampQuantity(item.minQuantity),
            "cost" to SecurityUtils.clampNonNegative(item.cost),
            "costBaseQuantity" to SecurityUtils.clampNonNegative(item.costBaseQuantity),
            "expirationDate" to item.expirationDate.take(50),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    private fun toShoppingCreateMap(uid: String, item: ShoppingItem): Map<String, Any> {
        val safeName = item.name.trim().ifBlank { defaultProductName() }.take(100)
        val safeUnit = item.unit.trim().ifBlank { "unidades" }.take(30)
        return mapOf(
            "userId" to uid,
            "name" to safeName,
            "category" to item.category.trim().ifBlank { "Despensa" }.take(50),
            "quantity" to clampQuantity(item.quantity),
            "unit" to safeUnit,
            "isPurchased" to item.isPurchased,
            "recipeSource" to item.recipeSource.take(200),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    private fun toShoppingUpdateMap(item: ShoppingItem): Map<String, Any> {
        val safeName = item.name.trim().ifBlank { defaultProductName() }.take(100)
        val safeUnit = item.unit.trim().ifBlank { "unidades" }.take(30)
        return mapOf(
            "name" to safeName,
            "category" to item.category.trim().ifBlank { "Despensa" }.take(50),
            "quantity" to clampQuantity(item.quantity),
            "unit" to safeUnit,
            "isPurchased" to item.isPurchased,
            "recipeSource" to item.recipeSource.take(200),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}
