package com.example.campusfaceattendance.ui.incident

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campusfaceattendance.network.AdminIncidentList
import com.example.campusfaceattendance.network.ApiClient
import com.example.campusfaceattendance.network.IncidentReportItem
import com.example.campusfaceattendance.ui.theme.AppCard
import com.example.campusfaceattendance.ui.theme.AppColors
import com.example.campusfaceattendance.ui.theme.FilterChipsRow
import com.example.campusfaceattendance.ui.theme.PrimaryButton
import com.example.campusfaceattendance.ui.theme.ScreenHeader
import com.example.campusfaceattendance.ui.theme.StatusBadge
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

private val adminZone: TimeZone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")

private fun formatAdminTime(iso: String?): String? {
    if (iso.isNullOrBlank() || iso.length < 19) {
        return null
    }

    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
        parser.timeZone = TimeZone.getTimeZone("UTC")

        val parsed = parser.parse(iso.substring(0, 19)) ?: return null

        val formatter = SimpleDateFormat("dd/MM/yyyy · HH:mm", Locale.US)
        formatter.timeZone = adminZone
        formatter.format(parsed)
    } catch (e: Exception) {
        null
    }
}

private fun adminStatusName(status: String): String = when (status) {
    "resolved" -> "Đã giải quyết"
    "processing" -> "Đang xử lý"
    else -> "Đã tiếp nhận"
}

private fun adminRoleName(role: String?): String? = when (role) {
    "student" -> "Sinh viên"
    "lecturer" -> "Giảng viên"
    "admin" -> "Quản trị viên"
    else -> null
}

@Composable
private fun AdminStatusBadge(status: String) {
    val label = adminStatusName(status)

    when (status) {
        "resolved" -> StatusBadge(label, AppColors.Success, AppColors.SuccessContainer)
        "processing" -> StatusBadge(label, AppColors.Warning, AppColors.WarningContainer)
        else -> StatusBadge(label, AppColors.Primary, AppColors.PrimaryContainer)
    }
}

@Composable
private fun AdminSeverityBadge(severity: String, label: String) {
    when (severity) {
        "high" -> StatusBadge(label, AppColors.Danger, AppColors.DangerContainer)
        "low" -> StatusBadge(label, AppColors.TextSecondary, AppColors.Muted)
        else -> StatusBadge(label, AppColors.Primary, AppColors.PrimaryContainer)
    }
}

@Composable
private fun AdminInfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            color = AppColors.TextSecondary,
            fontSize = 13.sp,
            modifier = Modifier.width(120.dp)
        )

        Text(
            text = value,
            color = AppColors.TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun AdminIncidentsScreen(
    token: String,
    onBack: () -> Unit
) {
    var loading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var data by remember { mutableStateOf<AdminIncidentList?>(null) }
    var filter by remember { mutableStateOf("all") }
    var selected by remember { mutableStateOf<IncidentReportItem?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(reloadKey, filter) {
        loading = true
        errorMessage = null

        ApiClient.getAdminIncidents(
            token,
            if (filter == "all") null else filter
        ) { success, message, result ->
            loading = false

            if (success && result != null) {
                data = result
            } else {
                errorMessage = message
            }
        }
    }

    val current = selected

    BackHandler(enabled = current != null) {
        selected = null
    }

    if (current != null) {
        AdminIncidentDetail(
            token = token,
            report = current,
            onBack = { selected = null },
            onSaved = { saved ->
                selected = saved
                reloadKey += 1
            }
        )
    } else {
        val summary = data
        val reports = summary?.reports.orEmpty()

        val options = listOf(
            "all" to "Tất cả (${summary?.let { it.receivedCount + it.processingCount + it.resolvedCount } ?: 0})",
            "received" to "Đã tiếp nhận (${summary?.receivedCount ?: 0})",
            "processing" to "Đang xử lý (${summary?.processingCount ?: 0})",
            "resolved" to "Đã giải quyết (${summary?.resolvedCount ?: 0})"
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AppColors.Background)
        ) {
            ScreenHeader(
                title = "Quản lý báo cáo sự cố",
                subtitle = if (loading) "Đang tải..." else "${reports.size} báo cáo",
                onBack = onBack
            )

            Spacer(modifier = Modifier.height(12.dp))

            FilterChipsRow(
                options = options,
                selected = filter,
                onSelect = { filter = it }
            )

            Spacer(modifier = Modifier.height(12.dp))

            when {
                loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = AppColors.Primary)
                    }
                }

                errorMessage != null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = errorMessage ?: "",
                            color = AppColors.Danger,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        PrimaryButton(
                            text = "Thử lại",
                            onClick = { reloadKey += 1 }
                        )
                    }
                }

                reports.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Không có báo cáo nào.",
                            color = AppColors.TextSecondary,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(reports) { report ->
                            AppCard(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { selected = report }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = report.reportId,
                                        color = AppColors.Primary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )

                                    AdminStatusBadge(report.status)
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = report.title,
                                    color = AppColors.TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = report.incidentTypeLabel,
                                    color = AppColors.TextSecondary,
                                    fontSize = 13.sp
                                )

                                val reporter = listOfNotNull(
                                    report.reporterName,
                                    report.reporterCode?.let { "($it)" }
                                ).joinToString(" ")

                                if (reporter.isNotBlank()) {
                                    Text(
                                        text = "Người gửi: $reporter",
                                        color = AppColors.TextSecondary,
                                        fontSize = 12.sp
                                    )
                                }

                                val createdText = formatAdminTime(report.createdAt)

                                if (createdText != null) {
                                    Text(
                                        text = "Gửi lúc $createdText",
                                        color = AppColors.TextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminIncidentDetail(
    token: String,
    report: IncidentReportItem,
    onBack: () -> Unit,
    onSaved: (IncidentReportItem) -> Unit
) {
    var status by remember(report.reportId) { mutableStateOf(report.status) }
    var note by remember(report.reportId) { mutableStateOf(report.adminNote ?: "") }
    var saving by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var feedbackIsError by remember { mutableStateOf(false) }

    val statusChoices = listOf("received", "processing", "resolved")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
    ) {
        ScreenHeader(
            title = report.reportId,
            subtitle = "Xử lý báo cáo",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AdminStatusBadge(report.status)
                AdminSeverityBadge(report.severity, report.severityLabel)
            }

            AppCard {
                Text(
                    text = report.title,
                    color = AppColors.TextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = report.incidentTypeLabel,
                    color = AppColors.TextSecondary,
                    fontSize = 13.sp
                )
            }

            AppCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (report.reporterName != null) {
                        AdminInfoRow("Người gửi", report.reporterName)
                    }

                    if (report.reporterCode != null) {
                        AdminInfoRow("Mã", report.reporterCode)
                    }

                    val roleText = adminRoleName(report.reporterRole)

                    if (roleText != null) {
                        AdminInfoRow("Vai trò", roleText)
                    }
                }
            }

            AppCard {
                Text(
                    text = "Mô tả chi tiết",
                    color = AppColors.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = report.description,
                    color = AppColors.TextPrimary,
                    fontSize = 14.sp
                )
            }

            AppCard {
                val occurredText = formatAdminTime(report.occurredAt)
                val createdText = formatAdminTime(report.createdAt)

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (occurredText != null) {
                        AdminInfoRow("Xảy ra lúc", occurredText)
                    }

                    if (createdText != null) {
                        AdminInfoRow("Gửi lúc", createdText)
                    }

                    if (report.classId != null) {
                        AdminInfoRow("Lớp", report.classId)
                    }

                    if (report.sessionId != null) {
                        AdminInfoRow("Buổi học", report.sessionId)
                    }

                    if (report.handledByName != null) {
                        AdminInfoRow("Xử lý bởi", report.handledByName)
                    }
                }
            }

            AppCard {
                Text(
                    text = "Xử lý báo cáo",
                    color = AppColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(8.dp))

                statusChoices.forEach { choice ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { status = choice }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = status == choice,
                            onClick = { status = choice },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = AppColors.Primary
                            )
                        )

                        Text(
                            text = adminStatusName(choice),
                            color = AppColors.TextPrimary,
                            fontSize = 14.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = note,
                    onValueChange = {
                        if (it.length <= 500) {
                            note = it
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Phản hồi cho người gửi", fontSize = 13.sp) },
                    supportingText = {
                        Text("${note.length}/500", fontSize = 12.sp)
                    },
                    minLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AppColors.Primary,
                        unfocusedBorderColor = AppColors.Border,
                        focusedContainerColor = AppColors.Surface,
                        unfocusedContainerColor = AppColors.Surface
                    )
                )

                if (feedback != null) {
                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = feedback ?: "",
                        color = if (feedbackIsError) AppColors.Danger else AppColors.Success,
                        fontSize = 13.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                PrimaryButton(
                    text = if (saving) "Đang lưu..." else "Lưu xử lý",
                    onClick = {
                        if (!saving) {
                            saving = true
                            feedback = null

                            ApiClient.updateAdminIncident(
                                token,
                                report.reportId,
                                status,
                                note.trim()
                            ) { success, message, item ->
                                saving = false

                                if (success && item != null) {
                                    feedbackIsError = false
                                    feedback = "Đã lưu xử lý báo cáo."
                                    onSaved(item)
                                } else {
                                    feedbackIsError = true
                                    feedback = message
                                }
                            }
                        }
                    }
                )
            }
        }
    }
}