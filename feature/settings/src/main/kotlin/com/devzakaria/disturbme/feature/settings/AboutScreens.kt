package com.devzakaria.disturbme.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.devzakaria.disturbme.core.designsystem.component.DmCard
import com.devzakaria.disturbme.core.designsystem.theme.DmTheme

/** P8.20: what the app keeps and where. Every claim here is checked against the manifest. */
@Composable
internal fun PrivacyScreen(modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(DmTheme.spacing.screen),
    ) {
        Text(stringResource(R.string.privacy_body), style = MaterialTheme.typography.bodyLarge)
    }
}

/** One open-source work the app ships. */
private data class Licence(val name: String, val licence: String, val url: String)

private val LICENCES = listOf(
    Licence("Adhan Java", "MIT", "github.com/batoulapps/adhan-java"),
    Licence("bangladesh-geocode", "MIT", "github.com/nuhil/bangladesh-geocode"),
    Licence("Plus Jakarta Sans", "SIL Open Font License 1.1", "github.com/tokotype/PlusJakartaSans"),
    Licence("Hind Siliguri", "SIL Open Font License 1.1", "github.com/itfoundry/hind-siliguri"),
    Licence("Amiri", "SIL Open Font License 1.1", "github.com/aliftype/amiri"),
    Licence("AndroidX, Jetpack Compose, Room, WorkManager", "Apache License 2.0", "developer.android.com/jetpack"),
    Licence("Dagger Hilt", "Apache License 2.0", "dagger.dev/hilt"),
    Licence("Kotlin, kotlinx.coroutines, kotlinx.serialization", "Apache License 2.0", "kotlinlang.org"),
    Licence("Material Symbols", "Apache License 2.0", "fonts.google.com/icons"),
)

@Composable
internal fun LicencesScreen(modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(DmTheme.spacing.screen),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.licences_intro), style = MaterialTheme.typography.bodyLarge)
        LICENCES.forEach { l ->
            DmCard(Modifier.fillMaxWidth()) {
                Text(l.name, style = MaterialTheme.typography.titleSmall)
                Text(
                    "${l.licence} · ${l.url}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
