package com.example.util

object PartnerDisplayFormatter {
    const val DEFAULT_PARTNER_NAME = "Mahadev Rajlaxmi Biswas"
    private const val LEGACY_PARTNER_NAME = "Subhom Express Kolkata"
    const val DEFAULT_PARTNER_BRANCH_LABEL = "(Export Kolkata)"
    const val ALL_INDIA_LABEL = "All India"

    fun normalizePartnerName(rawName: String): String {
        val trimmed = rawName.trim()
        return if (trimmed.isEmpty() || trimmed.equals(LEGACY_PARTNER_NAME, ignoreCase = true)) {
            DEFAULT_PARTNER_NAME
        } else {
            trimmed
        }
    }

    fun extractPinCodes(servicePincodes: String): String {
        return servicePincodes
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.equals(ALL_INDIA_LABEL, ignoreCase = true) }
            .joinToString(", ")
    }

    fun shouldShowAllIndia(servicePincodes: String): Boolean {
        return servicePincodes.contains(ALL_INDIA_LABEL, ignoreCase = true) ||
            servicePincodes.trim().isEmpty()
    }
}
