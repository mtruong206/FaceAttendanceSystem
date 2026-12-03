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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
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
import com.example.campusfaceattendance.network.ApiClient
import com.example.campusfaceattendance.network.IncidentReportItem
import com.example.campusfaceattendance.ui.theme.AppCard
import com.example.campusfaceattendance.ui.theme.AppColors
import com.example.campusfaceattendance.ui.theme.PrimaryButton
import com.example.campusfaceattendance.ui.theme.ScreenHeader
import com.example.campusfaceattendance.ui.theme.StatusBadge
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

private val listZone: TimeZone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")

private fun formatIsoTime(iso: String?): String? {
    if (iso.isNullOrBlank() || iso.length < 19) {
        return null
    }

    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
        parser.timeZone = TimeZone.getTimeZone("UTC")

        val parsed = parser.parse(iso.substring(0, 19)) ?: return null

        val formatter = SimpleDateFormat("dd/MM/yyyy · HH:mm", Locale.US)
        formatter.timeZone = listZone
        formatter.format(parsed)
    } catch (e: Exception) {
        null
    }
}

@Composable
private fun IncidentStatusBadge(status: String, label: String) {
    when (status) {
        "resolved" -> StatusBadge(label, AppColors.Success, AppColors.SuccessContainer)
        "processing" -> StatusBadge(label, AppColors.Warning, AppColors.WarningContainer)
        else -> StatusBadge(label, AppColors.Primary, AppColors.PrimaryContainer)
    }
}

@Composable
private fun ListSeverityBadge(severity: String, label: String) {
    when (severity) {
        "high" -> StatusBadge(label, AppColors.Danger, AppColors.DangerContainer)
        "low" -> StatusBadge(label, AppColors.TextSecondary, AppColors.Muted)
        else -> StatusBadge(label, AppColors.Primary, AppColors.PrimaryContainer)
    }
}

@Composable
fun IncidentListScreen(
    token: String,
    onBack: () -> Unit
) {
    var loading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var reports by remember { mutableStateOf<List<IncidentReportItem>>(emptyList()) }
    var selected by remember { mutableStateOf<IncidentReportItem?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(reloadKey) {
        loading = true
        errorMessage = null

        ApiClient.getMyIncidents(token) { success, message, items ->
            loading = false

            if (success) {
                reports = items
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
        IncidentDetail(
            report = current,
            onBack = { selected = null }
        )
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AppColors.Background)
        ) {
            ScreenHeader(
                title = "Báo cáo đã gửi",
                subtitle = if (loading) "Đang tải..." else "${reports.size} báo cáo",
                onBack = onBack
            )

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
                            text = "Bạn chưa gửi báo cáo sự cố nào.",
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
                        contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp),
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

                                    IncidentStatusBadge(report.status, report.statusLabel)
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

                                val createdText = formatIsoTime(report.createdAt)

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
private fun InfoRow(label: String, value: String) {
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
private fun IncidentDetail(
    report: IncidentReportItem,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
    ) {
        ScreenHeader(
            title = report.reportId,
            subtitle = "Chi tiết báo cáo",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IncidentStatusBadge(report.status, report.statusLabel)
                ListSeverityBadge(report.severity, report.severityLabel)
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
                val occurredText = formatIsoTime(report.occurredAt)
                val createdText = formatIsoTime(report.createdAt)

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (occurredText != null) {
                        InfoRow("Xảy ra lúc", occurredText)
                    }

                    if (createdText != null) {
                        InfoRow("Gửi lúc", createdText)
                    }

                    if (report.classId != null) {
                        InfoRow("Lớp", report.classId)
                    }

                    if (report.sessionId != null) {
                        InfoRow("Buổi học", report.sessionId)
                    }
                }
            }

            if (report.adminNote != null) {
                AppCard {
                    Text(
                        text = "Phản hồi từ bộ phận hỗ trợ",
                        color = AppColors.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = report.adminNote,
                        color = AppColors.TextPrimary,
                        fontSize = 14.sp
                    )

                    if (report.handledByName != null) {
                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Xử lý bởi ${report.handledByName}",
                            color = AppColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}
