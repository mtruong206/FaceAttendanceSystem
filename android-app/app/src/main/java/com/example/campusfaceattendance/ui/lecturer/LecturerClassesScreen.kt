package com.example.campusfaceattendance.ui.lecturer

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campusfaceattendance.network.ApiClient
import com.example.campusfaceattendance.network.LecturerClassItem
import com.example.campusfaceattendance.network.LecturerSessionItem
import com.example.campusfaceattendance.network.LecturerStudentItem

@Composable
fun LecturerClassesScreen(
    token: String,
    initialTab: Int,
    onBack: () -> Unit
) {
    var selectedClass by remember { mutableStateOf<LecturerClassItem?>(null) }
    var classes by remember { mutableStateOf<List<LecturerClassItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf("") }

    fun loadClasses() {
        isLoading = true
        errorMessage = ""

        ApiClient.getLecturerClasses(token) { success, message, data ->
            isLoading = false

            if (success) {
                classes = data
            } else {
                errorMessage = message
            }
        }
    }

    LaunchedEffect(token) {
        loadClasses()
    }

    BackHandler(enabled = selectedClass != null) {
        selectedClass = null
    }

    val current = selectedClass

    if (current != null) {
        ClassDetailScreen(
            token = token,
            classItem = current,
            initialTab = initialTab,
            onBack = { selectedClass = null }
        )
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(LecturerBackground)
        ) {
            LecturerHeader(
                title = "Lớp học phụ trách",
                subtitle = "Chọn lớp để xem buổi học, sinh viên và thống kê",
                onBack = onBack,
                onRefresh = { loadClasses() }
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

                    classes.isEmpty() -> {
                        Text(
                            text = "Bạn chưa được phân công lớp học nào.",
                            color = Color.Gray
                        )
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(classes, key = { it.classId }) { classItem ->
                                ClassCard(
                                    classItem = classItem,
                                    onClick = { selectedClass = classItem }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClassDetailScreen(
    token: String,
    classItem: LecturerClassItem,
    initialTab: Int,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    var tab by remember { mutableStateOf(initialTab) }
    var sessions by remember { mutableStateOf<List<LecturerSessionItem>>(emptyList()) }
    var students by remember { mutableStateOf<List<LecturerStudentItem>>(emptyList()) }
    var isLoadingSessions by remember { mutableStateOf(true) }
    var isLoadingStudents by remember { mutableStateOf(true) }
    var sessionsError by remember { mutableStateOf("") }
    var studentsError by remember { mutableStateOf("") }
    var busySessionId by remember { mutableStateOf<String?>(null) }
    var pendingSessionId by remember { mutableStateOf<String?>(null) }
    var selectedSession by remember { mutableStateOf<LecturerSessionItem?>(null) }
    var refreshKey by remember { mutableStateOf(0) }
    var notice by remember { mutableStateOf("") }

    val listState = rememberLazyListState()

    fun loadSessions() {
        isLoadingSessions = true
        sessionsError = ""

        ApiClient.getClassSessions(token, classItem.classId) { success, message, data ->
            isLoadingSessions = false

            if (success) {
                sessions = data
            } else {
                sessionsError = message
            }
        }
    }

    fun loadStudents() {
        isLoadingStudents = true
        studentsError = ""

        ApiClient.getClassStudents(token, classItem.classId) { success, message, data ->
            isLoadingStudents = false

            if (success) {
                students = data
            } else {
                studentsError = message
            }
        }
    }

    fun startOpen(sessionId: String) {
        busySessionId = sessionId

        LocationHelper.getCurrentLocation(context) { location, locationMessage ->
            if (location == null) {
                busySessionId = null
                notice = locationMessage
                return@getCurrentLocation
            }

            val accuracy = if (location.hasAccuracy()) {
                location.accuracy.toDouble()
            } else {
                100000.0
            }

            ApiClient.openAttendance(
                token = token,
                sessionId = sessionId,
                latitude = location.latitude,
                longitude = location.longitude,
                accuracyMeters = accuracy
            ) { success, result ->
                busySessionId = null
                notice = result

                if (success) {
                    loadSessions()
                    refreshKey += 1
                }
            }
        }
    }

    fun startClose(sessionId: String) {
        busySessionId = sessionId

        ApiClient.closeAttendance(token, sessionId) { success, result ->
            busySessionId = null
            notice = result

            if (success) {
                loadSessions()
                refreshKey += 1
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val sessionId = pendingSessionId
        pendingSessionId = null

        val fineGranted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true

        if (fineGranted && sessionId != null) {
            startOpen(sessionId)
        } else {
            notice = "Cần cấp quyền Vị trí chính xác để mở điểm danh. Nếu hộp thoại xin quyền không hiện, hãy vào Cài đặt > Ứng dụng > ứng dụng này > Quyền > Vị trí, chọn Cho phép và bật Dùng vị trí chính xác."
        }
    }

    LaunchedEffect(classItem.classId) {
        loadSessions()
        loadStudents()
    }

    LaunchedEffect(sessions.isNotEmpty()) {
        val index = sessions.indexOfFirst { it.windowState != "ended" }

        if (index > 0) {
            listState.scrollToItem(index)
        }
    }

    val viewing = selectedSession

    if (viewing != null) {
        SessionAttendanceScreen(
            token = token,
            session = viewing,
            className = classItem.className,
            onBack = { selectedSession = null }
        )
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(LecturerBackground)
        ) {
            LecturerHeader(
                title = classItem.className,
                subtitle = listOf(classItem.courseName, classItem.semester)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                    .ifBlank { classItem.classId },
                onBack = onBack,
                onRefresh = {
                    loadSessions()
                    loadStudents()
                    refreshKey += 1
                }
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(modifier = Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = tab == 0,
                        onClick = { tab = 0 },
                        label = { Text("Buổi học") }
                    )

                    FilterChip(
                        selected = tab == 1,
                        onClick = { tab = 1 },
                        label = { Text("Sinh viên (${students.size})") }
                    )

                    FilterChip(
                        selected = tab == 2,
                        onClick = { tab = 2 },
                        label = { Text("Thống kê") }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                when (tab) {
                    0 -> {
                        when {
                            isLoadingSessions -> LecturerLoading(modifier = Modifier.weight(1f))

                            sessionsError.isNotBlank() -> {
                                Text(
                                    text = sessionsError,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            sessions.isEmpty() -> {
                                Text(
                                    text = "Lớp này chưa có buổi học nào.",
                                    color = Color.Gray
                                )
                            }

                            else -> {
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(sessions, key = { it.sessionId }) { session ->
                                        SessionCard(
                                            session = session,
                                            isBusy = busySessionId == session.sessionId,
                                            anyBusy = busySessionId != null,
                                            onOpen = {
                                                if (LocationHelper.hasPermission(context)) {
                                                    startOpen(session.sessionId)
                                                } else {
                                                    pendingSessionId = session.sessionId
                                                    permissionLauncher.launch(
                                                        arrayOf(
                                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                                        )
                                                    )
                                                }
                                            },
                                            onClose = { startClose(session.sessionId) },
                                            onViewAttendance = { selectedSession = session }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        when {
                            isLoadingStudents -> LecturerLoading(modifier = Modifier.weight(1f))

                            studentsError.isNotBlank() -> {
                                Text(
                                    text = studentsError,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            students.isEmpty() -> {
                                Text(
                                    text = "Lớp này chưa có sinh viên nào.",
                                    color = Color.Gray
                                )
                            }

                            else -> {
                                LazyColumn(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(students, key = { it.studentUid }) { student ->
                                        StudentCard(student)
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        ClassStatsContent(
                            token = token,
                            classId = classItem.classId,
                            refreshKey = refreshKey,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    if (notice.isNotBlank()) {
        AlertDialog(
            onDismissRequest = { notice = "" },
            title = {
                Text("Thông báo")
            },
            text = {
                Text(notice)
            },
            confirmButton = {
                TextButton(onClick = { notice = "" }) {
                    Text("Đóng")
                }
            }
        )
    }
}

@Composable
private fun ClassCard(
    classItem: LecturerClassItem,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = classItem.className,
                color = Color(0xFF26354A),
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )

            Text(
                text = listOf(classItem.classId, classItem.courseName)
                    .filter { it.isNotBlank() }
                    .joinToString(" • "),
                color = Color.Gray,
                fontSize = 13.sp
            )

            Text(
                text = "Học kỳ ${classItem.semester} • ${classItem.studentCount} sinh viên",
                color = LecturerBlue,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun SessionCard(
    session: LecturerSessionItem,
    isBusy: Boolean,
    anyBusy: Boolean,
    onOpen: () -> Unit,
    onClose: () -> Unit,
    onViewAttendance: () -> Unit
) {
    val (statusLabel, statusColor) = when (session.status) {
        "open" -> "Đang mở" to LecturerGreen
        "closed" -> "Đã đóng" to LecturerGray
        else -> when (session.windowState) {
            "active" -> "Sẵn sàng mở" to LecturerBlue
            "upcoming" -> "Sắp tới" to LecturerAmber
            else -> "Đã qua" to Color.Gray
        }
    }

    val canViewAttendance = session.status != "scheduled" ||
            session.windowState != "upcoming"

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
                    text = "Tuần ${session.weekNumber} • Phòng ${session.room}",
                    color = Color(0xFF26354A),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )

                LecturerBadge(label = statusLabel, color = statusColor)
            }

            Text(
                text = "${lecturerTime(session.startAt, "dd/MM/yyyy")} • " +
                        "${lecturerTime(session.startAt, "HH:mm")} – " +
                        lecturerTime(session.endAt, "HH:mm"),
                fontSize = 13.sp
            )

            Text(
                text = "Điểm danh: ${lecturerTime(session.checkInOpensAt, "HH:mm")} – " +
                        "${lecturerTime(session.checkInClosesAt, "HH:mm")} • " +
                        "Tính trễ sau ${lecturerTime(session.lateAfter, "HH:mm")}",
                color = Color.Gray,
                fontSize = 12.sp
            )

            when {
                session.status == "open" -> {
                    Button(
                        onClick = onClose,
                        enabled = !anyBusy,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LecturerRed
                        )
                    ) {
                        Text(if (isBusy) "Đang xử lý..." else "Đóng điểm danh")
                    }
                }

                session.status == "closed" -> {
                    Text(
                        text = "Điểm danh đã được đóng.",
                        color = Color.Gray,
                        fontSize = 13.sp
                    )
                }

                session.windowState == "active" -> {
                    Button(
                        onClick = onOpen,
                        enabled = !anyBusy,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LecturerBlue
                        )
                    ) {
                        Text(if (isBusy) "Đang xử lý..." else "Mở điểm danh")
                    }
                }

                session.windowState == "upcoming" -> {
                    Text(
                        text = "Chưa đến giờ điểm danh.",
                        color = Color.Gray,
                        fontSize = 13.sp
                    )
                }

                else -> {
                    Text(
                        text = "Đã qua giờ điểm danh.",
                        color = Color.Gray,
                        fontSize = 13.sp
                    )
                }
            }

            if (canViewAttendance) {
                OutlinedButton(
                    onClick = onViewAttendance,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Xem điểm danh")
                }
            }
        }
    }
}

@Composable
private fun StudentCard(student: LecturerStudentItem) {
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

            if (student.hasProfile) {
                Text(
                    text = student.email.ifBlank { "--" },
                    color = Color.Gray,
                    fontSize = 12.sp
                )

                Text(
                    text = "MSSV: ${student.studentId.ifBlank { "--" }}",
                    color = LecturerBlue,
                    fontSize = 12.sp
                )
            } else {
                Text(
                    text = "Mã: ${student.studentUid}",
                    color = Color.Gray,
                    fontSize = 12.sp
                )
            }
        }
    }
}