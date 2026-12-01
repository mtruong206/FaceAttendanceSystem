package com.example.campusfaceattendance.ui.lecturer

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campusfaceattendance.network.ApiClient
import com.example.campusfaceattendance.network.AttendanceStudentItem
import com.example.campusfaceattendance.network.ClassStatsResult
import com.example.campusfaceattendance.network.LecturerSessionItem
import com.example.campusfaceattendance.network.SessionAttendanceResult
import com.example.campusfaceattendance.network.StatsSessionItem
import com.example.campusfaceattendance.network.StatsStudentItem
import kotlin.math.roundToInt

@Composable
fun SessionAttendanceScreen(
    token: String,
    session: LecturerSessionItem,
    className: String,
    onBack: () -> Unit
) {
    var result by remember { mutableStateOf<SessionAttendanceResult?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }

    fun load() {
        isLoading = true
        errorMessage = ""

        ApiClient.getSessionAttendance(token, session.sessionId) { success, message, data ->
            isLoading = false

            if (success && data != null) {
                result = data
            } else {
                errorMessage = message
            }
        }
    }

    LaunchedEffect(session.sessionId) {
        load()
    }

    BackHandler {
        onBack()
    }

    val data = result

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LecturerBackground)
    ) {
        LecturerHeader(
            title = "Điểm danh buổi học",
            subtitle = "$className • Tuần ${session.weekNumber}",
            onBack = onBack,
            onRefresh = { load() }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            when {
                isLoading -> LecturerLoading(modifier = Modifier.weight(1f))

                errorMessage.isNotBlank() -> {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                data == null -> {
                    Text(
                        text = "Không có dữ liệu điểm danh.",
                        color = Color.Gray
                    )
                }

                else -> {
                    AttendanceContent(
                        session = session,
                        data = data,
                        filter = filter,
                        onFilterChange = { filter = it },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun AttendanceContent(
    session: LecturerSessionItem,
    data: SessionAttendanceResult,
    filter: String,
    onFilterChange: (String) -> Unit,
    modifier: Modifier
) {
    val ended = data.windowState == "ended"
    val missedLabel = if (ended) "Vắng" else "Chưa điểm danh"

    val sessionState = when {
        data.status == "open" -> "Đang mở" to LecturerGreen
        data.status == "closed" -> "Đã đóng" to LecturerGray
        ended -> "Đã qua" to Color.Gray
        data.windowState == "upcoming" -> "Sắp tới" to LecturerAmber
        else -> "Chờ mở" to LecturerBlue
    }

    val filtered = data.students.filter { student ->
        when (filter) {
            "present" -> student.attendanceStatus == "present"
            "late" -> student.attendanceStatus == "late"
            "missed" -> student.attendanceStatus != "present" &&
                    student.attendanceStatus != "late"
            else -> true
        }
    }

    Column(modifier = modifier) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${lecturerTime(session.startAt, "dd/MM/yyyy")} • " +
                                "${lecturerTime(session.startAt, "HH:mm")} – " +
                                lecturerTime(session.endAt, "HH:mm"),
                        color = Color(0xFF26354A),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )

                    LecturerBadge(
                        label = sessionState.first,
                        color = sessionState.second
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CountTile("Có mặt", data.present, LecturerGreen, Modifier.weight(1f))
                    CountTile("Đi trễ", data.late, LecturerAmber, Modifier.weight(1f))
                    CountTile(
                        missedLabel,
                        data.absent,
                        if (ended) LecturerRed else LecturerGray,
                        Modifier.weight(1f)
                    )
                }

                Text(
                    text = "${data.total} sinh viên trong lớp",
                    color = Color.Gray,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "all" to "Tất cả",
                "present" to "Có mặt",
                "late" to "Đi trễ",
                "missed" to missedLabel
            ).forEach { (key, label) ->
                FilterChip(
                    selected = filter == key,
                    onClick = { onFilterChange(key) },
                    label = { Text(label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (filtered.isEmpty()) {
            Text(
                text = "Không có sinh viên nào thuộc nhóm này.",
                color = Color.Gray
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.studentUid }) { student ->
                    AttendanceStudentCard(student, missedLabel, ended)
                }
            }
        }
    }
}

@Composable
private fun AttendanceStudentCard(
    student: AttendanceStudentItem,
    missedLabel: String,
    ended: Boolean
) {
    val (label, color) = when (student.attendanceStatus) {
        "present" -> "Có mặt" to LecturerGreen
        "late" -> "Đi trễ" to LecturerAmber
        else -> missedLabel to (if (ended) LecturerRed else LecturerGray)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (student.hasProfile) {
                        student.fullName.ifBlank { "Chưa có họ tên" }
                    } else {
                        "Chưa có hồ sơ tài khoản"
                    },
                    color = Color(0xFF26354A),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )

                LecturerBadge(label = label, color = color)
            }

            Text(
                text = if (student.hasProfile) {
                    "MSSV: ${student.studentId.ifBlank { "--" }}"
                } else {
                    "Mã: ${student.studentUid}"
                },
                color = LecturerBlue,
                fontSize = 12.sp
            )

            if (student.checkedInAt != null) {
                val methodLabel = if (student.method == "face") " • Khuôn mặt" else ""

                Text(
                    text = "Điểm danh lúc ${lecturerTime(student.checkedInAt, "HH:mm dd/MM/yyyy")}$methodLabel",
                    color = LecturerGreen,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
fun ClassStatsContent(
    token: String,
    classId: String,
    refreshKey: Int,
    modifier: Modifier = Modifier
) {
    var stats by remember { mutableStateOf<ClassStatsResult?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf("") }

    LaunchedEffect(classId, refreshKey) {
        isLoading = true
        errorMessage = ""

        ApiClient.getClassStats(token, classId) { success, message, data ->
            isLoading = false

            if (success && data != null) {
                stats = data
            } else {
                errorMessage = message
            }
        }
    }

    val current = stats

    when {
        isLoading -> LecturerLoading(modifier = modifier)

        errorMessage.isNotBlank() -> {
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error
            )
        }

        current == null || current.totalSessions == 0 -> {
            Text(
                text = "Chưa có buổi học nào đã diễn ra để thống kê.",
                color = Color.Gray
            )
        }

        else -> {
            LazyColumn(
                modifier = modifier,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    StatsOverallCard(current)
                }

                item {
                    SectionTitle("Sinh viên (thấp đến cao)")
                }

                items(current.students, key = { "student-${it.studentUid}" }) { student ->
                    StatsStudentCard(student)
                }

                item {
                    SectionTitle("Theo từng buổi học")
                }

                items(current.sessions, key = { "session-${it.sessionId}" }) { item ->
                    StatsSessionCard(item)
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        color = Color(0xFF26354A),
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        modifier = Modifier.padding(top = 6.dp)
    )
}

@Composable
private fun StatsOverallCard(stats: ClassStatsResult) {
    val color = lecturerRateColor(stats.averageRate)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Chuyên cần của cả lớp",
                color = Color.Gray,
                fontSize = 13.sp
            )

            Text(
                text = "${(stats.averageRate * 100).roundToInt()}%",
                color = color,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold
            )

            RateBar(rate = stats.averageRate, color = color)

            Text(
                text = "${stats.totalStudents} sinh viên • ${stats.totalSessions} buổi đã diễn ra",
                color = Color.Gray,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun StatsStudentCard(student: StatsStudentItem) {
    val color = lecturerRateColor(student.rate)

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
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                ) {
                    Text(
                        text = if (student.hasProfile) {
                            student.fullName.ifBlank { "Chưa có họ tên" }
                        } else {
                            "Chưa có hồ sơ tài khoản"
                        },
                        color = Color(0xFF26354A),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )

                    Text(
                        text = if (student.hasProfile) {
                            "MSSV: ${student.studentId.ifBlank { "--" }}"
                        } else {
                            "Mã: ${student.studentUid}"
                        },
                        color = LecturerBlue,
                        fontSize = 12.sp
                    )
                }

                Text(
                    text = "${(student.rate * 100).roundToInt()}%",
                    color = color,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }

            RateBar(rate = student.rate, color = color)

            Text(
                text = "Có mặt ${student.present} • Đi trễ ${student.late} • Vắng ${student.absent}",
                color = Color.Gray,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun StatsSessionCard(item: StatsSessionItem) {
    val color = lecturerRateColor(item.rate)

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
                    text = "Tuần ${item.weekNumber} • ${lecturerTime(item.startAt, "dd/MM/yyyy")}",
                    color = Color(0xFF26354A),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )

                Text(
                    text = "${(item.rate * 100).roundToInt()}%",
                    color = color,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }

            RateBar(rate = item.rate, color = color)

            Text(
                text = "Có mặt ${item.present} • Đi trễ ${item.late} • Vắng ${item.absent}",
                color = Color.Gray,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun CountTile(
    label: String,
    value: Int,
    color: Color,
    modifier: Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.1f))
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value.toString(),
            color = color,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = label,
            color = color,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun RateBar(rate: Double, color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFFE2E8F0))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(rate.toFloat().coerceIn(0f, 1f))
                .height(8.dp)
                .background(color)
        )
    }
}