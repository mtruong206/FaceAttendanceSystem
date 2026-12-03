package com.example.campusfaceattendance

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.campusfaceattendance.auth.AuthViewModel
import com.example.campusfaceattendance.auth.ChangePasswordScreen
import com.example.campusfaceattendance.auth.LoginScreen
import com.example.campusfaceattendance.auth.UserProfile
import com.example.campusfaceattendance.ui.account.AccountManagementScreen
import com.example.campusfaceattendance.ui.attendance.AttendanceManagementScreen
import com.example.campusfaceattendance.ui.classroom.AdminClassesScreen
import com.example.campusfaceattendance.ui.diemdanh.DashboardScreen
import com.example.campusfaceattendance.ui.lecturer.LecturerClassesScreen
import com.example.campusfaceattendance.ui.registration.RegistrationCodeListScreen
import com.example.campusfaceattendance.ui.registration.RegistrationCodeScreen
import com.example.campusfaceattendance.ui.course.CourseManagementScreen
import com.example.campusfaceattendance.ui.student.StudentCheckInScreen
import com.example.campusfaceattendance.ui.student.StudentHistoryScreen
import com.example.campusfaceattendance.ui.student.StudentScheduleScreen
import com.example.campusfaceattendance.ui.student.StudentStatsScreen
import com.example.campusfaceattendance.ui.student.FaceEnrollScreen
import com.example.campusfaceattendance.ui.incident.IncidentReportScreen
import com.example.campusfaceattendance.ui.incident.IncidentListScreen
import com.example.campusfaceattendance.ui.incident.AdminIncidentsScreen

private val Background = Color(0xFFF4F6FB)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )

        window.setSoftInputMode(
            android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        )

        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Color(0xFF2563EB),
                    background = Background
                )
            ) {
                val authViewModel: AuthViewModel = viewModel()

                var currentProfile by remember {
                    mutableStateOf<UserProfile?>(null)
                }

                var currentToken by remember {
                    mutableStateOf<String?>(null)
                }

                var currentScreen by remember {
                    mutableStateOf("dashboard")
                }

                var lecturerTab by remember {
                    mutableStateOf(0)
                }

                fun signOut() {
                    authViewModel.logout()
                    currentProfile = null
                    currentToken = null
                    currentScreen = "dashboard"
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Background
                ) {
                    when {
                        currentProfile == null -> {
                            LoginScreen(
                                authViewModel = authViewModel,
                                onLoginSuccess = { profile, token ->
                                    currentProfile = profile
                                    currentToken = token
                                    currentScreen = "dashboard"
                                }
                            )
                        }

                        currentProfile!!.mustChangePassword && currentToken != null -> {
                            ChangePasswordScreen(
                                token = currentToken!!,
                                isForced = true,
                                onCancel = { signOut() },
                                onPasswordChanged = { signOut() }
                            )
                        }

                        currentScreen == "changePassword" && currentToken != null -> {
                            ChangePasswordScreen(
                                token = currentToken!!,
                                isForced = false,
                                onCancel = { currentScreen = "dashboard" },
                                onPasswordChanged = { signOut() }
                            )
                        }

                        currentScreen == "lecturerClasses" && currentToken != null -> {
                            LecturerClassesScreen(
                                token = currentToken!!,
                                initialTab = lecturerTab,
                                onBack = { currentScreen = "dashboard" }
                            )
                        }

                        currentScreen == "studentSchedule" && currentToken != null -> {
                            StudentScheduleScreen(
                                token = currentToken!!,
                                onBack = { currentScreen = "dashboard" }
                            )
                        }

                        currentScreen == "studentHistory" && currentToken != null -> {
                            StudentHistoryScreen(
                                token = currentToken!!,
                                onBack = { currentScreen = "dashboard" }
                            )
                        }

                        currentScreen == "studentStats" && currentToken != null -> {
                            StudentStatsScreen(
                                token = currentToken!!,
                                onBack = { currentScreen = "dashboard" }
                            )
                        }

                        currentScreen == "faceEnroll" && currentToken != null -> {
                            FaceEnrollScreen(
                                token = currentToken!!,
                                onBack = { currentScreen = "dashboard" }
                            )
                        }

                        currentScreen == "studentCheckIn" && currentToken != null -> {
                            StudentCheckInScreen(
                                token = currentToken!!,
                                onBack = { currentScreen = "dashboard" }
                            )
                        }

                        currentScreen == "incidentReport" && currentToken != null -> {
                            IncidentReportScreen(
                                token = currentToken!!,
                                onBack = { currentScreen = "dashboard" },
                                onViewReports = { currentScreen = "incidentList" }
                            )
                        }

                        currentScreen == "incidentList" && currentToken != null -> {
                            IncidentListScreen(
                                token = currentToken!!,
                                onBack = { currentScreen = "dashboard" }
                            )
                        }

                        currentScreen == "adminIncidents" && currentToken != null -> {
                            AdminIncidentsScreen(
                                token = currentToken!!,
                                onBack = { currentScreen = "dashboard" }
                            )
                        }
                        currentScreen == "registrationList" && currentToken != null -> {
                            RegistrationCodeListScreen(
                                token = currentToken!!,
                                onBack = { currentScreen = "dashboard" }
                            )
                        }

                        currentScreen == "registration" && currentToken != null -> {
                            RegistrationCodeScreen(
                                token = currentToken!!,
                                onBack = { currentScreen = "dashboard" }
                            )
                        }

                        currentScreen == "accounts" && currentToken != null -> {
                            AccountManagementScreen(
                                token = currentToken!!,
                                onBack = { currentScreen = "dashboard" }
                            )
                        }

                        currentScreen == "courses" -> {
                            CourseManagementScreen(
                                onBack = { currentScreen = "dashboard" }
                            )
                        }

                        currentScreen == "classes" && currentToken != null -> {
                            AdminClassesScreen(
                                token = currentToken!!,
                                onBack = { currentScreen = "dashboard" }
                            )
                        }

                        currentScreen == "attendance" -> {
                            AttendanceManagementScreen(
                                onBack = { currentScreen = "dashboard" }
                            )
                        }

                        else -> {
                            DashboardScreen(
                                profile = currentProfile!!,
                                onLogout = { signOut() },
                                onFeatureClick = { feature ->
                                    when (feature) {
                                        "Cấp mã đăng ký" -> currentScreen = "registration"
                                        "Quản lý mã đăng ký" -> currentScreen = "registrationList"
                                        "Quản lý tài khoản" -> currentScreen = "accounts"
                                        "Quản lý môn học" -> currentScreen = "courses"
                                        "Quản lý lớp học" -> currentScreen = "classes"
                                        "Quản lý điểm danh" -> currentScreen = "attendance"
                                        "Quản lý báo cáo sự cố" -> currentScreen = "adminIncidents"
                                        "Lịch học của tôi" -> currentScreen = "studentSchedule"
                                        "Lịch sử điểm danh" -> currentScreen = "studentHistory"
                                        "Điểm danh" -> currentScreen = "studentCheckIn"
                                        "Đăng ký khuôn mặt" -> currentScreen = "faceEnroll"
                                        "Thống kê chuyên cần" -> {
                                            if (currentProfile?.role == "student") {
                                                currentScreen = "studentStats"
                                            } else {
                                                lecturerTab = 2
                                                currentScreen = "lecturerClasses"
                                            }
                                        }
                                        "Báo cáo sự cố" -> currentScreen = "incidentReport"
                                        "Đổi mật khẩu" -> currentScreen = "changePassword"
                                        "Lớp học phụ trách" -> {
                                            lecturerTab = 0
                                            currentScreen = "lecturerClasses"
                                        }
                                        "Tạo phiên điểm danh" -> {
                                            lecturerTab = 0
                                            currentScreen = "lecturerClasses"
                                        }
                                        "Danh sách sinh viên" -> {
                                            lecturerTab = 1
                                            currentScreen = "lecturerClasses"
                                        }
                                        else -> currentScreen = "dashboard"
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}