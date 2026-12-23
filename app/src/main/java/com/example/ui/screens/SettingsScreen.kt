package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.game.PlayerSaveState
import com.example.ui.theme.DangerRed
import com.example.ui.theme.IndigoCard
import com.example.ui.theme.IndigoElevated
import com.example.ui.theme.IndigoSurface
import com.example.ui.theme.IndigoVoid
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TurquoisePrimary

@Composable
fun SettingsScreen(
    saveState: PlayerSaveState,
    onBack: () -> Unit,
    onMusicToggle: (Boolean) -> Unit,
    onSfxToggle: (Boolean) -> Unit,
    onVibrationToggle: (Boolean) -> Unit,
    onQualityToggle: (Boolean) -> Unit,
    onResetProgress: () -> Unit
) {
    BackHandler { onBack() }
    var showResetDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF141E44), IndigoSurface, IndigoVoid))
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        ScreenTopBar(
            title = "تنظیمات",
            coins = saveState.coins,
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SettingRowCard(
                icon = Icons.Rounded.MusicNote,
                title = "موسیقی پس‌زمینه",
                subtitle = "موسیقی پرانرژی همگام با سرعت دویدن",
                accent = TurquoisePrimary,
                checked = saveState.settings.musicEnabled,
                onCheckedChange = onMusicToggle
            )
            SettingRowCard(
                icon = Icons.Rounded.VolumeUp,
                title = "جلوه‌های صوتی",
                subtitle = "صدای سکه، پرش، سُر خوردن، قدرت‌ها و برخورد",
                accent = SaffronGold,
                checked = saveState.settings.sfxEnabled,
                onCheckedChange = onSfxToggle
            )
            SettingRowCard(
                icon = Icons.Rounded.Vibration,
                title = "لرزش لمسی",
                subtitle = "بازخورد لرزش هنگام پرش، برخورد و فعال شدن قدرت",
                accent = Color(0xFFC084FC),
                checked = saveState.settings.vibrationEnabled,
                onCheckedChange = onVibrationToggle
            )
            SettingRowCard(
                icon = Icons.Rounded.AutoAwesome,
                title = "گرافیک پیشرفته",
                subtitle = "در گوشی‌های میان‌رده می‌توانی برای روان‌تر شدن خاموشش کنی",
                accent = Color(0xFF2EE59D),
                checked = saveState.settings.highQuality,
                onCheckedChange = onQualityToggle
            )

            Spacer(modifier = Modifier.weight(1f))

            GlassCard(
                borderColor = DangerRed.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("بازنشانی داده‌ها", style = MaterialTheme.typography.titleMedium, color = DangerRed)
                        Text(
                            "حذف تمام سکه‌ها، رکوردها و شخصیت‌های خریداری‌شده",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    Button(
                        onClick = { showResetDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(" حذف", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Text(
                text = "فرار بی‌پایان (Endless Rush) • نسخه ۱.۰ • کاملاً آفلاین",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 10.dp)
            )
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = IndigoCard,
            title = { Text("پاکسازی تمام داده‌ها؟", color = TextPrimary) },
            text = {
                Text(
                    "این کار قابل بازگشت نیست. تمام سکه‌ها، رکوردها، ارتقاها و شخصیت‌های بازشده به حالت اولیه برمی‌گردند.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        onResetProgress()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) {
                    Text("بله، پاک کن")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("انصراف", color = TurquoisePrimary)
                }
            }
        )
    }
}

@Composable
private fun SettingRowCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    GlassCard(borderColor = if (checked) accent.copy(alpha = 0.55f) else IndigoElevated) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(24.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = IndigoVoid,
                    checkedTrackColor = accent
                )
            )
        }
    }
}
