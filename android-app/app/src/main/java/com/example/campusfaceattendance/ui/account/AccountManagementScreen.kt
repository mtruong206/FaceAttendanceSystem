package com.example.campusfaceattendance.ui.account

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.util.Patterns
import android.widget.Toast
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campusfaceattendance.network.ApiClient
import com.example.campusfaceattendance.ui.theme.AppCard
import com.example.campusfaceattendance.ui.theme.AppColors
import com.example.campusfaceattendance.ui.theme.AppSearchField
import com.example.campusfaceattendance.ui.theme.FilterChipsRow
import com.example.campusfaceattendance.ui.theme.PrimaryButton
import com.example.campusfaceattendance.ui.theme.ScreenHeader
import com.example.campusfaceattendance.ui.theme.StatusBadge
import com.google.firebase.firestore.FirebaseFirestore

private val ROLE_OPTIONS = listOf(
    "all" to "Tất cả",
    "student" to "Sinh viên",
    "lecturer" to "Giảng viên",
    "admin" to "Admin"
)

private data class AccountItem(
    val id: String,
    val fullName: String,
    val email: String,
    val role: String,
    val isActive: Boolean,
    val studentId: String,
    val lecturerId: String
)

private data class CreatedCredential(
    val title: String,
    val fullName: String,
    val email: String,
    val temporaryPassword: String
)

@Composable
fun AccountManagementScreen(
    token: String,
    onBack: () -> Unit
) {
    var accounts by remember { mutableStateOf(emptyList<AccountItem>()) }
    var searchText by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf("all") }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf("") }

    var showCreateDialog by remember { mutableStateOf(false) }
    var credential by remember { mutableStateOf<CreatedCredential?>(null) }
    var resetTarget by remember { mutableStateOf<AccountItem?>(null) }
    var isResetting by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        val registration = FirebaseFirestore.getInstance()
            .collection("users")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    errorMessage = error.message ?: "Không thể tải dữ liệu tài khoản"
                    isLoading = false
                    return@addSnapshotListener
                }

                accounts = snapshot?.documents?.map { document ->
                    AccountItem(
                        id = document.id,
                        fullName = document.getString("fullName").orEmpty(),
                        email = document.getString("email").orEmpty(),
                        role = document.getString("role").orEmpty(),
                        isActive = document.getBoolean("isActive") ?: false,
                        studentId = document.getString("studentId").orEmpty(),
                        lecturerId = document.getString("lecturerId").orEmpty()
                    )
                } ?: emptyList()

                errorMessage = ""
                isLoading = false
            }

        onDispose {
            registration.remove()
        }
    }

    val filteredAccounts = remember(accounts, searchText, selectedRole) {
        val keyword = searchText.trim().lowercase()

        accounts.filter { account ->
            val matchesSearch = keyword.isEmpty() ||
                    account.fullName.lowercase().contains(keyword) ||
                    account.email.lowercase().contains(keyword) ||
                    account.studentId.lowercase().contains(keyword) ||
                    account.lecturerId.lowercase().contains(keyword)

            val matchesRole = selectedRole == "all" || account.role == selectedRole

            matchesSearch && matchesRole
        }.sortedBy { it.fullName.lowercase() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
    ) {
        ScreenHeader(
            title = "Quản lý tài khoản",
            subtitle = "${accounts.size} người dùng trong hệ thống",
            onBack = onBack
        )

        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Spacer(modifier = Modifier.height(16.dp))

            PrimaryButton(
                text = "Tạo tài khoản",
                onClick = { showCreateDialog = true },
                icon = Icons.Default.PersonAdd
            )

            Spacer(modifier = Modifier.height(12.dp))

            AppSearchField(
                value = searchText,
                onValueChange = { searchText = it },
                placeholder = "Tìm tên, email, MSSV..."
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        FilterChipsRow(
            options = ROLE_OPTIONS,
            selected = selectedRole,
            onSelect = { selectedRole = it }
        )

        Spacer(modifier = Modifier.height(12.dp))

        when {
            isLoading -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = AppColors.Primary)

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Đang tải tài khoản...",
                        color = AppColors.TextSecondary,
                        fontSize = 14.sp
                    )
                }
            }

            errorMessage.isNotEmpty() -> {
                Text(
                    text = errorMessage,
                    color = AppColors.Danger,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }

            filteredAccounts.isEmpty() -> {
                Text(
                    text = "Không tìm thấy tài khoản phù hợp",
                    color = AppColors.TextSecondary,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }

            else -> {
                Text(
                    text = "${filteredAccounts.size} tài khoản",
                    color = AppColors.TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 8.dp,
                        bottom = 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = filteredAccounts,
                        key = { it.id }
                    ) { account ->
                        AccountCard(
                            account = account,
                            onResetPassword = { resetTarget = account }
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateAccountDialog(
            token = token,
            onDismiss = { showCreateDialog = false },
            onCreated = { result ->
                showCreateDialog = false
                credential = result
            }
        )
    }

    credential?.let { item ->
        CredentialDialog(
            item = item,
            onClose = { credential = null }
        )
    }

    resetTarget?.let { target ->
        AlertDialog(
            onDismissRequest = {
                if (!isResetting) resetTarget = null
            },
            containerColor = AppColors.Surface,
            title = {
                Text(
                    text = "Cấp lại mật khẩu tạm",
                    color = AppColors.TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Mật khẩu cũ của ${target.fullName.ifBlank { target.email }} sẽ bị vô hiệu ngay và tài khoản sẽ bị đăng xuất khỏi các thiết bị. Bạn có chắc chắn muốn tiếp tục không?",
                    color = AppColors.TextSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !isResetting,
                    onClick = {
                        isResetting = true

                        ApiClient.resetAccountPassword(
                            token = token,
                            uid = target.id
                        ) { success, message, password ->
                            isResetting = false
                            resetTarget = null

                            if (success && password != null) {
                                credential = CreatedCredential(
                                    title = "Đã cấp lại mật khẩu tạm",
                                    fullName = target.fullName,
                                    email = target.email,
                                    temporaryPassword = password
                                )
                            } else {
                                notice = message
                            }
                        }
                    }
                ) {
                    Text(
                        text = if (isResetting) "Đang xử lý..." else "Xác nhận",
                        color = AppColors.Primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isResetting,
                    onClick = { resetTarget = null }
                ) {
                    Text("Hủy", color = AppColors.TextSecondary)
                }
            }
        )
    }

    if (notice.isNotBlank()) {
        AlertDialog(
            onDismissRequest = { notice = "" },
            containerColor = AppColors.Surface,
            title = {
                Text(
                    text = "Không thể thực hiện",
                    color = AppColors.TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = notice,
                    color = AppColors.TextSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { notice = "" }) {
                    Text(
                        text = "Đóng",
                        color = AppColors.Primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        )
    }
}

@Composable
private fun dialogFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = AppColors.Primary,
    unfocusedBorderColor = AppColors.Border,
    focusedContainerColor = AppColors.Surface,
    unfocusedContainerColor = AppColors.Surface
)

@Composable
private fun roleChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = AppColors.Surface,
    selectedContainerColor = AppColors.PrimaryContainer,
    labelColor = AppColors.TextSecondary,
    selectedLabelColor = AppColors.Primary
)

@Composable
private fun CreateAccountDialog(
    token: String,
    onDismiss: () -> Unit,
    onCreated: (CreatedCredential) -> Unit
) {
    var role by remember { mutableStateOf("student") }
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var personalId by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = {
            if (!isSubmitting) onDismiss()
        },
        containerColor = AppColors.Surface,
        title = {
            Text(
                text = "Tạo tài khoản mới",
                color = AppColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = role == "student",
                        enabled = !isSubmitting,
                        onClick = {
                            role = "student"
                            personalId = ""
                        },
                        label = { Text("Sinh viên") },
                        shape = RoundedCornerShape(10.dp),
                        colors = roleChipColors()
                    )

                    FilterChip(
                        selected = role == "lecturer",
                        enabled = !isSubmitting,
                        onClick = {
                            role = "lecturer"
                            personalId = ""
                        },
                        label = { Text("Giảng viên") },
                        shape = RoundedCornerShape(10.dp),
                        colors = roleChipColors()
                    )
                }

                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Họ và tên") },
                    singleLine = true,
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(12.dp),
                    colors = dialogFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    singleLine = true,
                    enabled = !isSubmitting,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email
                    ),
                    shape = RoundedCornerShape(12.dp),
                    colors = dialogFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = personalId,
                    onValueChange = { personalId = it },
                    label = {
                        Text(if (role == "student") "MSSV" else "Mã giảng viên")
                    },
                    singleLine = true,
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(12.dp),
                    colors = dialogFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMessage.isNotBlank()) {
                    Text(
                        text = errorMessage,
                        color = AppColors.Danger,
                        fontSize = 13.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.Primary
                ),
                onClick = {
                    val cleanName = fullName.trim()
                    val cleanEmail = email.trim()
                    val cleanId = personalId.trim()

                    errorMessage = when {
                        cleanName.length < 2 ->
                            "Họ và tên phải có ít nhất 2 ký tự."

                        !Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches() ->
                            "Email không hợp lệ."

                        cleanId.isEmpty() ->
                            if (role == "student") "Vui lòng nhập MSSV."
                            else "Vui lòng nhập mã giảng viên."

                        else -> ""
                    }

                    if (errorMessage.isEmpty()) {
                        isSubmitting = true

                        ApiClient.createAccount(
                            token = token,
                            role = role,
                            fullName = cleanName,
                            email = cleanEmail,
                            studentId = if (role == "student") cleanId else null,
                            lecturerId = if (role == "lecturer") cleanId else null
                        ) { success, message, password ->
                            isSubmitting = false

                            if (success && password != null) {
                                onCreated(
                                    CreatedCredential(
                                        title = "Tạo tài khoản thành công",
                                        fullName = cleanName,
                                        email = cleanEmail,
                                        temporaryPassword = password
                                    )
                                )
                            } else {
                                errorMessage = message
                            }
                        }
                    }
                }
            ) {
                Text(if (isSubmitting) "Đang tạo..." else "Tạo tài khoản")
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isSubmitting,
                onClick = onDismiss
            ) {
                Text("Hủy", color = AppColors.TextSecondary)
            }
        }
    )
}

@Composable
private fun CredentialDialog(
    item: CreatedCredential,
    onClose: () -> Unit
) {
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = {},
        containerColor = AppColors.Surface,
        title = {
            Text(
                text = item.title,
                color = AppColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = item.fullName.ifBlank { item.email },
                    color = AppColors.TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = "Email: ${item.email}",
                    color = AppColors.TextSecondary,
                    fontSize = 14.sp
                )

                Text(
                    text = "Mật khẩu tạm",
                    color = AppColors.TextSecondary,
                    fontSize = 13.sp
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AppColors.PrimaryContainer)
                        .padding(14.dp)
                ) {
                    Text(
                        text = item.temporaryPassword,
                        color = AppColors.Primary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = "Mật khẩu này chỉ hiển thị một lần. Hãy sao chép và gửi cho người dùng trước khi đóng.",
                    color = AppColors.Warning,
                    fontSize = 12.sp
                )

                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    onClick = {
                        val clipboard = context.getSystemService(
                            Context.CLIPBOARD_SERVICE
                        ) as ClipboardManager

                        val text = "Email: ${item.email}\nMật khẩu tạm: ${item.temporaryPassword}"

                        clipboard.setPrimaryClip(
                            ClipData.newPlainText("Thông tin đăng nhập", text)
                        )

                        Toast.makeText(
                            context,
                            "Đã sao chép thông tin đăng nhập",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = null,
                        tint = AppColors.Primary,
                        modifier = Modifier.size(18.dp)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = "Sao chép thông tin đăng nhập",
                        color = AppColors.Primary
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onClose) {
                Text(
                    text = "Đã lưu, đóng",
                    color = AppColors.Primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    )
}

@Composable
private fun AccountCard(
    account: AccountItem,
    onResetPassword: () -> Unit
) {
    val roleName = when (account.role) {
        "student" -> "Sinh viên"
        "lecturer" -> "Giảng viên"
        "admin" -> "Quản trị viên"
        else -> "Chưa xác định"
    }

    val accountCode = when (account.role) {
        "student" -> account.studentId
        "lecturer" -> account.lecturerId
        else -> ""
    }

    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(AppColors.PrimaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = account.fullName.firstOrNull()?.uppercase() ?: "?",
                    color = AppColors.Primary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp, end = 8.dp)
            ) {
                Text(
                    text = account.fullName.ifBlank { "Chưa có họ tên" },
                    color = AppColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )

                Text(
                    text = account.email,
                    color = AppColors.TextSecondary,
                    fontSize = 12.sp
                )

                Text(
                    text = if (accountCode.isNotBlank()) {
                        "$roleName • $accountCode"
                    } else {
                        roleName
                    },
                    color = AppColors.Primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            if (account.isActive) {
                StatusBadge(
                    text = "Hoạt động",
                    textColor = AppColors.Success,
                    backgroundColor = AppColors.SuccessContainer
                )
            } else {
                StatusBadge(
                    text = "Đã khóa",
                    textColor = AppColors.Danger,
                    backgroundColor = AppColors.DangerContainer
                )
            }
        }

        if (account.role == "student" || account.role == "lecturer") {
            HorizontalDivider(
                color = AppColors.Border,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            TextButton(onClick = onResetPassword) {
                Text(
                    text = "🔑 Cấp lại mật khẩu tạm",
                    color = AppColors.Primary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}