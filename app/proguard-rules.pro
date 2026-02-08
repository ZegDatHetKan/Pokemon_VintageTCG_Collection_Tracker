# ─────────────────────────────────────────────────────────────────────────────
# ProGuard / R8 Rules for Pokemon Vintage Tracker
# ─────────────────────────────────────────────────────────────────────────────

# ==================== General ====================

# Keep source file names and line numbers for crash reports
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep annotations (used by Hilt, Room, Moshi)
-keepattributes *Annotation*

# Keep generic signatures (needed for Kotlin generics, Moshi, etc.)
-keepattributes Signature

# Keep inner classes (needed for companion objects)
-keepattributes InnerClasses

# ==================== Kotlin ====================

# Keep Kotlin Metadata for reflection
-keepattributes RuntimeVisibleAnnotations

-keep class kotlin.Metadata { *; }
-keep class kotlin.reflect.** { *; }

# Kotlin coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# ==================== Enums ====================

# Keep all enum classes (valueOf/values used in Room converters and throughout)
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep all app enums explicitly (used in Room storage, Moshi parsing, UI logic)
-keep class com.pokemonvintage.tracker.domain.model.Edition { *; }
-keep class com.pokemonvintage.tracker.domain.model.Language { *; }
-keep class com.pokemonvintage.tracker.domain.model.Region { *; }
-keep class com.pokemonvintage.tracker.domain.model.Condition { *; }
-keep class com.pokemonvintage.tracker.domain.model.GradingCompany { *; }
-keep class com.pokemonvintage.tracker.domain.model.CollectionTarget { *; }
-keep class com.pokemonvintage.tracker.domain.model.MissingCardPriority { *; }
-keep class com.pokemonvintage.tracker.domain.model.CardRarityCategory { *; }
-keep class com.pokemonvintage.tracker.domain.model.ProgressEditionFilter { *; }

# ==================== Room ====================

# Keep Room entity classes
-keep class com.pokemonvintage.tracker.data.local.entity.** { *; }

# Keep Room DAO query result classes (data classes used in @Query projections)
-keep class com.pokemonvintage.tracker.data.local.dao.CardWithOwnership { *; }
-keep class com.pokemonvintage.tracker.data.local.dao.CardOwnership { *; }
-keep class com.pokemonvintage.tracker.data.local.dao.CardRarityInfo { *; }
-keep class com.pokemonvintage.tracker.data.local.dao.OwnedCardDetail { *; }
-keep class com.pokemonvintage.tracker.data.local.dao.MissingCardInfo { *; }
-keep class com.pokemonvintage.tracker.data.local.dao.CUCardBucketCount { *; }
-keep class com.pokemonvintage.tracker.data.local.dao.BucketOwnershipCount { *; }
-keep class com.pokemonvintage.tracker.data.local.dao.SetWithCompletion { *; }
-keep class com.pokemonvintage.tracker.data.local.dao.OwnedCardWithDetails { *; }
-keep class com.pokemonvintage.tracker.data.local.dao.TradableCardInfo { *; }

# Keep Room database class
-keep class com.pokemonvintage.tracker.data.local.PokemonDatabase { *; }

# Keep Room generated implementation classes
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Dao class * { *; }

# ==================== Moshi ====================

# Keep Moshi @JsonClass annotated classes and their generated adapters
-keep @com.squareup.moshi.JsonClass class * { *; }
-keep class **JsonAdapter { *; }

# Keep Moshi seed data classes explicitly
-keep class com.pokemonvintage.tracker.data.repository.SeedingRepository$SeedSet { *; }
-keep class com.pokemonvintage.tracker.data.repository.SeedingRepository$SeedCard { *; }
-keep class com.pokemonvintage.tracker.data.repository.SeedingRepository$PromoSubsetJson { *; }
-keep class com.pokemonvintage.tracker.data.repository.SeedingRepository$PromoCardJson { *; }
-keep class com.pokemonvintage.tracker.domain.rules.BlackStarExistenceSource$BlackStarEntryJson { *; }

# Keep Moshi's built-in adapters
-keep class com.squareup.moshi.** { *; }
-dontwarn com.squareup.moshi.**

# ==================== Hilt / Dagger ====================

# Keep Hilt-annotated classes
-keep @dagger.hilt.android.lifecycle.HiltViewModel class * { *; }
-keep @dagger.Module class * { *; }
-keep @dagger.hilt.InstallIn class * { *; }
-keep @javax.inject.Singleton class * { *; }

# Keep Dagger generated classes
-keep class dagger.** { *; }
-keep class javax.inject.** { *; }
-keep class * extends dagger.hilt.android.internal.managers.ViewComponentManager$FragmentContextWrapper { *; }

# ==================== AndroidX / Jetpack ====================

# SavedStateHandle / ViewModel
-keep class * extends androidx.lifecycle.ViewModel { *; }
-keep class * extends androidx.lifecycle.AndroidViewModel { *; }

# FileProvider (used for CSV export)
-keep class androidx.core.content.FileProvider { *; }

# Navigation Compose
-keep class * extends androidx.navigation.Navigator { *; }

# ==================== Coil ====================

-dontwarn coil.**
-keep class coil.** { *; }

# ==================== Suppress Warnings ====================

-dontwarn org.bouncycastle.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn javax.annotation.**
