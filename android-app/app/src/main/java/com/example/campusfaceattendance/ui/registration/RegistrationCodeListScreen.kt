package com.example.campusfaceattendance.ui.registration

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campusfaceattendance.network.ApiClient
import com.example.campusfaceattendance.network.RegistrationCodeItem
import com.example.campusfaceattendance.ui.theme.AppCard
import com.example.campusfaceattendance.ui.theme.AppColors
import com.example.campusfaceattendance.ui.theme.ScreenHeader
import com.example.campusfaceattendance.ui.theme.StatusBadge

@Composable
fun RegistrationCodeListScreen(
    token: String,
    onBack: () -> Unit
) {
    var codes by remember { mutableStateOf<List<RegistrationCodeItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    var selectedCode by remember { mutableStateOf<RegistrationCodeItem?>(null) }
    var isRevoking by remember { mutableStateOf(false) }

    fun loadCodes() {
        isLoading = true

        ApiClient.getRegistrationCodes(token) { success, result, data ->
            isLoading = false

            if (success) {
                codes = data
                message = ""
                isError = false
            } else {
                message = result
                isError = true
            }
        }
    }

    LaunchedEffect(token) {
        loadCodes()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
    ) {
        ScreenHeader(
            title = "Quản lý mã đăng ký",
            subtitle = "${codes.size} mã sinh viên và giảng viên",
            onBack = onBack,
            actions = {
                TextButton(onClick = { loadCodes() }) {
                    Text(
                        text = "🔄 Làm mới",
                        color = AppColors.Primary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        )

        if (isLoading && codes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = AppColors.Primary)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (message.isNotBlank()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isError) AppColors.DangerContainer else AppColors.SuccessContainer
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = message,
                                color = if (isError) AppColors.Danger else AppColors.Success,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                if (codes.isEmpty()) {
                    item {
                        Text(
                            text = "Chưa có mã đăng ký nào",
                            color = AppColors.TextSecondary,
                            fontSize = 14.sp
                        )
                    }
                }

                items(codes, key = { it.codeId }) { code ->
                    CodeCard(
                        code = code,
                        enabled = !isRevoking,
                        onRevoke = { selectedCode = code }
                    )
                }
            }
        }
    }

    selectedCode?.let { code ->
        AlertDialog(
            onDismissRequest = {
                if (!isRevoking) selectedCode = null
            },
            containerColor = AppColors.Surface,
            title = {
                Text(
                    text = "Xác nhận thu hồi",
                    color = AppColors.TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Bạn có chắc muốn thu hồi mã đăng ký của ${code.fullName} không?",
                    color = AppColors.TextSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !isRevoking,
                    onClick = {
                        isRevoking = true

                        ApiClient.revokeRegistrationCode(token, code.codeId) { success, result ->
                            isRevoking = false
                            selectedCode = null

                            if (success) {
                                loadCodes()
                            }

                            message = result
                            isError = !success
                        }
                    }
                ) {
                    Text(
                        text = "Xác nhận",
                        color = AppColors.Danger,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isRevoking,
                    onClick = { selectedCode = null }
                ) {
                    Text("Hủy", color = AppColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun CodeCard(
    code: RegistrationCodeItem,
    enabled: Boolean,
    onRevoke: () -> Unit
) {
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = code.fullName.ifBlank { code.email },
                color = AppColors.TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                modifier = Modifier.weight(1f)
            )

            CodeStatusBadge(code.status)
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "✉️ ${code.email}",
            color = AppColors.TextSecondary,
            fontSize = 13.sp
        )

        Text(
            text = "🎓 ${if (code.role == "student") "Sinh viên" else "Giảng viên"}",
            color = AppColors.TextSecondary,
            fontSize = 13.sp
        )

        if (!code.studentId.isNullOrBlank()) {
            Text(
                text = "🪪 MSSV: ${code.studentId}",
                color = AppColors.TextSecondary,
                fontSize = 13.sp
            )
        }

        if (!code.lecturerId.isNullOrBlank()) {
            Text(
                text = "🪪 Mã giảng viên: ${code.lecturerId}",
                color = AppColors.TextSecondary,
                fontSize = 13.sp
            )
        }

        if (!code.expiresAt.isNullOrBlank()) {
            Text(
                text = "⏰ Hết hạn: ${code.expiresAt}",
                color = AppColors.TextSecondary,
                fontSize = 12.sp
            )
        }

        if (code.status == "available") {
            HorizontalDivider(
                color = AppColors.Border,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            TextButton(
                onClick = onRevoke,
                enabled = enabled
            ) {
                Text(
                    text = "🚫 Thu hồi mã",
                    color = AppColors.Danger,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun CodeStatusBadge(status: String) {
    when (status) {
        "available" -> StatusBadge("Có hiệu lực", AppColors.Success, AppColors.SuccessContainer)
        "used" -> StatusBadge("Đã sử dụng", AppColors.Primary, AppColors.PrimaryContainer)
        "expired" -> StatusBadge("Hết hạn", AppColors.Warning, AppColors.WarningContainer)
        "revoked" -> StatusBadge("Đã thu hồi", AppColors.Danger, AppColors.DangerContainer)
        else -> StatusBadge(status, AppColors.TextSecondary, AppColors.Muted)
    }
}