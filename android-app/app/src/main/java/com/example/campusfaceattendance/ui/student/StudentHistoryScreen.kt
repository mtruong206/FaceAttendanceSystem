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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campusfaceattendance.network.ApiClient
import com.example.campusfaceattendance.network.StudentSessionItem

@Composable
fun StudentHistoryScreen(
    token: String,
    onBack: () -> Unit
) {
    var sessions by remember { mutableStateOf<List<StudentSessionItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }

    fun load() {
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
        load()
    }

    BackHandler {
        onBack()
    }

    val past = sessions
        .filter { it.windowState == "ended" }
        .sortedByDescending { it.startAt ?: "" }

    val filtered = past.filter { session ->
        when (filter) {
            "present" -> session.attendanceStatus == "present"
            "late" -> session.attendanceStatus == "late"
            "missed" -> session.attendanceStatus != "present" &&
                    session.attendanceStatus != "late"
            else -> true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudentBackground)
    ) {
        StudentHeader(
            title = "Lịch sử điểm danh",
            subtitle = "Các buổi học đã diễn ra",
            onBack = onBack,
            onRefresh = { load() }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "all" to "Tất cả",
                    "present" to "Có mặt",
                    "late" to "Đi trễ",
                    "missed" to "Vắng"
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = filter == key,
                        onClick = { filter = key },
                        label = { Text(label) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            when {
                isLoading -> StudentLoading(modifier = Modifier.weight(1f))

                errorMessage.isNotBlank() -> {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                filtered.isEmpty() -> {
                    Text(
                        text = if (past.isEmpty()) {
                            "Chưa có buổi học nào đã diễn ra."
                        } else {
                            "Không có buổi học nào thuộc nhóm này."
                        },
                        color = Color.Gray
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filtered, key = { it.sessionId }) { session ->
                            HistoryCard(session)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryCard(session: StudentSessionItem) {
    val (statusLabel, statusColor) = studentStatus(session)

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

                StudentBadge(label = statusLabel, color = statusColor)
            }

            Text(
                text = "Tuần ${session.weekNumber} • Phòng ${session.room}",
                color = StudentBlue,
                fontSize = 13.sp
            )

            Text(
                text = "${studentTime(session.startAt, "dd/MM/yyyy")} • " +
                        "${studentTime(session.startAt, "HH:mm")} – " +
                        studentTime(session.endAt, "HH:mm"),
                fontSize = 13.sp
            )

            if (session.checkedInAt != null) {
                Text(
                    text = "Điểm danh lúc ${studentTime(session.checkedInAt, "HH:mm dd/MM/yyyy")}",
                    color = StudentGreen,
                    fontSize = 12.sp
                )
            }
        }
    }
}