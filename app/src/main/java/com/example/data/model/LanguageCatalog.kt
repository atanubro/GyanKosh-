package com.example.data.model

data class SupportedLanguage(
    val code: String,
    val englishName: String,
    val nativeName: String
)

object LanguageCatalog {
    // English + 13 Major Indian Languages
    val allLanguages: List<SupportedLanguage> = listOf(
        SupportedLanguage("en", "English", "English"),
        SupportedLanguage("hi", "Hindi", "हिन्दी"),
        SupportedLanguage("bn", "Bengali", "বাংলা"),
        SupportedLanguage("ta", "Tamil", "தமிழ்"),
        SupportedLanguage("te", "Telugu", "తెలుగు"),
        SupportedLanguage("mr", "Marathi", "मराठी"),
        SupportedLanguage("gu", "Gujarati", "ગુજરાતી"),
        SupportedLanguage("kn", "Kannada", "ಕನ್ನಡ"),
        SupportedLanguage("ml", "Malayalam", "മലയാളം"),
        SupportedLanguage("pa", "Punjabi", "ਪੰਜਾਬੀ"),
        SupportedLanguage("or", "Odia", "ଓଡ଼ିଆ"),
        SupportedLanguage("as", "Assamese", "অসমীয়া"),
        SupportedLanguage("ur", "Urdu", "اردو"),
        SupportedLanguage("sa", "Sanskrit", "संस्कृतम्")
    )

    fun byCode(code: String): SupportedLanguage =
        allLanguages.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: allLanguages.first()
}
