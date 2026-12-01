package com.example.campusfaceattendance.ui.student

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
import com.example.campusfaceattendance.network.StudentSessionItem

private data class ClassStats(
    val className: String,
    val total: Int,
    val present: Int,
    val late: Int
) {
    val missed: Int get() = total - present - late

    val rate: Float
        get() = if (total == 0) 0f else (present + late).toFloat() / total
}

private fun rateColor(rate: Float): Color {
    return when {
        rate >= 0.8f -> StudentGreen
        rate >= 0.6f -> StudentAmber
        else -> StudentRed
    }
}

@Composable
fun StudentStatsScreen(
    token: String,
    onBack: () -> Unit
) {
    var sessions by remember { mutableStateOf<List<StudentSessionItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf("") }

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

    val past = sessions.filter { it.windowState == "ended" }

    val classStats = past
        .groupBy { it.classId }
        .map { (_, items) ->
            ClassStats(
                className = items.first().className,
                total = items.size,
                present = items.count { it.attendanceStatus == "present" },
                late = items.count { it.attendanceStatus == "late" }
            )
        }
        .sortedBy { it.className }

    val overall = ClassStats(
        className = "Tổng hợp",
        total = past.size,
        present = past.count { it.attendanceStatus == "present" },
        late = past.count { it.attendanceStatus == "late" }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudentBackground)
    ) {
        StudentHeader(
            title = "Thống kê chuyên cần",
            subtitle = "Tính trên các buổi học đã diễn ra",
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
                isLoading -> StudentLoading(modifier = Modifier.weight(1f))

                errorMessage.isNotBlank() -> {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                past.isEmpty() -> {
                    Text(
                        text = "Chưa có buổi học nào đã diễn ra để thống kê.",
                        color = Color.Gray
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            OverallCard(overall)
                        }

                        item {
                            Text(
                                text = "Theo từng lớp",
                                color = Color(0xFF26354A),
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }

                        items(classStats, key = { it.className }) { stats ->
                            ClassStatsCard(stats)
                        }

                        item {
                            Text(
                                text = "Mốc 80% chỉ mang tính tham khảo, quy định chính thức theo nhà trường.",
                                color = Color.Gray,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverallCard(stats: ClassStats) {
    val color = rateColor(stats.rate)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Tỷ lệ chuyên cần",
                color = Color.Gray,
                fontSize = 13.sp
            )

            Text(
                text = "${(stats.rate * 100).toInt()}%",
                color = color,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold
            )

            RateBar(fraction = stats.rate, color = color)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CountTile("Có mặt", stats.present, StudentGreen, Modifier.weight(1f))
                CountTile("Đi trễ", stats.late, StudentAmber, Modifier.weight(1f))
                CountTile("Vắng", stats.missed, StudentRed, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ClassStatsCard(stats: ClassStats) {
    val color = rateColor(stats.rate)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stats.className,
                    color = Color(0xFF26354A),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )

                Text(
                    text = "${(stats.rate * 100).toInt()}%",
                    color = color,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }

            RateBar(fraction = stats.rate, color = color)

            Text(
                text = "Có mặt ${stats.present} • Đi trễ ${stats.late} • Vắng ${stats.missed} • Tổng ${stats.total} buổi",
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
private fun RateBar(fraction: Float, color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFFE2E8F0))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(8.dp)
                .background(color)
        )
    }
}