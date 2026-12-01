package com.example.campusfaceattendance.ui.student

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campusfaceattendance.network.ApiClient
import com.example.campusfaceattendance.network.StudentSessionItem
import com.example.campusfaceattendance.ui.theme.AppColors
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

private val PrimaryBlue = Color(0xFF2457A7)
private val PageBackground = Color(0xFFF4F7FC)

private fun formatVietnamTime(iso: String?, pattern: String): String {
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

private fun statusOf(session: StudentSessionItem): Pair<String, Color> {
    val recorded = session.attendanceStatus

    if (recorded != null) {
        return when (recorded) {
            "present" -> "Có mặt" to Color(0xFF16834A)
            "late" -> "Đi trễ" to Color(0xFFB7791F)
            "absent" -> "Vắng" to Color(0xFFC62828)
            else -> recorded to Color.Gray
        }
    }

    return when {
        session.canCheckIn -> "Đang mở điểm danh" to PrimaryBlue
        session.windowState == "ended" -> "Chưa ghi nhận" to Color.Gray
        session.windowState == "upcoming" -> "Sắp tới" to Color(0xFFB7791F)
        else -> "Chờ giảng viên mở" to Color(0xFF64748B)
    }
}

@Composable
fun StudentScheduleScreen(
    token: String,
    onBack: () -> Unit
) {
    var sessions by remember { mutableStateOf<List<StudentSessionItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf("") }
    var showPast by remember { mutableStateOf(false) }

    fun loadSchedule() {
        isLoading = true
        errorMessage = ""

        ApiClient.getStudentSchedule(token) { success, message, data ->
            isLoading = false

            if (success) {
                sessions = data
            } else {
                errorMessage = message
            }
        }
    }

    LaunchedEffect(token) {
        loadSchedule()
    }

    BackHandler {
        onBack()
    }

    val pastSessions = sessions.filter { it.windowState == "ended" }
    val upcomingSessions = sessions.filter { it.windowState != "ended" }

    val attendedCount = pastSessions.count {
        it.attendanceStatus == "present" || it.attendanceStatus == "late"
    }

    val visibleSessions = if (showPast) {
        pastSessions.reversed()
    } else {
        upcomingSessions
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBackground)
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
                    text = "Lịch học của tôi",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Các buổi học và trạng thái điểm danh",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 12.sp
                )
            }

            IconButton(onClick = { loadSchedule() }) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Làm mới",
                    tint = Color.White
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Đã điểm danh",
                            color = Color.Gray,
                            fontSize = 13.sp
                        )

                        Text(
                            text = "$attendedCount/${pastSessions.size}",
                            color = PrimaryBlue,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = "buổi học đã diễn ra",
                            color = Color.Gray,
                            fontSize = 12.sp
                        )
                    }

                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = PrimaryBlue,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showPast,
                    onClick = { showPast = false },
                    label = { Text("Sắp tới (${upcomingSessions.size})") }
                )

                FilterChip(
                    selected = showPast,
                    onClick = { showPast = true },
                    label = { Text("Đã qua (${pastSessions.size})") }
                )
            }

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
                        CircularProgressIndicator(color = PrimaryBlue)

                        Spacer(modifier = Modifier.height(12.dp))

                        Text("Đang tải lịch học...")
                    }
                }

                errorMessage.isNotBlank() -> {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                visibleSessions.isEmpty() -> {
                    Text(
                        text = if (sessions.isEmpty()) {
                            "Bạn chưa được ghi danh vào lớp học nào."
                        } else if (showPast) {
                            "Chưa có buổi học nào đã qua."
                        } else {
                            "Không còn buổi học sắp tới."
                        },
                        color = Color.Gray
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(visibleSessions, key = { it.sessionId }) { session ->
                            SessionCard(session)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionCard(session: StudentSessionItem) {
    val (statusLabel, statusColor) = statusOf(session)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = session.className,
                    color = Color(0xFF26354A),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )

                Surface(
                    color = statusColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(
                        text = statusLabel,
                        color = statusColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Text(
                text = "Tuần ${session.weekNumber} • Phòng ${session.room}",
                color = PrimaryBlue,
                fontSize = 13.sp
            )

            Text(
                text = "${formatVietnamTime(session.startAt, "dd/MM/yyyy")} • " +
                        "${formatVietnamTime(session.startAt, "HH:mm")} – " +
                        formatVietnamTime(session.endAt, "HH:mm"),
                fontSize = 13.sp
            )

            Text(
                text = "Điểm danh: ${formatVietnamTime(session.checkInOpensAt, "HH:mm")} – " +
                        "${formatVietnamTime(session.checkInClosesAt, "HH:mm")} • " +
                        "Tính trễ sau ${formatVietnamTime(session.lateAfter, "HH:mm")}",
                color = Color.Gray,
                fontSize = 12.sp
            )

            if (session.checkedInAt != null) {
                Text(
                    text = "Điểm danh lúc ${formatVietnamTime(session.checkedInAt, "HH:mm dd/MM/yyyy")}",
                    color = Color(0xFF16834A),
                    fontSize = 12.sp
                )
            }

            if (session.canCheckIn) {
                Text(
                    text = "Giảng viên đã mở điểm danh. Điểm danh bằng khuôn mặt sẽ có ở bước tiếp theo.",
                    color = PrimaryBlue,
                    fontSize = 12.sp
                )
            }
        }
    }
}