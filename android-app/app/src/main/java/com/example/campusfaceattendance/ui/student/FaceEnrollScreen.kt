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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.campusfaceattendance.network.ApiClient
import com.example.campusfaceattendance.network.FaceStatusResult

private const val MIN_PHOTOS = 3
private const val MAX_PHOTOS = 5

@Composable
fun FaceEnrollScreen(
    token: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    var status by remember { mutableStateOf<FaceStatusResult?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf("") }
    var retaking by remember { mutableStateOf(false) }
    var photos by remember { mutableStateOf<List<String>>(emptyList()) }
    var isCapturing by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf("") }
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

    fun loadStatus() {
        isLoading = true
        errorMessage = ""

        ApiClient.getFaceStatus(token) { success, message, result ->
            isLoading = false

            if (success) {
                status = result
            } else {
                errorMessage = message
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted

        if (!granted) {
            notice = "Cần cấp quyền Máy ảnh để đăng ký khuôn mặt. Nếu hộp thoại xin quyền không hiện, hãy vào Cài đặt > Ứng dụng > ứng dụng này > Quyền > Máy ảnh và chọn Cho phép."
        }
    }

    LaunchedEffect(token) {
        loadStatus()
    }

    BackHandler {
        onBack()
    }

    val current = status
    val cameraMode = current != null && (!current.enrolled || retaking)

    LaunchedEffect(cameraMode) {
        if (cameraMode && !hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun takePhoto() {
        if (isCapturing || photos.size >= MAX_PHOTOS) return

        isCapturing = true

        captureFaceImage(context, imageCapture) { encoded ->
            isCapturing = false

            if (encoded != null) {
                photos = photos + encoded
            } else {
                notice = "Không chụp được ảnh. Hãy thử lại."
            }
        }
    }

    fun submitPhotos() {
        isSubmitting = true

        ApiClient.enrollFace(token, photos) { success, message ->
            isSubmitting = false
            notice = message

            if (success) {
                photos = emptyList()
                retaking = false
                loadStatus()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudentBackground)
    ) {
        StudentHeader(
            title = "Đăng ký khuôn mặt",
            subtitle = "Chụp 3 đến 5 ảnh để dùng cho điểm danh",
            onBack = onBack,
            onRefresh = { loadStatus() }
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

            cameraMode -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(280.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE2E8F0))
                            .border(3.dp, StudentBlue, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (hasCameraPermission) {
                            FaceCameraPreview(
                                imageCapture = imageCapture,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = "Chưa có quyền Máy ảnh",
                                color = Color.Gray,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Text(
                        text = "Đã chụp ${photos.size}/$MAX_PHOTOS ảnh (cần tối thiểu $MIN_PHOTOS)",
                        color = Color(0xFF26354A),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )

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
                                text = "Để nhận diện chính xác",
                                color = Color(0xFF26354A),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )

                            listOf(
                                "Nhìn thẳng vào camera, chỉ một người trong khung hình",
                                "Ánh sáng đều, không ngược sáng",
                                "Không đeo khẩu trang, kính râm",
                                "Mỗi ảnh xoay mặt nhẹ một chút để hệ thống nhận diện tốt hơn"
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
                        onClick = { takePhoto() },
                        enabled = hasCameraPermission && !isCapturing && !isSubmitting && photos.size < MAX_PHOTOS,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StudentBlue)
                    ) {
                        Text(
                            text = if (isCapturing) "Đang chụp..." else "Chụp ảnh",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = { submitPhotos() },
                        enabled = photos.size >= MIN_PHOTOS && !isSubmitting && !isCapturing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StudentGreen)
                    ) {
                        Text(
                            text = if (isSubmitting) "Đang xử lý..." else "Gửi đăng ký",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    OutlinedButton(
                        onClick = { photos = emptyList() },
                        enabled = photos.isNotEmpty() && !isSubmitting,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Chụp lại từ đầu")
                    }

                    if (current != null && current.enrolled) {
                        TextButton(
                            onClick = {
                                retaking = false
                                photos = emptyList()
                            },
                            enabled = !isSubmitting
                        ) {
                            Text("Hủy, giữ hồ sơ khuôn mặt hiện tại")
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
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StudentBadge(
                                label = "Đã đăng ký khuôn mặt",
                                color = StudentGreen
                            )

                            Text(
                                text = "Số ảnh đã dùng: ${current?.photoCount ?: 0}",
                                color = Color(0xFF26354A),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            )

                            Text(
                                text = "Hệ thống chỉ lưu dữ liệu đặc trưng, không lưu ảnh gốc của bạn.",
                                color = Color.Gray,
                                fontSize = 13.sp
                            )
                        }
                    }

                    Button(
                        onClick = { retaking = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StudentBlue)
                    ) {
                        Text(
                            text = "Đăng ký lại",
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