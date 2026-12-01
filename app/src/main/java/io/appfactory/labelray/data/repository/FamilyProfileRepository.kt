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
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class FamilyProfileRepository(
    private val profileDao: FamilyProfileDao,
) {
    fun observeProfiles(): Flow<List<FamilyMemberProfile>> = profileDao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    suspend fun ensureDefaultProfile() {
        withContext(Dispatchers.IO) {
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

    suspend fun getProfilesOnce(): List<FamilyMemberProfile> = withContext(Dispatchers.IO) {
        ensureDefaultProfile()
        profileDao.getAll().map { it.toDomain() }
    }

    suspend fun togglePresetOnProfile(
        profileId: Long,
        preset: DietaryPreset,
    ) {
        withContext(Dispatchers.IO) {
            val current = profileDao.getAll().firstOrNull { it.id == profileId } ?: return@withContext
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

    suspend fun addFamilyMember(
        name: String,
        presets: Set<DietaryPreset>,
        customAvoidTerms: List<String>,
    ): Long = withContext(Dispatchers.IO) {
        val cleanName = name.trim().ifEmpty { "Family Member" }
        val palette = listOf("#15803D", "#2F4F44", "#D97706", "#0F766E", "#7C3AED")
        val existingCount = profileDao.count()
        val color = palette[existingCount % palette.size]
        profileDao.insert(
            FamilyProfileEntity(
                name = cleanName,
                avatarColorHex = color,
                presetsCsv = presets.joinToString(",") { it.id },
                customAvoidCsv = encodeCustomAvoidTerms(customAvoidTerms),
                isActive = true,
            ),
        )
    }

    suspend fun updateFamilyMember(profile: FamilyMemberProfile) {
        withContext(Dispatchers.IO) {
            profileDao.update(profile.toEntity())
        }
    }

    suspend fun toggleMemberActive(profileId: Long) {
        withContext(Dispatchers.IO) {
            val all = profileDao.getAll()
            val target = all.firstOrNull { it.id == profileId } ?: return@withContext
            val activeCount = all.count { it.isActive }
            if (target.isActive && activeCount <= 1) return@withContext
            profileDao.update(target.copy(isActive = !target.isActive))
        }
    }

    suspend fun deleteFamilyMember(profileId: Long) {
        withContext(Dispatchers.IO) {
            if (profileDao.count() > 1) {
                profileDao.deleteById(profileId)
            }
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
