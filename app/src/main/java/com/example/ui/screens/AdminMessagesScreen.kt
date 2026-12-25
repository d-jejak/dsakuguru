package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AnnouncementCategory
import com.example.model.SchoolAnnouncement
import com.example.model.UserAccount
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftGlowingPillButton
import com.example.ui.components.SoftIconCircleButton
import com.example.ui.components.SoftSegmentedControl
import com.example.ui.components.clayInnerBevel
import com.example.ui.components.claymorphicGlow
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.MenuKelasStart
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletDeep
import com.example.ui.theme.VioletPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class CenterMessageScope(val label: String) {
    ALL_TEACHERS("Semua Guru"),
    SAME_SCHOOL("Sekolah Ini"),
    SPECIFIC_TEACHER("Guru Tertentu")
}

/**
 * Dedicated full-screen Admin Messaging Center accessed from the center
 * Claymorphic "Kirim Pesan" navigation tab (visible strictly to Admin accounts).
 */
@Composable
fun AdminMessagesScreen(
    currentUser: UserAccount,
    teachers: List<UserAccount>,
    announcements: List<SchoolAnnouncement>,
    isDarkTheme: Boolean,
    onPublishMessage: (
        title: String,
        message: String,
        category: AnnouncementCategory,
        pinned: Boolean,
        forAllSchools: Boolean,
        targetUserId: String?,
        targetUserName: String?
    ) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onRefresh: () -> Unit,
    quickActionsMenu: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var scope by remember { mutableStateOf(CenterMessageScope.ALL_TEACHERS) }
    var selectedTeacherId by remember(teachers) { mutableStateOf(teachers.firstOrNull()?.id) }
    var category by remember { mutableStateOf(AnnouncementCategory.PESAN_ADMIN) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var pinned by remember { mutableStateOf(true) }

    val selectedTeacher = teachers.firstOrNull { it.id == selectedTeacherId }
    val incomingFeedback = remember(announcements) {
        announcements.filter { it.isFeedbackToAdmin }.sortedByDescending { it.createdAt }
    }
    val sentAnnouncements = remember(announcements) {
        announcements.filterNot { it.isFeedbackToAdmin }
    }
    val canSend = title.trim().length >= 3 &&
        body.trim().length >= 5 &&
        (scope != CenterMessageScope.SPECIFIC_TEACHER || selectedTeacher != null)

    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID")) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            // Tactile Claymorphic Header Banner
            item {
                val heroShape = RoundedCornerShape(28.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .claymorphicGlow(
                            cornerRadius = 28.dp,
                            glowColor = GoldAccent,
                            darkTheme = isDarkTheme,
                            blurRadius = 16.dp,
                            offsetY = 6.dp
                        )
                        .clip(heroShape)
                        .background(Brush.linearGradient(listOf(VioletBright, VioletPrimary, VioletDeep)))
                        .clayInnerBevel(
                            cornerRadius = 28.dp,
                            darkTheme = false,
                            strokeWidth = 2.dp,
                            brightAlpha = 0.5f,
                            shadeAlpha = 0.28f
                        )
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .claymorphicGlow(
                                    cornerRadius = 16.dp,
                                    glowColor = GoldDeep,
                                    darkTheme = isDarkTheme,
                                    blurRadius = 8.dp,
                                    offsetY = 3.dp
                                )
                                .clip(RoundedCornerShape(16.dp))
                                .background(Brush.linearGradient(listOf(GoldAccent, GoldDeep)))
                                .clayInnerBevel(
                                    cornerRadius = 16.dp,
                                    darkTheme = false,
                                    strokeWidth = 1.6.dp,
                                    brightAlpha = 0.55f,
                                    shadeAlpha = 0.25f
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Pusat Pesan Admin",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Kirim Pesan Admin",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White
                            )
                            Text(
                                text = "${incomingFeedback.size} masukan masuk • ${sentAnnouncements.size} pesan terkirim",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                        SoftIconCircleButton(
                            icon = Icons.Rounded.Refresh,
                            contentDescription = "Muat Ulang Pesan",
                            onClick = onRefresh,
                            modifier = Modifier.testTag("admin_messages_refresh_button")
                        )
                        if (quickActionsMenu != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            quickActionsMenu()
                        }
                    }
                }
            }

            // Inline Neumorphic-Claymorphic Composer Card
            item {
                SoftCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 26.dp, contentPadding = 18.dp) {
                    Text(
                        text = "Tulis Pesan Baru ke Guru",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Pesan otomatis muncul di ikon notifikasi Beranda guru tujuan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Tujuan Penerima",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    SoftSegmentedControl(
                        items = CenterMessageScope.entries,
                        selectedItem = scope,
                        labelProvider = { it.label },
                        onSelect = { scope = it }
                    )

                    if (scope == CenterMessageScope.SPECIFIC_TEACHER) {
                        Spacer(modifier = Modifier.height(10.dp))
                        if (teachers.isEmpty()) {
                            Text(
                                text = "Belum ada akun guru terdaftar untuk pesan pribadi.",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusErrorFg
                            )
                        } else {
                            Text(
                                text = "Pilih Guru Tujuan",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(teachers, key = { it.id }) { guru ->
                                    FilterChip(
                                        selected = selectedTeacher?.id == guru.id,
                                        onClick = { selectedTeacherId = guru.id },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                                        },
                                        label = { Text(guru.fullName) }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Kategori",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AnnouncementCategory.adminCategories, key = { it.code }) { item ->
                            FilterChip(
                                selected = category == item,
                                onClick = { category = item },
                                label = { Text(item.label) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Judul Pesan / Subjek *") },
                        placeholder = { Text("Mis. Info Sinkronisasi / Jadwal Supervisi") },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_center_msg_title_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Isi Pesan untuk Guru *") },
                        placeholder = { Text("Tuliskan arahan, pengingat, atau pesan khusus di sini...") },
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_center_msg_body_input")
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(checked = pinned, onCheckedChange = { pinned = it })
                        Text(
                            text = "Sematkan juga di banner atas Beranda Guru",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    SoftGlowingPillButton(
                        text = when (scope) {
                            CenterMessageScope.ALL_TEACHERS -> "Kirim ke Semua Guru"
                            CenterMessageScope.SAME_SCHOOL -> "Kirim ke Guru ${currentUser.schoolName.ifBlank { "Sekolah Ini" }}"
                            CenterMessageScope.SPECIFIC_TEACHER ->
                                "Kirim ke ${selectedTeacher?.fullName ?: "Guru"}"
                        },
                        icon = Icons.AutoMirrored.Rounded.Send,
                        enabled = canSend,
                        onClick = {
                            if (canSend) {
                                val isDirect = scope == CenterMessageScope.SPECIFIC_TEACHER
                                onPublishMessage(
                                    title.trim(),
                                    body.trim(),
                                    category,
                                    pinned,
                                    scope == CenterMessageScope.ALL_TEACHERS,
                                    if (isDirect) selectedTeacher?.id else null,
                                    if (isDirect) selectedTeacher?.fullName else null
                                )
                                title = ""
                                body = ""
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_center_msg_send_button")
                    )
                }
            }

            // Incoming User Feedback & Suggestions Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Inbox,
                            contentDescription = null,
                            tint = GoldDeep,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Saran & Masukan Masuk",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Surface(
                        color = GoldAccent.copy(alpha = 0.24f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "${incomingFeedback.size} Masuk",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MenuKelasStart,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (incomingFeedback.isEmpty()) {
                item {
                    SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 20.dp) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Feedback,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = "Belum ada saran atau masukan masuk dari pengguna.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(incomingFeedback, key = { "fb_${it.id}" }) { fb ->
                    SoftCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, contentPadding = 16.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Feedback,
                                    contentDescription = null,
                                    tint = GoldDeep,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = fb.category.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MenuKelasStart,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    onClick = {
                                        scope = CenterMessageScope.SPECIFIC_TEACHER
                                        selectedTeacherId = fb.authorUserId
                                        category = AnnouncementCategory.PESAN_ADMIN
                                        title = if (fb.title.startsWith("Re:", ignoreCase = true)) fb.title else "Re: ${fb.title}"
                                        pinned = false
                                    },
                                    modifier = Modifier.testTag("admin_feedback_reply_${fb.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Reply,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Balas", fontWeight = FontWeight.Bold)
                                }
                                IconButton(
                                    onClick = { onDeleteMessage(fb.id) },
                                    modifier = Modifier.testTag("admin_feedback_delete_${fb.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Hapus Masukan",
                                        tint = StatusErrorFg
                                    )
                                }
                            }
                        }

                        Surface(
                            color = GoldAccent.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "${fb.authorName} • ${fb.feedbackSenderMeta}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MenuKelasStart,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = fb.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = fb.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Dikirim pada ${dateFmt.format(Date(fb.createdAt))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Sent History Section Title
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Riwayat Pesan Terkirim",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "${sentAnnouncements.size} Pesan",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (sentAnnouncements.isEmpty()) {
                item {
                    SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = 24.dp) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MarkEmailRead,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Belum ada pesan terkirim. Tulis pesan di atas untuk memberi notifikasi ke guru.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(sentAnnouncements, key = { it.id }) { item ->
                    SoftCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, contentPadding = 16.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (item.pinned) {
                                    Icon(
                                        imageVector = Icons.Rounded.PushPin,
                                        contentDescription = "Disematkan",
                                        tint = GoldAccent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Campaign,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = item.category.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onDeleteMessage(item.id) },
                                modifier = Modifier.testTag("admin_center_delete_msg_${item.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Hapus Pesan",
                                    tint = StatusErrorFg
                                )
                            }
                        }

                        Surface(
                            color = if (item.isDirectMessage) {
                                GoldAccent.copy(alpha = 0.22f)
                            } else {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                            },
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = item.audienceLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (item.isDirectMessage) MenuKelasStart else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Dikirim oleh ${item.authorName} • ${dateFmt.format(Date(item.createdAt))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
