@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package pl.nullpointerstudio.zlotowka.ui.screens.settings

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import pl.nullpointerstudio.zlotowka.BuildConfig
import pl.nullpointerstudio.zlotowka.ZlotowkaApp
import pl.nullpointerstudio.zlotowka.data.NotificationSettings
import pl.nullpointerstudio.zlotowka.domain.AppLanguage
import pl.nullpointerstudio.zlotowka.domain.MascotMood
import pl.nullpointerstudio.zlotowka.domain.tr
import pl.nullpointerstudio.zlotowka.notifications.NotificationChannels
import pl.nullpointerstudio.zlotowka.ui.components.Pill
import pl.nullpointerstudio.zlotowka.ui.components.PrimaryPillButton
import pl.nullpointerstudio.zlotowka.ui.components.SectionLabel
import pl.nullpointerstudio.zlotowka.ui.components.StudioBadge
import pl.nullpointerstudio.zlotowka.ui.components.SurfaceCard
import pl.nullpointerstudio.zlotowka.ui.mascot.Mascot
import pl.nullpointerstudio.zlotowka.ui.theme.Lime
import pl.nullpointerstudio.zlotowka.ui.theme.TextMuted
import pl.nullpointerstudio.zlotowka.ui.theme.TextPrimary
import pl.nullpointerstudio.zlotowka.update.UpdateCard
import pl.nullpointerstudio.zlotowka.update.UpdateTexts

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val app = remember(context) { ZlotowkaApp.from(context) }
    val settings by app.settingsRepository.settings.collectAsState(initial = NotificationSettings())
    val scope = rememberCoroutineScope()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(tr("Ustawienia", "Settings"), color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 16.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Wstecz", "Back"), tint = TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = TextPrimary,
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            SectionLabel(text = tr("Powiadomienia", "Notifications"), modifier = Modifier.padding(top = 12.dp))

            SurfaceCard(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Column(modifier = Modifier.padding(4.dp)) {
                    SettingsToggleRow(
                        label = tr("Codzienne podsumowanie", "Daily summary"),
                        checked = settings.dailySummaryEnabled,
                        onCheckedChange = { enabled ->
                            scope.launch { app.settingsRepository.setDailySummaryEnabled(enabled) }
                        },
                    )
                    SettingsToggleRow(
                        label = tr("Raport tygodniowy", "Weekly report"),
                        checked = settings.weeklyReportEnabled,
                        onCheckedChange = { enabled ->
                            scope.launch { app.settingsRepository.setWeeklyReportEnabled(enabled) }
                        },
                    )
                    SettingsToggleRow(
                        label = tr("Motywacyjne wskazówki", "Motivational tips"),
                        checked = settings.motivationalTipsEnabled,
                        onCheckedChange = { enabled ->
                            scope.launch { app.settingsRepository.setMotivationalTipsEnabled(enabled) }
                        },
                    )
                    SettingsToggleRow(
                        label = tr("Dźwięk powiadomień", "Notification sound"),
                        checked = settings.soundEnabled,
                        onCheckedChange = { enabled ->
                            scope.launch { app.settingsRepository.setSoundEnabled(enabled) }
                        },
                    )
                }
            }

            PrimaryPillButton(
                text = tr("Testuj powiadomienie", "Test notification"),
                modifier = Modifier.padding(top = 20.dp),
                onClick = { NotificationChannels.sendTestNotification(context) },
            )

            // Nazwa po obu stronach, żeby dało się ją znaleźć także w obcym języku.
            SectionLabel(text = tr("Język · Language", "Language · Język"), modifier = Modifier.padding(top = 32.dp))
            LanguageChoice(Modifier.padding(top = 8.dp))

            SurfaceCard(modifier = Modifier.fillMaxWidth().padding(top = 32.dp)) {
                UpdateCard(Modifier.padding(16.dp), remember { UpdateTexts(AppLanguage.polish.value) })
            }

            SectionLabel(text = tr("O aplikacji", "About"), modifier = Modifier.padding(top = 32.dp))
            SurfaceCard(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Mascot(mood = MascotMood.HAPPY, size = 72.dp)
                    Text(
                        text = "ZŁOTÓWKA OS",
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    Text(
                        text = tr("Wersja ${BuildConfig.VERSION_NAME}", "Version ${BuildConfig.VERSION_NAME}"),
                        color = TextMuted,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    StudioBadge(Modifier.padding(top = 20.dp))
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, color = TextPrimary, fontSize = 13.sp)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = Lime),
        )
    }
}

/** Język aplikacji: jak w telefonie, polski albo angielski. */
@Composable
private fun LanguageChoice(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val chosen = AppLanguage.chosen(context)
    Row(modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(null to tr("Jak w telefonie", "Same as phone"), "pl" to "Polski", "en" to "English").forEach { (tag, name) ->
            Pill(
                text = name,
                accent = Lime,
                filled = tag == chosen,
                modifier = Modifier.selectable(selected = tag == chosen, role = Role.RadioButton) {
                    AppLanguage.choose(context, tag)
                    // Od Androida 13 ekran odświeża sam system.
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) (context as? Activity)?.recreate()
                },
            )
        }
    }
}
