package com.xtt.toolbox.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.xtt.toolbox.data.profile.AvatarImageState
import com.xtt.toolbox.data.profile.ProfileRules
import com.xtt.toolbox.domain.writing.WritingDailyStat
import com.xtt.toolbox.ui.components.AppSectionCard
import com.xtt.toolbox.ui.components.AppVersionInfo
import com.xtt.toolbox.ui.components.BackupIcon
import com.xtt.toolbox.ui.components.ChevronRightIcon
import com.xtt.toolbox.ui.components.InfoIcon
import com.xtt.toolbox.ui.components.InsetDivider
import com.xtt.toolbox.ui.components.PenIcon
import com.xtt.toolbox.ui.components.SectionHeader
import com.xtt.toolbox.ui.components.StatusPill
import com.xtt.toolbox.ui.components.TextLinesIcon
import com.xtt.toolbox.ui.editorial.EditorialProfileContent
import com.xtt.toolbox.ui.theme.isModern
import com.xtt.toolbox.ui.theme.xttDesign
import com.xtt.toolbox.ui.update.UpdateCheckDialog

@Composable
fun ProfileScreen(
    onShowMessage: (String) -> Unit,
    writingHistory: List<WritingDailyStat>,
    profileState: ProfileUiState,
    avatarState: AvatarImageState,
    onPickAvatar: () -> Unit,
    onClearAvatar: () -> Unit,
    onSaveNickname: (String) -> Boolean,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val design = MaterialTheme.xttDesign
    val versionInfo = remember(context) { AppVersionInfo.read(context) }
    val versionName = versionInfo.versionName
    val versionCode = versionInfo.versionCode
    var selectedHeatmapDate by remember { mutableStateOf<String?>(null) }
    var editingNickname by remember { mutableStateOf(false) }
    var nicknameDraft by remember { mutableStateOf(profileState.nickname) }
    var nicknameError by remember { mutableStateOf<String?>(null) }
    var showAbout by remember { mutableStateOf(false) }
    var showUpdateCheck by remember { mutableStateOf(false) }
    val blankInteraction = remember { MutableInteractionSource() }
    if (design.isModern) {
        EditorialProfileContent(
            versionName = versionName,
            writingHistory = writingHistory,
            profileState = profileState,
            avatarState = avatarState,
            selectedHeatmapDate = selectedHeatmapDate,
            onSelectedHeatmapDateChange = { selectedHeatmapDate = it },
            onPickAvatar = onPickAvatar,
            onClearAvatar = onClearAvatar,
            onEditNickname = {
                nicknameDraft = profileState.nickname
                nicknameError = null
                editingNickname = true
            },
            onOpenSettings = onOpenSettings,
            onBackup = onBackup,
            onRestore = onRestore,
            onOpenAbout = { showAbout = true },
            onOpenUpdateCheck = { showUpdateCheck = true },
            modifier = modifier,
        )
    } else {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = blankInteraction,
                indication = null,
            ) {
                selectedHeatmapDate = null
            },
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        item(key = "profile_header") {
            val onEditNickname: () -> Unit = {
                nicknameDraft = profileState.nickname
                nicknameError = null
                editingNickname = true
            }
            if (design.isModern) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    AppSectionCard {
                        ProfileHeader(
                            nickname = profileState.nickname,
                            avatarState = avatarState,
                            showClearAvatar = profileState.avatarPath != null,
                            onPickAvatar = onPickAvatar,
                            onEditNickname = onEditNickname,
                            onClearAvatar = onClearAvatar,
                            modifier = Modifier.padding(18.dp),
                        )
                    }
                    AppSectionCard {
                        WritingHeatmap(
                            stats = writingHistory,
                            selectedDate = selectedHeatmapDate,
                            onSelectedDateChange = { selectedHeatmapDate = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ProfileHeader(
                        nickname = profileState.nickname,
                        avatarState = avatarState,
                        showClearAvatar = profileState.avatarPath != null,
                        onPickAvatar = onPickAvatar,
                        onEditNickname = onEditNickname,
                        onClearAvatar = onClearAvatar,
                    )
                    Spacer(Modifier.height(18.dp))
                    WritingHeatmap(
                        stats = writingHistory,
                        selectedDate = selectedHeatmapDate,
                        onSelectedDateChange = { selectedHeatmapDate = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        item(key = "settings") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = "设置")
                AppSectionCard {
                    ProfileActionRow(
                        icon = { TextLinesIcon(Modifier.size(20.dp)) },
                        title = "外观与阅读设置",
                        description = "",
                        onClick = onOpenSettings,
                    )
                }
            }
        }
        item(key = "data_backup") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = "数据管理")
                AppSectionCard {
                    ProfileActionRow(
                        icon = { BackupIcon(Modifier.size(20.dp)) },
                        title = "创建本地备份",
                        description = "导出作品、正文、图片、统计和个人资料",
                        onClick = onBackup,
                    )
                    if (design.isModern) {
                        InsetDivider()
                    }
                    ProfileActionRow(
                        icon = { BackupIcon(Modifier.size(20.dp)) },
                        title = "恢复本地备份",
                        description = "校验后恢复，恢复前会保护现有数据",
                        onClick = onRestore,
                    )
                }
            }
        }
        item(key = "about") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = "关于")
                AppSectionCard {
                    ProfileActionRow(
                        icon = { InfoIcon(Modifier.size(20.dp)) },
                        title = "关于应用",
                        description = "版本、本地存储与隐私说明",
                        onClick = { showAbout = true },
                    )
                    if (design.isModern) {
                        InsetDivider()
                    }
                    ProfileActionRow(
                        icon = { InfoIcon(Modifier.size(20.dp)) },
                        title = "应用版本",
                        description = versionName,
                        onClick = {},
                        showChevron = false,
                    )
                    if (design.isModern) {
                        InsetDivider()
                    }
                    ProfileActionRow(
                        icon = { InfoIcon(Modifier.size(20.dp)) },
                        title = "检查更新",
                        description = "查询最新稳定版本（支持国内加速）",
                        onClick = { showUpdateCheck = true },
                    )
                    if (design.isModern) {
                        InsetDivider()
                    }
                    ProfileActionRow(
                        icon = { TextLinesIcon(Modifier.size(20.dp)) },
                        title = "应用内显示名称",
                        description = profileState.nickname,
                        onClick = {
                            nicknameDraft = profileState.nickname
                            nicknameError = null
                            editingNickname = true
                        },
                    )
                }
            }
        }
    }
    }

    if (editingNickname) {
        AlertDialog(
            onDismissRequest = { editingNickname = false },
            title = { Text("编辑昵称") },
            text = {
                Column {
                    OutlinedTextField(
                        value = nicknameDraft,
                        onValueChange = {
                            nicknameDraft = it
                            nicknameError = null
                        },
                        singleLine = true,
                        label = { Text("昵称") },
                        supportingText = {
                            Text(
                                nicknameError
                                    ?: "1–${ProfileRules.MAX_NICKNAME_LENGTH} 个字符，会自动去掉首尾空格",
                            )
                        },
                        isError = nicknameError != null,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val normalized = ProfileRules.normalizeNickname(nicknameDraft)
                        if (normalized == null) {
                            nicknameError =
                                "昵称不能为空，且不能超过 ${ProfileRules.MAX_NICKNAME_LENGTH} 个字符"
                        } else if (onSaveNickname(normalized)) {
                            editingNickname = false
                        } else {
                            nicknameError = "昵称保存失败"
                        }
                    },
                ) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { editingNickname = false }) { Text("取消") }
            },
        )
    }

    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            title = { Text("关于 ${profileState.nickname}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("应用：${profileState.nickname}")
                    Text("版本：$versionName")
                    Text("用途：本地阅读、写作、统计与本地文件管理。")
                    Text("数据仅保存在本机应用私有目录；不提供账号登录或云端同步。")
                    Text("系统启动器名称仍为“xtt的工具箱”，桌面图标也不会随头像自动变更。")
                }
            },
            confirmButton = {
                TextButton(onClick = { showAbout = false }) { Text("关闭") }
            },
        )
    }

    if (showUpdateCheck) {
        UpdateCheckDialog(
            currentVersion = versionName,
            currentVersionCode = versionCode,
            onDismiss = { showUpdateCheck = false },
            onMessage = onShowMessage,
        )
    }
}

@Composable
private fun ProfileHeader(
    nickname: String,
    avatarState: AvatarImageState,
    showClearAvatar: Boolean,
    onPickAvatar: () -> Unit,
    onEditNickname: () -> Unit,
    onClearAvatar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val design = MaterialTheme.xttDesign
    if (design.isModern) {
        Row(
            modifier = modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProfileAvatar(
                avatarState = avatarState,
                onClick = onPickAvatar,
                size = 64.dp,
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = nickname,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .clickable(onClick = onEditNickname),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(8.dp))
                    PenIcon(
                        modifier = Modifier
                            .size(16.dp)
                            .clickable(onClick = onEditNickname),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusPill("本地离线")
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "点击头像更换",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (showClearAvatar) {
                    TextButton(
                        onClick = onClearAvatar,
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        Text("恢复默认头像")
                    }
                }
            }
        }
        return
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ProfileAvatar(
            avatarState = avatarState,
            onClick = onPickAvatar,
        )
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = nickname,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clickable(onClick = onEditNickname),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.width(6.dp))
            PenIcon(
                modifier = Modifier
                    .size(18.dp)
                    .clickable(onClick = onEditNickname),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "本地个人资料 · 不登录、不联网",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "点击头像更换 · 昵称用于应用内显示",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (showClearAvatar) {
            TextButton(onClick = onClearAvatar) {
                Text("恢复默认头像")
            }
        }
    }
}

@Composable
private fun ProfileActionRow(
    icon: @Composable () -> Unit,
    title: String,
    description: String,
    onClick: () -> Unit,
    showChevron: Boolean = true,
) {
    val design = MaterialTheme.xttDesign
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(
                horizontal = 16.dp,
                vertical = if (design.isModern) 16.dp else 14.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (design.isModern) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                icon()
            }
        } else {
            icon()
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (description.isNotBlank()) {
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (design.isModern && showChevron) {
            Spacer(Modifier.width(8.dp))
            ChevronRightIcon(
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.outline,
            )
        }
    }
}
