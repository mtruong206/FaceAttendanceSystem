package com.example.campusfaceattendance.ui.diemdanh

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campusfaceattendance.auth.UserProfile
import com.example.campusfaceattendance.ui.theme.AppCard
import com.example.campusfaceattendance.ui.theme.AppColors
import com.example.campusfaceattendance.ui.theme.StatusBadge

@Composable
fun DashboardScreen(
    profile: UserProfile,
    onLogout: () -> Unit,
    onFeatureClick: (String) -> Unit
) {
    val roleName = when (profile.role) {
        "admin" -> "Quản trị viên"
        "lecturer" -> "Giảng viên"
        "student" -> "Sinh viên"
        else -> "Người dùng"
    }

    val roleFeatures = when (profile.role) {
        "student" -> listOf(
            "Lịch học của tôi",
            "Điểm danh",
            "Đăng ký khuôn mặt",
            "Lịch sử điểm danh",
            "Thống kê chuyên cần"
        )

        "lecturer" -> listOf(
            "Lớp học phụ trách",
            "Tạo phiên điểm danh",
            "Danh sách sinh viên",
            "Thống kê chuyên cần"
        )

        "admin" -> listOf(
            "Quản lý tài khoản",
            "Cấp mã đăng ký",
            "Quản lý mã đăng ký",
            "Quản lý lớp học",
            "Quản lý môn học",
            "Quản lý điểm danh",
            "Quản lý báo cáo sự cố"
        )

        else -> emptyList()
    }

    val features = when {
        roleFeatures.isEmpty() -> roleFeatures
        profile.role == "student" || profile.role == "lecturer" ->
            roleFeatures + "Báo cáo sự cố" + "Đổi mật khẩu"
        else -> roleFeatures + "Đổi mật khẩu"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppColors.Surface)
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Xin chào, ${profile.fullName} 👋",
                    color = AppColors.TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(6.dp))

                StatusBadge(
                    text = roleName,
                    textColor = AppColors.Primary,
                    backgroundColor = AppColors.PrimaryContainer
                )
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(AppColors.PrimaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = profile.fullName.firstOrNull()?.uppercase() ?: "U",
                    color = AppColors.Primary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(top = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Chức năng hệ thống",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.TextPrimary
                    )

                    Text(
                        text = "Chọn chức năng bạn muốn sử dụng",
                        fontSize = 13.sp,
                        color = AppColors.TextSecondary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            items(features) { feature ->
                FeatureCard(
                    title = feature,
                    icon = getFeatureIcon(feature),
                    onClick = { onFeatureClick(feature) }
                )
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))

                OutlinedButton(
                    onClick = onLogout,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AppColors.Border),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = AppColors.Danger
                    )
                ) {
                    Text(
                        text = "Đăng xuất",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun FeatureCard(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    AppCard(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AppColors.PrimaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = AppColors.Primary,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Text(
                text = title,
                color = AppColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )

            Icon(
                imageVector = Icons.Default.KeyboardArrowRight,
                contentDescription = null,
                tint = AppColors.TextSecondary
            )
        }
    }
}

private fun getFeatureIcon(feature: String): ImageVector {
    return when (feature) {
        "Quản lý tài khoản" -> Icons.Default.People
        "Cấp mã đăng ký" -> Icons.Default.VpnKey
        "Quản lý mã đăng ký" -> Icons.Default.Key
        "Quản lý lớp học" -> Icons.Default.Class
        "Quản lý môn học" -> Icons.Default.MenuBook
        "Quản lý điểm danh" -> Icons.Default.AssignmentTurnedIn
        "Quản lý báo cáo sự cố" -> Icons.Default.ReportProblem
        "Lịch học của tôi" -> Icons.Default.CalendarMonth
        "Điểm danh" -> Icons.Default.LocationOn
        "Đăng ký khuôn mặt" -> Icons.Default.Face
        "Lịch sử điểm danh" -> Icons.Default.History
        "Thống kê chuyên cần" -> Icons.Default.QueryStats
        "Lớp học phụ trách" -> Icons.Default.School
        "Tạo phiên điểm danh" -> Icons.Default.AssignmentTurnedIn
        "Danh sách sinh viên" -> Icons.Default.Groups
        "Đổi mật khẩu" -> Icons.Default.Lock
        "Báo cáo sự cố" -> Icons.Default.ReportProblem
        else -> Icons.Default.AccountBalance
    }
}