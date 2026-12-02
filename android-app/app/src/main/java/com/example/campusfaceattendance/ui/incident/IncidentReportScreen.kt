package com.example.campusfaceattendance.ui.incident

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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

private data class IncidentTypeOption(
    val key: String,
    val label: String,
    val severityLabel: String
)

private data class ReportSummary(
    val title: String,
    val typeLabel: String,
    val severityLabel: String,
    val occurredText: String?,
    val description: String
)

private val incidentTypes = listOf(
    IncidentTypeOption("face_not_recognized", "Không nhận diện được khuôn mặt", "Trung bình"),
    IncidentTypeOption("wrong_student", "Điểm danh sai học sinh", "Cao"),
    IncidentTypeOption("result_not_saved", "Không lưu được kết quả điểm danh", "Cao"),
    IncidentTypeOption("camera_unavailable", "Không mở được camera", "Trung bình"),
    IncidentTypeOption("account_error", "Lỗi đăng nhập hoặc tài khoản", "Trung bình"),
    IncidentTypeOption("other", "Lỗi khác", "Thấp")
)

private val vietnamZone: TimeZone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")

private fun parseOccurredAt(date: String, time: String): String? {
    return try {
        val parser = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US)
        parser.timeZone = vietnamZone
        parser.isLenient = false

        val parsed = parser.parse("${date.trim()} ${time.trim()}") ?: return null

        val formatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US)
        formatter.timeZone = vietnamZone
        formatter.format(parsed)
    } catch (e: Exception) {
        null
    }
}

@Composable
fun IncidentReportScreen(
    token: String,
    onBack: () -> Unit,
    onViewReports: () -> Unit
) {
    var typeIndex by rememberSaveable { mutableIntStateOf(-1) }
    var reportTitle by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var dateText by rememberSaveable { mutableStateOf("") }
    var timeText by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf(false) }

    var stage by remember { mutableStateOf("form") }
    var createdReport by remember { mutableStateOf<IncidentReportItem?>(null) }
    var errorMessage by remember { mutableStateOf("") }

    val selectedType = incidentTypes.getOrNull(typeIndex)
    val typeMissing = selectedType == null
    val titleMissing = reportTitle.isBlank()
    val descriptionMissing = description.isBlank()
    val timeFilled = dateText.isNotBlank() || timeText.isNotBlank()
    val occurredAtIso = if (timeFilled) parseOccurredAt(dateText, timeText) else null
    val timeInvalid = timeFilled && occurredAtIso == null
    val missingCount = listOf(typeMissing, titleMissing, descriptionMissing).count { it }

    val occurredText = if (occurredAtIso != null) {
        "${dateText.trim()} · ${timeText.trim()}"
    } else {
        null
    }

    val sendReport: () -> Unit = {
        val type = incidentTypes.getOrNull(typeIndex)

        if (type != null) {
            stage = "sending"

            ApiClient.createIncident(
                token = token,
                incidentType = type.key,
                title = reportTitle.trim(),
                description = description.trim(),
                occurredAt = occurredAtIso,
                sessionId = null
            ) { success, message, item ->
                if (success && item != null) {
                    createdReport = item
                    stage = "success"
                } else {
                    errorMessage = message
                    stage = "failed"
                }
            }
        }
    }

    val submit: () -> Unit = {
        submitted = true

        if (missingCount == 0 && !timeInvalid) {
            sendReport()
        }
    }

    BackHandler(enabled = stage == "sending") { }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .imePadding()
    ) {
        ScreenHeader(
            title = "Báo cáo sự cố",
            subtitle = "Hãy cho chúng tôi biết vấn đề bạn gặp phải",
            onBack = if (stage == "sending") null else onBack,
            actions = {
                if (stage == "form") {
                    TextButton(onClick = onViewReports) {
                        Text(
                            text = "Đã gửi",
                            color = AppColors.Primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        )

        when (stage) {
            "sending" -> {
                StatusStage(
                    modifier = Modifier.weight(1f),
                    illustrationColor = AppColors.PrimaryContainer,
                    illustration = {
                        CircularProgressIndicator(
                            color = AppColors.Primary,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(32.dp)
                        )
                    },
                    title = "Đang gửi báo cáo...",
                    message = "Vui lòng chờ trong giây lát. Báo cáo đang được gửi.",
                    reportCode = null,
                    banner = "Nội dung đã nhập được giữ lại nếu quá trình gửi bị gián đoạn.",
                    summary = ReportSummary(
                        title = reportTitle.trim(),
                        typeLabel = selectedType?.label ?: "",
                        severityLabel = selectedType?.severityLabel ?: "",
                        occurredText = occurredText,
                        description = description.trim()
                    ),
                    actions = { }
                )
            }

            "success" -> {
                val report = createdReport

                if (report != null) {
                    StatusStage(
                        modifier = Modifier.weight(1f),
                        illustrationColor = AppColors.SuccessContainer,
                        illustration = {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = AppColors.Success,
                                modifier = Modifier.size(36.dp)
                            )
                        },
                        title = "Báo cáo đã được gửi",
                        message = "Cảm ơn bạn đã phản hồi. Bộ phận hỗ trợ đã tiếp nhận và sẽ kiểm tra sự cố.",
                        reportCode = report.reportId,
                        banner = null,
                        summary = ReportSummary(
                            title = report.title,
                            typeLabel = report.incidentTypeLabel,
                            severityLabel = report.severityLabel,
                            occurredText = occurredText,
                            description = report.description
                        ),
                        actions = {
                            PrimaryButton(
                                text = "Quay lại trang chủ",
                                onClick = onBack
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            SecondaryButton(
                                text = "Xem chi tiết báo cáo",
                                onClick = onViewReports,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    )
                }
            }

            "failed" -> {
                StatusStage(
                    modifier = Modifier.weight(1f),
                    illustrationColor = AppColors.DangerContainer,
                    illustration = {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = AppColors.Danger,
                            modifier = Modifier.size(36.dp)
                        )
                    },
                    title = "Không thể gửi báo cáo",
                    message = errorMessage,
                    reportCode = null,
                    banner = "Nội dung đã nhập vẫn được giữ lại. Bạn không cần nhập lại.",
                    summary = ReportSummary(
                        title = reportTitle.trim(),
                        typeLabel = selectedType?.label ?: "",
                        severityLabel = selectedType?.severityLabel ?: "",
                        occurredText = occurredText,
                        description = description.trim()
                    ),
                    actions = {
                        PrimaryButton(
                            text = "Thử lại",
                            onClick = sendReport
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        SecondaryButton(
                            text = "Quay lại biểu mẫu",
                            onClick = { stage = "form" },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                )
            }

            else -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (submitted && (missingCount > 0 || timeInvalid)) {
                        InlineBanner(
                            text = if (missingCount > 0) {
                                "Vui lòng điền $missingCount trường bắt buộc bên dưới."
                            } else {
                                "Thời gian xảy ra sự cố chưa đúng định dạng."
                            },
                            textColor = AppColors.Danger,
                            backgroundColor = AppColors.DangerContainer,
                            icon = Icons.Default.Warning
                        )

                        Spacer(modifier = Modifier.height(4.dp))
                    }

                    FormLabel(text = "Loại sự cố", required = true)

                    TypeDropdown(
                        selectedIndex = typeIndex,
                        hasError = submitted && typeMissing,
                        onSelect = { typeIndex = it }
                    )

                    if (submitted && typeMissing) {
                        FieldError("Vui lòng chọn loại sự cố.")
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    FormLabel(text = "Tiêu đề báo cáo", required = true)

                    OutlinedTextField(
                        value = reportTitle,
                        onValueChange = {
                            if (it.length <= 120) {
                                reportTitle = it
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Nhập tiêu đề báo cáo", fontSize = 14.sp) },
                        singleLine = true,
                        isError = submitted && titleMissing,
                        shape = RoundedCornerShape(12.dp),
                        colors = incidentFieldColors()
                    )

                    if (submitted && titleMissing) {
                        FieldError("Vui lòng nhập tiêu đề báo cáo.")
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    FormLabel(text = "Mô tả chi tiết", required = true)

                    OutlinedTextField(
                        value = description,
                        onValueChange = {
                            if (it.length <= 1000) {
                                description = it
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 160.dp),
                        placeholder = {
                            Text(
                                "Mô tả vấn đề, thời điểm xảy ra và các bước dẫn đến lỗi...",
                                fontSize = 14.sp
                            )
                        },
                        minLines = 5,
                        isError = submitted && descriptionMissing,
                        shape = RoundedCornerShape(12.dp),
                        colors = incidentFieldColors(),
                        supportingText = {
                            Text(
                                text = "${description.length}/1.000",
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.End,
                                fontSize = 12.sp
                            )
                        }
                    )

                    if (submitted && descriptionMissing) {
                        FieldError("Vui lòng nhập mô tả chi tiết.")
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    FormLabel(text = "Thời gian xảy ra sự cố", optional = true)

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = dateText,
                            onValueChange = { dateText = it.take(10) },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("dd/mm/yyyy", fontSize = 14.sp) },
                            singleLine = true,
                            isError = submitted && timeInvalid,
                            shape = RoundedCornerShape(12.dp),
                            colors = incidentFieldColors()
                        )

                        OutlinedTextField(
                            value = timeText,
                            onValueChange = { timeText = it.take(5) },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("hh:mm", fontSize = 14.sp) },
                            singleLine = true,
                            isError = submitted && timeInvalid,
                            shape = RoundedCornerShape(12.dp),
                            colors = incidentFieldColors()
                        )
                    }

                    if (submitted && timeInvalid) {
                        FieldError("Nhập đủ cả ngày và giờ, ví dụ 02/12/2026 và 08:15.")
                    } else {
                        Text(
                            text = "Để trống nếu bạn không nhớ chính xác thời điểm.",
                            color = AppColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AppColors.Surface)
                        .navigationBarsPadding()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SecondaryButton(
                        text = "Hủy",
                        onClick = onBack,
                        modifier = Modifier.width(96.dp)
                    )

                    PrimaryButton(
                        text = "Gửi báo cáo",
                        onClick = submit,
                        modifier = Modifier.weight(1f),
                        icon = Icons.AutoMirrored.Filled.Send
                    )
                }
            }
        }
    }
}

@Composable
private fun incidentFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = AppColors.Primary,
    unfocusedBorderColor = AppColors.Border,
    errorBorderColor = AppColors.Danger,
    focusedContainerColor = AppColors.Surface,
    unfocusedContainerColor = AppColors.Surface,
    errorContainerColor = AppColors.Surface
)

@Composable
private fun FormLabel(
    text: String,
    required: Boolean = false,
    optional: Boolean = false
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = text,
            color = AppColors.TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )

        if (required) {
            Text(
                text = " *",
                color = AppColors.Primary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }

        if (optional) {
            Text(
                text = "  Tùy chọn",
                color = AppColors.TextSecondary,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun FieldError(text: String) {
    Text(
        text = text,
        color = AppColors.Danger,
        fontSize = 12.sp
    )
}

@Composable
private fun InlineBanner(
    text: String,
    textColor: Color,
    backgroundColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = textColor,
            modifier = Modifier.size(18.dp)
        )

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = text,
            color = textColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun TypeDropdown(
    selectedIndex: Int,
    hasError: Boolean,
    onSelect: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = incidentTypes.getOrNull(selectedIndex)
    val shape = RoundedCornerShape(12.dp)

    val borderColor = when {
        hasError -> AppColors.Danger
        expanded -> AppColors.Primary
        else -> AppColors.Border
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(shape)
                .background(AppColors.Surface)
                .border(BorderStroke(if (expanded) 2.dp else 1.dp, borderColor), shape)
                .clickable { expanded = true }
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = selected?.label ?: "Chọn loại sự cố",
                color = if (selected == null) AppColors.TextSecondary else AppColors.TextPrimary,
                fontSize = 15.sp,
                modifier = Modifier.weight(1f)
            )

            Icon(
                imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = AppColors.TextSecondary
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(AppColors.Surface)
        ) {
            incidentTypes.forEachIndexed { index, option ->
                val isSelected = index == selectedIndex

                DropdownMenuItem(
                    text = {
                        Text(
                            text = option.label,
                            color = if (isSelected) AppColors.Primary else AppColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    },
                    trailingIcon = {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = AppColors.Primary
                            )
                        }
                    },
                    onClick = {
                        onSelect(index)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, AppColors.Border),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = AppColors.TextPrimary
        )
    ) {
        Text(
            text = text,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun SeverityBadge(label: String) {
    when (label) {
        "Cao" -> StatusBadge(label, AppColors.Danger, AppColors.DangerContainer)
        "Thấp" -> StatusBadge(label, AppColors.TextSecondary, AppColors.Muted)
        else -> StatusBadge(label, AppColors.Primary, AppColors.PrimaryContainer)
    }
}

@Composable
private fun SummaryCard(summary: ReportSummary) {
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Thông tin báo cáo",
                color = AppColors.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )

            SeverityBadge(summary.severityLabel)
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = summary.title,
            color = AppColors.TextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = summary.typeLabel,
            color = AppColors.TextSecondary,
            fontSize = 13.sp
        )

        if (summary.occurredText != null) {
            Text(
                text = summary.occurredText,
                color = AppColors.TextSecondary,
                fontSize = 13.sp
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = summary.description,
            color = AppColors.TextSecondary,
            fontSize = 13.sp,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StatusStage(
    modifier: Modifier,
    illustrationColor: Color,
    illustration: @Composable () -> Unit,
    title: String,
    message: String,
    reportCode: String?,
    banner: String?,
    summary: ReportSummary,
    actions: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(illustrationColor),
            contentAlignment = Alignment.Center
        ) {
            illustration()
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = title,
            color = AppColors.TextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        if (reportCode != null) {
            Spacer(modifier = Modifier.height(10.dp))

            StatusBadge(
                text = reportCode,
                textColor = AppColors.Primary,
                backgroundColor = AppColors.PrimaryContainer
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = message,
            color = AppColors.TextSecondary,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )

        if (banner != null) {
            Spacer(modifier = Modifier.height(16.dp))

            InlineBanner(
                text = banner,
                textColor = AppColors.Primary,
                backgroundColor = AppColors.PrimaryContainer,
                icon = Icons.Default.Info
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        SummaryCard(summary)

        Spacer(modifier = Modifier.height(24.dp))

        actions()
    }
}