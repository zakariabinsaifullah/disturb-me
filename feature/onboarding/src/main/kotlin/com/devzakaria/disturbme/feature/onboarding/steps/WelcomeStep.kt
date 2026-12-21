package com.devzakaria.disturbme.feature.onboarding.steps

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.devzakaria.disturbme.core.designsystem.component.SelectableOptionCard
import com.devzakaria.disturbme.core.designsystem.component.TimeOfDaySky
import com.devzakaria.disturbme.core.designsystem.icon.DmIcons
import com.devzakaria.disturbme.core.designsystem.theme.DmTheme
import com.devzakaria.disturbme.core.designsystem.theme.SkyPhase
import com.devzakaria.disturbme.core.model.AppLanguage
import com.devzakaria.disturbme.feature.onboarding.R

/** P3.1: the app mark on a night sky, then the language choice. Both names are always in their own script. */
@Composable
internal fun WelcomeStep(
    language: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.verticalScroll(rememberScrollState())) {
        WelcomeHero()
        LanguageChoice(language, onSelectLanguage)
    }
}

@Composable
private fun WelcomeHero() {
    TimeOfDaySky(
        SkyPhase.ISHA,
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 32.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                Modifier.size(88.dp).clip(CircleShape).background(DmTheme.colors.glass),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    DmIcons.Crescent,
                    contentDescription = null,
                    tint = DmTheme.colors.gold,
                    modifier = Modifier.size(48.dp),
                )
            }
            Text(
                "Disturb Me",
                style = MaterialTheme.typography.displaySmall,
                color = DmTheme.colors.onSky,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(R.string.onb_tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = DmTheme.colors.onSkyMuted,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun LanguageChoice(language: AppLanguage, onSelectLanguage: (AppLanguage) -> Unit) {
    Column(
        Modifier.padding(horizontal = DmTheme.spacing.screen, vertical = DmTheme.spacing.xl),
        verticalArrangement = Arrangement.spacedBy(DmTheme.spacing.md),
    ) {
        Text(
            stringResource(R.string.onb_language_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        // Each language is written in its own script so anyone can find theirs.
        SelectableOptionCard(
            title = "বাংলা",
            description = "Bangla",
            icon = Icons.Rounded.Translate,
            selected = language == AppLanguage.BANGLA,
            onClick = { onSelectLanguage(AppLanguage.BANGLA) },
        )
        SelectableOptionCard(
            title = "English",
            description = "ইংরেজি",
            icon = Icons.Rounded.Translate,
            selected = language == AppLanguage.ENGLISH,
            onClick = { onSelectLanguage(AppLanguage.ENGLISH) },
        )
        Text(
            stringResource(R.string.onb_language_change_later),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
