package com.example.campusfaceattendance.ui.attendance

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import com.example.campusfaceattendance.ui.theme.AppCard
import com.example.campusfaceattendance.ui.theme.AppColors
import com.example.campusfaceattendance.ui.theme.AppSearchField
import com.example.campusfaceattendance.ui.theme.AttendanceBadge
import com.example.campusfaceattendance.ui.theme.FilterChipsRow
import com.example.campusfaceattendance.ui.theme.ScreenHeader
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private data class RecordItem(
    val id: String,
    val studentUid: String,
    val classId: String,
    val sessionId: String,
    val status: String,
    val method: String,
    val verified: Boolean,
    val checkedInAt: Long
)

private fun statusLabel(status: String): String {
    return when (status) {
        "present" -> "Có mặt"
        "late" -> "Muộn"
        "absent" -> "Vắng"
        else -> status
    }
}

private fun formatTime(millis: Long): String {
    if (millis == 0L) return "Chưa có thời gian"
    val formatter = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    formatter.timeZone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
    return formatter.format(Date(millis))
}

@Composable
fun AttendanceManagementScreen(
    onBack: () -> Unit
) {
    var records by remember { mutableStateOf(emptyList<RecordItem>()) }
    var searchText by remember { mutableStateOf("") }
    var selectedStatus by remember { mutableStateOf("all") }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        val registration = FirebaseFirestore.getInstance()
            .collection("attendance_records")
            .orderBy("checkedInAt", Query.Direction.DESCENDING)
            .limit(200)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    errorMessage = error.message ?: "Không thể tải dữ liệu điểm danh"
                    isLoading = false
                    return@addSnapshotListener
                }

                records = snapshot?.documents?.map { doc ->
                    RecordItem(
                        id = doc.id,
                        studentUid = doc.getString("studentUid") ?: "",
                        classId = doc.getString("classId") ?: "",
                        sessionId = doc.getString("sessionId") ?: "",
                        status = doc.getString("status") ?: "",
                        method = doc.getString("method") ?: "",
                        verified = doc.getBoolean("verified") ?: false,
                        checkedInAt = doc.getTimestamp("checkedInAt")?.toDate()?.time ?: 0L
                    )
                } ?: emptyList()

                errorMessage = ""
                isLoading = false
            }

        onDispose { registration.remove() }
    }

    val statusOptions = listOf("all" to "Tất cả") +
            records.map { it.status }.distinct().sorted().map { it to statusLabel(it) }

    val filteredRecords = records.filter { item ->
        val matchStatus = selectedStatus == "all" || item.status == selectedStatus
        val matchSearch = item.studentUid.contains(searchText, ignoreCase = true) ||
                item.classId.contains(searchText, ignoreCase = true) ||
                item.sessionId.contains(searchText, ignoreCase = true)
        matchStatus && matchSearch
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
    ) {
        ScreenHeader(
            title = "Quản lý điểm danh",
            subtitle = "${records.size} lượt điểm danh gần nhất",
            onBack = onBack
        )

        Spacer(modifier = Modifier.height(16.dp))

        AppSearchField(
            value = searchText,
            onValueChange = { searchText = it },
            placeholder = "Tìm theo sinh viên, lớp hoặc buổi học",
            modifier = Modifier.padding(horizontal = 20.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        FilterChipsRow(
            options = statusOptions,
            selected = selectedStatus,
            onSelect = { selectedStatus = it }
        )

        Spacer(modifier = Modifier.height(16.dp))

        when {
            isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = AppColors.Primary)
                }
            }

            errorMessage.isNotEmpty() -> {
                Text(
                    text = errorMessage,
                    color = AppColors.Danger,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        bottom = 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SummaryCard(
                            present = records.count { it.status == "present" },
                            late = records.count { it.status == "late" },
                            absent = records.count { it.status == "absent" }
                        )
                    }

                    if (filteredRecords.isEmpty()) {
                        item {
                            Text(
                                text = "Không có lượt điểm danh nào",
                                color = AppColors.TextSecondary
                            )
                        }
                    }

                    items(filteredRecords, key = { it.id }) { item ->
                        RecordCard(item)
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(
    present: Int,
    late: Int,
    absent: Int
) {
    AppCard {
        Text(
            text = "Tổng quan điểm danh",
            color = AppColors.TextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            StatColumn(present, "Có mặt", AppColors.Success)
            StatColumn(late, "Muộn", AppColors.Warning)
            StatColumn(absent, "Vắng", AppColors.Danger)
        }
    }
}

@Composable
private fun StatColumn(
    value: Int,
    label: String,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value.toString(),
            color = color,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = label,
            color = AppColors.TextSecondary,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun RecordCard(item: RecordItem) {
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(AppColors.PrimaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = item.studentUid.take(2).uppercase(),
                    color = AppColors.Primary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.studentUid,
                    color = AppColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = "${item.classId} · ${item.sessionId}",
                    color = AppColors.TextSecondary,
                    fontSize = 12.sp
                )

                Text(
                    text = formatTime(item.checkedInAt),
                    color = AppColors.TextSecondary,
                    fontSize = 12.sp
                )

                Text(
                    text = "${item.method} · " +
                            if (item.verified) "Đã xác thực" else "Chưa xác thực",
                    color = AppColors.TextSecondary,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            AttendanceBadge(item.status)
        }
    }
}