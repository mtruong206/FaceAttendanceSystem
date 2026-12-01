package com.example.campusfaceattendance.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campusfaceattendance.network.ApiClient

private val ChangePrimary = Color(0xFF2563EB)
private val ChangeBackground = Color(0xFFF4F6FB)
private val ChangeTitle = Color(0xFF0F172A)
private val ChangeMuted = Color(0xFF64748B)
private val ChangeFieldBorder = Color(0xFFE2E8F0)
private val ChangeError = Color(0xFFDC2626)

@Composable
fun ChangePasswordScreen(
    token: String,
    isForced: Boolean,
    onCancel: () -> Unit,
    onPasswordChanged: () -> Unit
) {
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var isSuccess by remember { mutableStateOf(false) }

    fun submit() {
        message = when {
            currentPassword.isEmpty() ->
                "Vui lòng nhập mật khẩu hiện tại."

            newPassword.length < 8 ->
                "Mật khẩu mới phải có ít nhất 8 ký tự."

            !newPassword.any { it.isLetter() } || !newPassword.any { it.isDigit() } ->
                "Mật khẩu mới phải có cả chữ và số."

            newPassword == currentPassword ->
                "Mật khẩu mới phải khác mật khẩu hiện tại."

            confirmPassword != newPassword ->
                "Xác nhận mật khẩu không khớp."

            else -> ""
        }

        if (message.isNotEmpty()) return

        isLoading = true

        ApiClient.changePassword(
            token = token,
            currentPassword = currentPassword,
            newPassword = newPassword
        ) { success, result ->
            isLoading = false

            if (success) {
                isSuccess = true
            } else {
                message = result
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ChangeBackground)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 24.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        TextButton(
            onClick = onCancel,
            enabled = !isLoading
        ) {
            Text(
                text = if (isForced) "Đăng xuất" else "← Quay lại",
                color = ChangePrimary
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Đổi mật khẩu",
            color = ChangeTitle,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = if (isForced) {
                "Bạn đang dùng mật khẩu tạm. Hãy đặt mật khẩu mới để tiếp tục sử dụng hệ thống."
            } else {
                "Nhập mật khẩu hiện tại và mật khẩu mới của bạn."
            },
            color = ChangeMuted,
            fontSize = 15.sp
        )

        Spacer(modifier = Modifier.height(28.dp))

        PasswordField(
            label = "Mật khẩu hiện tại",
            value = currentPassword,
            enabled = !isLoading,
            onValueChange = {
                currentPassword = it
                message = ""
            }
        )

        Spacer(modifier = Modifier.height(18.dp))

        PasswordField(
            label = "Mật khẩu mới",
            value = newPassword,
            enabled = !isLoading,
            onValueChange = {
                newPassword = it
                message = ""
            }
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Tối thiểu 8 ký tự, gồm cả chữ và số.",
            color = ChangeMuted,
            fontSize = 12.sp
        )

        Spacer(modifier = Modifier.height(18.dp))

        PasswordField(
            label = "Nhập lại mật khẩu mới",
            value = confirmPassword,
            enabled = !isLoading,
            onValueChange = {
                confirmPassword = it
                message = ""
            }
        )

        if (message.isNotBlank()) {
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = message,
                color = ChangeError,
                fontSize = 13.sp
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = { submit() },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            enabled = !isLoading,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ChangePrimary)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                Text(
                    text = "Đổi mật khẩu",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }

    if (isSuccess) {
        AlertDialog(
            onDismissRequest = {},
            title = {
                Text("Đổi mật khẩu thành công")
            },
            text = {
                Text("Vì lý do bảo mật, bạn cần đăng nhập lại bằng mật khẩu mới.")
            },
            confirmButton = {
                TextButton(onClick = onPasswordChanged) {
                    Text("Đăng nhập lại")
                }
            }
        )
    }
}

@Composable
private fun PasswordField(
    label: String,
    value: String,
    enabled: Boolean,
    onValueChange: (String) -> Unit
) {
    var showPassword by remember { mutableStateOf(false) }

    Text(
        text = label,
        color = ChangeTitle,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold
    )

    Spacer(modifier = Modifier.height(8.dp))

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        trailingIcon = {
            TextButton(onClick = { showPassword = !showPassword }) {
                Text(
                    text = if (showPassword) "Ẩn" else "Hiện",
                    color = ChangePrimary,
                    fontSize = 13.sp
                )
            }
        },
        singleLine = true,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        visualTransformation = if (showPassword) {
            VisualTransformation.None
        } else {
            PasswordVisualTransformation()
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            disabledContainerColor = Color.White,
            focusedBorderColor = ChangePrimary,
            unfocusedBorderColor = ChangeFieldBorder
        )
    )
}