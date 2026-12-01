package com.example.campusfaceattendance.ui.registration

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campusfaceattendance.network.ApiClient
import com.example.campusfaceattendance.ui.theme.AppCard
import com.example.campusfaceattendance.ui.theme.AppColors
import com.example.campusfaceattendance.ui.theme.PrimaryButton
import com.example.campusfaceattendance.ui.theme.ScreenHeader

@Composable
private fun codeFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = AppColors.Primary,
    unfocusedBorderColor = AppColors.Border,
    focusedContainerColor = AppColors.Surface,
    unfocusedContainerColor = AppColors.Surface
)

@Composable
private fun codeChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = AppColors.Surface,
    selectedContainerColor = AppColors.PrimaryContainer,
    labelColor = AppColors.TextSecondary,
    selectedLabelColor = AppColors.Primary
)

@Composable
fun RegistrationCodeScreen(
    token: String,
    onBack: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current

    var role by remember { mutableStateOf("student") }
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var studentId by remember { mutableStateOf("") }
    var lecturerId by remember { mutableStateOf("") }
    var expiresInHours by remember { mutableStateOf("24") }

    var generatedCode by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }

    fun submit() {
        val hours = expiresInHours.toIntOrNull()

        when {
            fullName.trim().length < 2 -> {
                message = "Vui lòng nhập họ tên hợp lệ."
            }

            !android.util.Patterns.EMAIL_ADDRESS
                .matcher(email.trim()).matches() -> {
                message = "Địa chỉ email không hợp lệ."
            }

            role == "student" && studentId.isBlank() -> {
                message = "Vui lòng nhập mã số sinh viên."
            }

            role == "lecturer" && lecturerId.isBlank() -> {
                message = "Vui lòng nhập mã giảng viên."
            }

            hours == null || hours !in 1..168 -> {
                message = "Thời hạn phải từ 1 đến 168 giờ."
            }

            else -> {
                isLoading = true
                message = ""
                generatedCode = ""

                ApiClient.createRegistrationCode(
                    token = token,
                    role = role,
                    fullName = fullName.trim(),
                    email = email.trim(),
                    studentId = if (role == "student") studentId.trim() else null,
                    lecturerId = if (role == "lecturer") lecturerId.trim() else null,
                    expiresInHours = hours
                ) { success, result, code ->
                    isLoading = false
                    message = result

                    if (success && !code.isNullOrBlank()) {
                        generatedCode = code
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
    ) {
        ScreenHeader(
            title = "Cấp mã đăng ký",
            subtitle = "Tạo mã cho sinh viên hoặc giảng viên",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Thông tin người đăng ký",
                color = AppColors.TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Vai trò",
                color = AppColors.TextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = role == "student",
                    onClick = {
                        role = "student"
                        lecturerId = ""
                    },
                    label = { Text("Sinh viên") },
                    shape = RoundedCornerShape(10.dp),
                    colors = codeChipColors()
                )

                FilterChip(
                    selected = role == "lecturer",
                    onClick = {
                        role = "lecturer"
                        studentId = ""
                    },
                    label = { Text("Giảng viên") },
                    shape = RoundedCornerShape(10.dp),
                    colors = codeChipColors()
                )
            }

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Họ và tên") },
                singleLine = true,
                enabled = !isLoading,
                shape = RoundedCornerShape(12.dp),
                colors = codeFieldColors()
            )

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Địa chỉ email") },
                singleLine = true,
                enabled = !isLoading,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                shape = RoundedCornerShape(12.dp),
                colors = codeFieldColors()
            )

            if (role == "student") {
                OutlinedTextField(
                    value = studentId,
                    onValueChange = { studentId = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Mã số sinh viên") },
                    singleLine = true,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(12.dp),
                    colors = codeFieldColors()
                )
            } else {
                OutlinedTextField(
                    value = lecturerId,
                    onValueChange = { lecturerId = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Mã giảng viên") },
                    singleLine = true,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(12.dp),
                    colors = codeFieldColors()
                )
            }

            OutlinedTextField(
                value = expiresInHours,
                onValueChange = { expiresInHours = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Thời hạn mã (giờ)") },
                singleLine = true,
                enabled = !isLoading,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(12.dp),
                colors = codeFieldColors()
            )

            PrimaryButton(
                text = if (isLoading) "⏳ Đang tạo mã..." else "🎟️ Tạo mã đăng ký",
                onClick = {
                    if (!isLoading) {
                        submit()
                    }
                }
            )

            if (message.isNotBlank()) {
                val success = generatedCode.isNotBlank()

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (success) AppColors.SuccessContainer else AppColors.DangerContainer
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = message,
                        color = if (success) AppColors.Success else AppColors.Danger,
                        fontSize = 13.sp
                    )
                }
            }

            if (generatedCode.isNotBlank()) {
                AppCard {
                    Text(
                        text = "✅ Mã đăng ký đã tạo",
                        color = AppColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(AppColors.PrimaryContainer)
                            .padding(14.dp)
                    ) {
                        Text(
                            text = generatedCode,
                            color = AppColors.Primary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    PrimaryButton(
                        text = "📋 Sao chép mã",
                        onClick = {
                            clipboardManager.setText(AnnotatedString(generatedCode))
                            message = "Đã sao chép mã đăng ký."
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}