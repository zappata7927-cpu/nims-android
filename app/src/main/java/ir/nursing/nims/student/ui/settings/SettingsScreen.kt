@file:OptIn(ExperimentalMaterial3Api::class)

package ir.nursing.nims.student.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.nursing.nims.student.BuildConfig
import ir.nursing.nims.student.core.util.Formatters
import ir.nursing.nims.student.ui.logbook.InfoRow

/**
 * تنظیمات دانشجو: حساب کاربری، اتصال تلگرام با کد یک‌بارمصرف، وضعیت همگام‌سازی،
 * خروج از حساب و اطلاعات اپلیکیشن.
 */
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showLogoutConfirm by rememberSaveable { mutableStateOf(false) }
    var showUnlinkConfirm by rememberSaveable { mutableStateOf(false) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(text = "تنظیمات") },
                    actions = {
                        IconButton(onClick = { viewModel.refreshTelegramStatus() }) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "استعلام مجدد وضعیت",
                            )
                        }
                    },
                )
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // ---------------- حساب کاربری ----------------
                SettingsCard(title = "حساب کاربری") {
                    val profile = state.profile
                    if (profile == null) {
                        Text(
                            text = "پروفایل بارگیری نشده است؛ پس از اتصال به اینترنت به‌روزرسانی می‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        InfoRow(label = "نام و نام خانوادگی", value = profile.fullName)
                        InfoRow(
                            label = "شماره دانشجویی",
                            value = Formatters.toPersianDigits(profile.studentNumber),
                        )
                        InfoRow(label = "ترم", value = profile.term)
                        InfoRow(label = "بخش فعلی", value = profile.currentDepartment)
                        InfoRow(label = "مربی", value = profile.professorName)
                        if (profile.groups.isNotEmpty()) {
                            InfoRow(
                                label = "گروه کارآموزی",
                                value = profile.groups.joinToString("، ") { it.name },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = { showLogoutConfirm = true },
                        enabled = !state.loggingOut,
                        modifier = Modifier.fillMaxWidth(),
                        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                    ) {
                        if (state.loggingOut) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(text = "خروج از حساب کاربری")
                    }
                }

                // ---------------- اتصال تلگرام ----------------
                SettingsCard(title = "اتصال تلگرام") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.foundation.layout.Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(
                                        color = when {
                                            !state.telegramStatusKnown -> MaterialTheme.colorScheme.outline
                                            state.telegramLinked -> Color(0xFF2E7D32)
                                            else -> MaterialTheme.colorScheme.error
                                        },
                                        shape = CircleShape,
                                    ),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when {
                                    !state.telegramStatusKnown -> "در حال استعلام…"
                                    state.telegramLinked ->
                                        "متصل${state.telegramUsername?.let { " (@$it)" } ?: ""}"
                                    else -> "متصل نیست"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    if (!state.telegramError.isNullOrBlank()) {
                        Text(
                            text = state.telegramError.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    if (state.telegramLinked) {
                        Text(
                            text = "حساب تلگرام شما به سامانه متصل است؛ یادآوری جلسات و اطلاعیه‌ها از طریق ربات برای شما ارسال می‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = { showUnlinkConfirm = true },
                            enabled = !state.unlinking,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (state.unlinking) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(text = "قطع اتصال")
                        }
                    } else if (state.otp == null) {
                        Text(
                            text = "برای دریافت یادآوری‌ها و اطلاعیه‌ها در ربات تلگرام، کد اتصال بگیرید و آن را در ربات وارد کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = { viewModel.requestTelegramOtp() },
                            enabled = !state.requestingOtp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (state.requestingOtp) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(text = "دریافت کد اتصال")
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "کد اتصال شما:",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    text = state.otp.orEmpty().map { Formatters.toPersianDigits(it.toString()) }
                                        .joinToString(" "),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    text = "این کد را در ربات تلگرام سامانه ارسال کنید تا حساب متصل شود.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    textAlign = TextAlign.Center,
                                )
                                if (state.otpRemainingSeconds > 0) {
                                    val minutes = state.otpRemainingSeconds / 60
                                    val seconds = state.otpRemainingSeconds % 60
                                    Text(
                                        text = "اعتبار کد: ${Formatters.toPersianDigits(minutes)}:${Formatters.toPersianDigits("%02d".format(seconds))}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                                TextButton(
                                    onClick = { viewModel.requestTelegramOtp() },
                                    enabled = !state.requestingOtp,
                                ) {
                                    Text(text = "دریافت کد جدید")
                                }
                            }
                        }
                    }
                }

                // ---------------- همگام‌سازی ----------------
                SettingsCard(title = "همگام‌سازی داده‌ها") {
                    InfoRow(
                        label = "آخرین همگام‌سازی",
                        value = if (state.syncState.hasNeverSynced) {
                            "هنوز همگام‌سازی نشده است"
                        } else {
                            Formatters.formatJalaliDateTime(state.syncState.lastSyncAt)
                        },
                    )
                    InfoRow(
                        label = "در صف ارسال",
                        value = "${Formatters.toPersianDigits(state.syncState.pendingCount)} مورد",
                    )
                    if (state.syncState.blockedCount > 0) {
                        InfoRow(
                            label = "موارد ناموفق (نیاز به تلاش مجدد)",
                            value = "${Formatters.toPersianDigits(state.syncState.blockedCount)} مورد",
                        )
                    }
                    InfoRow(
                        label = "نتیجه آخرین اجرا",
                        value = when (state.syncState.lastResult) {
                            "success" -> "موفق"
                            "error" -> "ناموفق"
                            else -> "—"
                        },
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "همگام‌سازی خودکار پس از اتصال اینترنت",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = state.autoSyncEnabled,
                            onCheckedChange = { viewModel.setAutoSync(it) },
                        )
                    }

                    if (!state.syncMessage.isNullOrBlank()) {
                        Text(
                            text = state.syncMessage.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    Button(
                        onClick = { viewModel.syncNow() },
                        enabled = !state.syncing,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (state.syncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(text = "همگام‌سازی اکنون")
                    }

                    if (state.syncState.blockedCount > 0) {
                        OutlinedButton(
                            onClick = { viewModel.retryBlocked() },
                            enabled = !state.syncing,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(text = "تلاش مجدد برای موارد ناموفق")
                        }
                    }
                }

                // ---------------- درباره اپلیکیشن ----------------
                SettingsCard(title = "درباره اپلیکیشن") {
                    InfoRow(label = "نام اپلیکیشن", value = "کارآموزیار")
                    InfoRow(label = "توضیح", value = "سامانه مدیریت کارآموزی پرستاری")
                    InfoRow(label = "نسخه", value = Formatters.toPersianDigits(BuildConfig.VERSION_NAME))
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }

        // ---------------- دیالوگ‌ها ----------------

        if (showLogoutConfirm) {
            AlertDialog(
                onDismissRequest = { showLogoutConfirm = false },
                title = { Text(text = "خروج از حساب کاربری") },
                text = {
                    Text(
                        text = "با خروج، نشست شما در سرور باطل و تمام داده‌های ذخیره‌شده روی دستگاه پاک می‌شود. تغییرات همگام‌نشده از دست خواهند رفت. ادامه می‌دهید؟",
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showLogoutConfirm = false
                            viewModel.logout()
                        },
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                        ),
                    ) {
                        Text(text = "خروج")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showLogoutConfirm = false }) {
                        Text(text = "انصراف")
                    }
                },
            )
        }

        if (showUnlinkConfirm) {
            AlertDialog(
                onDismissRequest = { showUnlinkConfirm = false },
                title = { Text(text = "قطع اتصال تلگرام") },
                text = {
                    Text(
                        text = "با قطع اتصال، دیگر یادآوری جلسات و اطلاعیه‌ها را در تلگرام دریافت نمی‌کنید. ادامه می‌دهید؟",
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showUnlinkConfirm = false
                            viewModel.unlinkTelegram()
                        },
                    ) {
                        Text(text = "قطع اتصال")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showUnlinkConfirm = false }) {
                        Text(text = "انصراف")
                    }
                },
            )
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            content()
        }
    }
}
