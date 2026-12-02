package com.example.campusfaceattendance.ui.student

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageCapture
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.campusfaceattendance.network.ApiClient
import com.example.campusfaceattendance.network.StudentSessionItem
import com.example.campusfaceattendance.ui.lecturer.LocationHelper

@Composable
fun StudentCheckInScreen(
    token: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    var sessions by remember { mutableStateOf<List<StudentSessionItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf("") }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var isBusy by remember { mutableStateOf(false) }
    var pendingSessionId by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf("") }
    var faceEnrolled by remember { mutableStateOf<Boolean?>(null) }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }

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

        ApiClient.getFaceStatus(token) { success, _, result ->
            if (success && result != null) {
                faceEnrolled = result.enrolled
            }
        }
    }

    fun startCheckIn(sessionId: String) {
        isBusy = true

        captureFaceImage(context, imageCapture) { encoded ->
            if (encoded == null) {
                isBusy = false
                notice = "Không chụp được ảnh khuôn mặt. Hãy thử lại."
                return@captureFaceImage
            }

            LocationHelper.getCurrentLocation(context) { location, locationMessage ->
                if (location == null) {
                    isBusy = false
                    notice = locationMessage
                    return@getCurrentLocation
                }

                val accuracy = if (location.hasAccuracy()) {
                    location.accuracy.toDouble()
                } else {
                    100000.0
                }

                ApiClient.checkIn(
                    token = token,
                    sessionId = sessionId,
                    latitude = location.latitude,
                    longitude = location.longitude,
                    accuracyMeters = accuracy,
                    faceImage = encoded
                ) { _, result ->
                    isBusy = false
                    notice = result
                    load()
                }
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted

        if (!granted) {
            notice = "Cần cấp quyền Máy ảnh để điểm danh bằng khuôn mặt. Nếu hộp thoại xin quyền không hiện, hãy vào Cài đặt > Ứng dụng > ứng dụng này > Quyền > Máy ảnh và chọn Cho phép."
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val sessionId = pendingSessionId
        pendingSessionId = null

        val fineGranted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true

        if (fineGranted && sessionId != null) {
            startCheckIn(sessionId)
        } else {
            notice = "Cần cấp quyền Vị trí chính xác để điểm danh. Nếu hộp thoại xin quyền không hiện, hãy vào Cài đặt > Ứng dụng > ứng dụng này > Quyền > Vị trí, chọn Cho phép và bật Dùng vị trí chính xác."
        }
    }

    LaunchedEffect(token) {
        load()
    }

    BackHandler {
        onBack()
    }

    val openSessions = sessions.filter { it.canCheckIn }

    val selected = openSessions.firstOrNull { it.sessionId == selectedId }
        ?: openSessions.firstOrNull()

    val nextSession = sessions.firstOrNull {
        it.windowState != "ended" && !it.canCheckIn && it.attendanceStatus == null
    }

    LaunchedEffect(selected?.sessionId, faceEnrolled) {
        if (selected != null && faceEnrolled == true && !hasCameraPermission) {
            cameraLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudentBackground)
    ) {
        StudentHeader(
            title = "Điểm danh",
            subtitle = "Điểm danh bằng khuôn mặt và vị trí khi giảng viên đã mở buổi học",
            onBack = onBack,
            onRefresh = { load() }
        )

        when {
            isLoading -> StudentLoading(modifier = Modifier.weight(1f))

            errorMessage.isNotBlank() -> {
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(16.dp)
                )
            }

            selected == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LocationFrame(active = false)

                    Text(
                        text = "Chưa có buổi học nào mở điểm danh",
                        color = Color(0xFF26354A),
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "Khi giảng viên mở điểm danh, buổi học sẽ hiện ở đây. Bấm nút làm mới ở góc phải trên để cập nhật.",
                        color = Color.Gray,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (nextSession != null) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Buổi học tiếp theo",
                                    color = Color.Gray,
                                    fontSize = 12.sp
                                )

                                Text(
                                    text = nextSession.className,
                                    color = Color(0xFF26354A),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )

                                Text(
                                    text = "${studentTime(nextSession.startAt, "dd/MM/yyyy")} • " +
                                            "${studentTime(nextSession.startAt, "HH:mm")} – " +
                                            "${studentTime(nextSession.endAt, "HH:mm")} • Phòng ${nextSession.room}",
                                    color = StudentBlue,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (openSessions.size > 1) {
                        openSessions.forEach { session ->
                            FilterChip(
                                selected = session.sessionId == selected.sessionId,
                                onClick = { selectedId = session.sessionId },
                                label = { Text("${session.className} • Tuần ${session.weekNumber}") }
                            )
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            StudentBadge(label = "Đang mở điểm danh", color = StudentGreen)

                            Text(
                                text = selected.className,
                                color = Color(0xFF26354A),
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )

                            Text(
                                text = "Tuần ${selected.weekNumber} • Phòng ${selected.room}",
                                color = StudentBlue,
                                fontSize = 13.sp
                            )

                            Text(
                                text = "Hạn điểm danh: ${studentTime(selected.checkInClosesAt, "HH:mm")} • " +
                                        "Tính trễ sau ${studentTime(selected.lateAfter, "HH:mm")}",
                                color = Color.Gray,
                                fontSize = 12.sp
                            )
                        }
                    }

                    if (faceEnrolled == true && hasCameraPermission) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(240.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE2E8F0))
                                    .border(3.dp, StudentBlue, CircleShape)
                            ) {
                                FaceCameraPreview(
                                    imageCapture = imageCapture,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    } else {
                        LocationFrame(active = faceEnrolled == true)
                    }

                    when (faceEnrolled) {
                        true -> {
                            Text(
                                text = "Nhìn thẳng vào camera rồi bấm điểm danh",
                                color = Color(0xFF26354A),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        false -> {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF7E6))
                            ) {
                                Text(
                                    text = "Bạn chưa đăng ký khuôn mặt. Hãy quay lại màn hình chính, chọn Đăng ký khuôn mặt trước khi điểm danh.",
                                    color = Color(0xFF7A4B00),
                                    fontSize = 14.sp,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }

                        null -> {
                            Text(
                                text = "Đang kiểm tra hồ sơ khuôn mặt. Nếu không thấy thay đổi, bấm nút làm mới ở góc phải trên.",
                                color = Color.Gray,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Để điểm danh thành công",
                                color = Color(0xFF26354A),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )

                            listOf(
                                "Bạn cần đang ở trong khuôn viên trường",
                                "Bật GPS và cho phép quyền Vị trí chính xác",
                                "Nhìn thẳng vào camera, chỉ một người trong khung hình",
                                "Ánh sáng đều, không đeo khẩu trang hoặc kính râm"
                            ).forEach { tip ->
                                Text(
                                    text = "• $tip",
                                    color = Color.Gray,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            if (!hasCameraPermission) {
                                cameraLauncher.launch(Manifest.permission.CAMERA)
                            } else if (LocationHelper.hasPermission(context)) {
                                startCheckIn(selected.sessionId)
                            } else {
                                pendingSessionId = selected.sessionId
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        enabled = !isBusy && faceEnrolled == true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StudentBlue)
                    ) {
                        Text(
                            text = if (isBusy) "Đang xử lý..." else "Chụp và điểm danh",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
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
private fun LocationFrame(active: Boolean) {
    val color = if (active) StudentBlue else Color(0xFFCBD5E1)

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(200.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.08f))
                .border(3.dp, color, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(84.dp)
            )
        }
    }
}