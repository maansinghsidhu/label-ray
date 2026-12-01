package io.appfactory.labelray.data.repository

import io.appfactory.labelray.data.local.FamilyProfileDao
import io.appfactory.labelray.data.local.FamilyProfileEntity
import io.appfactory.labelray.data.preferences.UserSettings
import io.appfactory.labelray.domain.model.DietaryPreset
import io.appfactory.labelray.domain.model.FamilyMemberProfile
import io.appfactory.labelray.platform.AppTier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class FamilyProfileRepository(
    internal val profileDao: FamilyProfileDao,
) {
    internal val writeMutex = Mutex()

    fun observeProfiles(): Flow<List<FamilyMemberProfile>> = profileDao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    suspend fun ensureDefaultProfile() {
        withContext(Dispatchers.IO) {
            writeMutex.withLock {
                if (profileDao.count() == 0) {
                    profileDao.insert(
                        FamilyProfileEntity(
                            name = "My Profile",
                            avatarColorHex = "#15803D",
                            presetsCsv = listOf(DietaryPreset.VEGAN.id, DietaryPreset.NUT_ALLERGY.id).joinToString(","),
                            customAvoidCsv = "",
                            isActive = true,
                        ),
                    )
                }
            }
        }
    }

    suspend fun getProfilesOnce(): List<FamilyMemberProfile> = withContext(Dispatchers.IO) {
        ensureDefaultProfile()
        profileDao.getAll().map { it.toDomain() }
    }

    suspend fun togglePresetOnProfile(
        profileId: Long,
        preset: DietaryPreset,
    ) {
        withContext(Dispatchers.IO) {
            writeMutex.withLock {
                val current = profileDao.getAll().firstOrNull { it.id == profileId } ?: return@withLock
                val domain = current.toDomain()
                val updatedPresets =
                    if (domain.presets.contains(preset)) {
                        domain.presets - preset
                    } else {
                        domain.presets + preset
                    }
                profileDao.update(domain.copy(presets = updatedPresets).toEntity())
            }
        }
    }

    suspend fun addFamilyMember(
        name: String,
        presets: Set<DietaryPreset>,
        customAvoidTerms: List<String>,
    ): Long = withContext(Dispatchers.IO) {
        writeMutex.withLock {
            val cleanName = sanitizeProfileName(name, fallback = "Family Member")
            val palette = listOf("#15803D", "#2F4F44", "#D97706", "#0F766E", "#7C3AED")
            val existingCount = profileDao.count()
            val color = palette[existingCount % palette.size]
            val boundedPresets = presets.take(MAX_PRESETS_PER_PROFILE)
            val boundedCustom = sanitizeCustomAvoidTerms(customAvoidTerms)
            profileDao.insert(
                FamilyProfileEntity(
                    name = cleanName,
                    avatarColorHex = color,
                    presetsCsv = boundedPresets.joinToString(",") { it.id },
                    customAvoidCsv = encodeCustomAvoidTerms(boundedCustom),
                    isActive = true,
                ),
            )
        }
    }

    suspend fun updateFamilyMember(profile: FamilyMemberProfile) {
        withContext(Dispatchers.IO) {
            writeMutex.withLock {
                val cleanProfile =
                    profile.copy(
                        name = sanitizeProfileName(profile.name, fallback = "Family Member"),
                        presets = profile.presets.take(MAX_PRESETS_PER_PROFILE).toSet(),
                        customAvoidTerms = sanitizeCustomAvoidTerms(profile.customAvoidTerms),
                    )
                profileDao.update(cleanProfile.toEntity())
            }
        }
    }

    suspend fun addCustomAvoidTerm(
        profileId: Long,
        term: String,
    ): Boolean = withContext(Dispatchers.IO) {
        val clean = term.trim().take(MAX_TERM_LENGTH)
        if (clean.length < 2) return@withContext false
        writeMutex.withLock {
            val current = profileDao.getAll().firstOrNull { it.id == profileId }?.toDomain() ?: return@withLock false
            if (current.customAvoidTerms.any { it.equals(clean, ignoreCase = true) }) {
                return@withLock false
            }
            if (current.customAvoidTerms.size >= MAX_CUSTOM_AVOID_TERMS) {
                return@withLock false
            }
            val updated = current.copy(customAvoidTerms = current.customAvoidTerms + clean)
            profileDao.update(updated.toEntity())
            true
        }
    }

    suspend fun removeCustomAvoidTerm(
        profileId: Long,
        term: String,
    ) {
        withContext(Dispatchers.IO) {
            writeMutex.withLock {
                val current = profileDao.getAll().firstOrNull { it.id == profileId }?.toDomain() ?: return@withLock
                val updated = current.copy(customAvoidTerms = current.customAvoidTerms.filterNot { it == term })
                profileDao.update(updated.toEntity())
            }
        }
    }

    suspend fun toggleMemberActive(profileId: Long) {
        withContext(Dispatchers.IO) {
            writeMutex.withLock {
                val all = profileDao.getAll()
                val target = all.firstOrNull { it.id == profileId } ?: return@withLock
                val activeCount = all.count { it.isActive }
                if (target.isActive && activeCount <= 1) return@withLock
                profileDao.update(target.copy(isActive = !target.isActive))
            }
        }
    }

    suspend fun deleteFamilyMember(profileId: Long) {
        withContext(Dispatchers.IO) {
            writeMutex.withLock {
                if (profileDao.count() > 1) {
                    profileDao.deleteById(profileId)
                }
            }
        }
    }

    companion object {
        const val MAX_PROFILE_NAME_LENGTH = 120
        const val MAX_PRESETS_PER_PROFILE = 50
        const val MAX_CUSTOM_AVOID_TERMS = 100
        const val MAX_TERM_LENGTH = 120
        internal const val MAX_IMPORTED_PROFILES = 50

        internal fun sanitizeProfileName(
            raw: String,
            fallback: String,
        ): String = raw.trim().ifEmpty { fallback }.take(MAX_PROFILE_NAME_LENGTH)

        internal fun sanitizeCustomAvoidTerms(terms: List<String>): List<String> = terms
            .map { it.trim().take(MAX_TERM_LENGTH) }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .take(MAX_CUSTOM_AVOID_TERMS)
    }
}

internal suspend fun FamilyProfileRepository.upsertImportedProfiles(profiles: List<FamilyMemberProfile>): Int {
    val cappedProfiles = profiles.take(FamilyProfileRepository.MAX_IMPORTED_PROFILES)
    return withContext(Dispatchers.IO) {
        writeMutex.withLock {
            val existingNames = profileDao.getAll().mapTo(HashSet()) { it.name.trim().lowercase() }
            var added = 0
            for (item in cappedProfiles) {
                val cleanName = FamilyProfileRepository.sanitizeProfileName(item.name, fallback = "Imported Profile")
                if (existingNames.add(cleanName.lowercase())) {
                    profileDao.insert(
                        item
                            .copy(
                                id = 0L,
                                name = cleanName,
                                presets = item.presets.take(FamilyProfileRepository.MAX_PRESETS_PER_PROFILE).toSet(),
                                customAvoidTerms =
                                FamilyProfileRepository.sanitizeCustomAvoidTerms(item.customAvoidTerms),
                            ).toEntity(),
                    )
                    added++
                }
            }
            added
        }
    }
}

fun resolveEffectiveProfilesForScan(
    tier: AppTier,
    allProfiles: List<FamilyMemberProfile>,
    settings: UserSettings,
): List<FamilyMemberProfile> {
    if (allProfiles.isEmpty()) return emptyList()
    return if (tier == AppTier.PRO && settings.familySweepEnabled) {
        allProfiles.filter { it.isActive }.ifEmpty { listOf(allProfiles.first()) }
    } else {
        val single =
            allProfiles.firstOrNull { it.id == settings.activeSingleProfileId }
                ?: allProfiles.first()
        listOf(single.copy(isActive = true))
    }
}

private fun FamilyProfileEntity.toDomain(): FamilyMemberProfile = FamilyMemberProfile(
    id = id,
    name = name,
    avatarColorHex = avatarColorHex,
    presets =
    presetsCsv
        .split(',')
        .mapNotNull { token -> runCatching { DietaryPreset.valueOf(token.trim()) }.getOrNull() }
        .toSet(),
    customAvoidTerms = decodeCustomAvoidTerms(customAvoidCsv),
    isActive = isActive,
)

private fun FamilyMemberProfile.toEntity(): FamilyProfileEntity = FamilyProfileEntity(
    id = id,
    name = name,
    avatarColorHex = avatarColorHex,
    presetsCsv = presets.joinToString(",") { it.id },
    customAvoidCsv = encodeCustomAvoidTerms(customAvoidTerms),
    isActive = isActive,
)

private fun encodeCustomAvoidTerms(terms: List<String>): String {
    val clean = terms.map { it.trim() }.filter { it.isNotEmpty() }
    return Json.encodeToString(clean)
}

private fun decodeCustomAvoidTerms(encoded: String): List<String> {
    val trimmed = encoded.trim()
    val decodedJson =
        if (trimmed.startsWith("[")) {
            runCatching { Json.decodeFromString<List<String>>(trimmed) }.getOrNull()
        } else {
            null
        }
    return when {
        trimmed.isEmpty() -> emptyList()
        decodedJson != null -> decodedJson.map { it.trim() }.filter { it.isNotEmpty() }
        else -> trimmed.split('|').map { it.trim() }.filter { it.isNotEmpty() }
    }
}
