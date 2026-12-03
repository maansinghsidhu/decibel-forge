package io.appfactory.decibelforge.ui.screens.settings

import androidx.annotation.StringRes
import io.appfactory.decibelforge.R

enum class LegalDocType(val title: String) {
    PRIVACY("Privacy Policy"),
    TERMS("Terms of Service"),
    LICENSES("Open-Source Licenses"),
    ;

    @get:StringRes
    val titleRes: Int
        get() =
            when (this) {
                PRIVACY -> R.string.legal_privacy_title
                TERMS -> R.string.legal_terms_title
                LICENSES -> R.string.legal_licenses_title
            }
}
