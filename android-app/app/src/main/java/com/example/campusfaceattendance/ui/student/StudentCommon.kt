package com.example.campusfaceattendance.ui.student

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campusfaceattendance.network.StudentSessionItem
import com.example.campusfaceattendance.ui.theme.AppColors
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

internal val StudentBlue = Color(0xFF2457A7)
internal val StudentBackground = Color(0xFFF4F7FC)
internal val StudentGreen = Color(0xFF16834A)
internal val StudentAmber = Color(0xFFB7791F)
internal val StudentRed = Color(0xFFC62828)
internal val StudentGray = Color(0xFF64748B)

internal fun studentTime(iso: String?, pattern: String): String {
    if (iso.isNullOrBlank() || iso.length < 19) return "--"

    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
        parser.timeZone = TimeZone.getTimeZone("UTC")

        val date = parser.parse(iso.substring(0, 19))

        val formatter = SimpleDateFormat(pattern, Locale.US)
        formatter.timeZone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")

        formatter.format(date!!)
    } catch (e: Exception) {
        "--"
    }
}

internal fun studentStatus(session: StudentSessionItem): Pair<String, Color> {
    val recorded = session.attendanceStatus

    if (recorded != null) {
        return when (recorded) {
            "present" -> "Có mặt" to StudentGreen
            "late" -> "Đi trễ" to StudentAmber
            "absent" -> "Vắng" to StudentRed
            else -> recorded to Color.Gray
        }
    }

    return when {
        session.canCheckIn -> "Đang mở điểm danh" to StudentBlue
        session.windowState == "ended" -> "Chưa ghi nhận" to Color.Gray
        session.windowState == "upcoming" -> "Sắp tới" to StudentAmber
        else -> "Chờ giảng viên mở" to StudentGray
    }
}

@Composable
internal fun StudentHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    onRefresh: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppColors.Primary)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.Default.ArrowBack,
                contentDescription = "Quay lại",
                tint = Color.White
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 12.sp
            )
        }

        if (onRefresh != null) {
            IconButton(onClick = onRefresh) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Làm mới",
                    tint = Color.White
                )
            }
        }
    }
}

@Composable
internal fun StudentLoading(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(color = StudentBlue)

        Spacer(modifier = Modifier.height(12.dp))

        Text("Đang tải...")
    }
}

@Composable
internal fun StudentBadge(label: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(20.dp)
    ) {
        Text(
            text = label,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}