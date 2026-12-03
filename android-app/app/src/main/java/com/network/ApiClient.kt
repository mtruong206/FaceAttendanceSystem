package com.example.campusfaceattendance.network

import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.campusfaceattendance.BuildConfig
import com.example.campusfaceattendance.auth.UserProfile
import com.google.firebase.auth.FirebaseAuth
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL


data class RegistrationCodeItem(
    val codeId: String,
    val role: String,
    val fullName: String,
    val email: String,
    val studentId: String?,
    val lecturerId: String?,
    val status: String,
    val expiresAt: String?,
    val createdAt: String?
)

data class LecturerClassItem(
    val classId: String,
    val className: String,
    val courseId: String,
    val courseName: String,
    val semester: String,
    val studentCount: Int
)

data class LecturerStudentItem(
    val studentUid: String,
    val fullName: String,
    val email: String,
    val studentId: String,
    val hasProfile: Boolean
)

data class LecturerSessionItem(
    val sessionId: String,
    val weekNumber: Int,
    val room: String,
    val mode: String,
    val status: String,
    val startAt: String?,
    val endAt: String?,
    val checkInOpensAt: String?,
    val lateAfter: String?,
    val checkInClosesAt: String?,
    val windowState: String
)

data class StudentSessionItem(
    val sessionId: String,
    val classId: String,
    val className: String,
    val weekNumber: Int,
    val room: String,
    val mode: String,
    val status: String,
    val startAt: String?,
    val endAt: String?,
    val checkInOpensAt: String?,
    val lateAfter: String?,
    val checkInClosesAt: String?,
    val windowState: String,
    val attendanceStatus: String?,
    val checkedInAt: String?,
    val canCheckIn: Boolean
)

data class AttendanceStudentItem(
    val studentUid: String,
    val fullName: String,
    val email: String,
    val studentId: String,
    val hasProfile: Boolean,
    val attendanceStatus: String?,
    val checkedInAt: String?,
    val method: String?
)

data class SessionAttendanceResult(
    val sessionId: String,
    val status: String,
    val windowState: String,
    val total: Int,
    val present: Int,
    val late: Int,
    val absent: Int,
    val students: List<AttendanceStudentItem>
)

data class StatsStudentItem(
    val studentUid: String,
    val fullName: String,
    val email: String,
    val studentId: String,
    val hasProfile: Boolean,
    val present: Int,
    val late: Int,
    val absent: Int,
    val rate: Double
)

data class StatsSessionItem(
    val sessionId: String,
    val weekNumber: Int,
    val startAt: String?,
    val present: Int,
    val late: Int,
    val absent: Int,
    val rate: Double
)

data class ClassStatsResult(
    val totalSessions: Int,
    val totalStudents: Int,
    val averageRate: Double,
    val students: List<StatsStudentItem>,
    val sessions: List<StatsSessionItem>
)

data class ClassOptionCourse(
    val courseId: String,
    val courseName: String
)

data class ClassOptionLecturer(
    val uid: String,
    val lecturerId: String,
    val fullName: String,
    val isSample: Boolean
)

data class ClassOptionStudent(
    val uid: String,
    val studentId: String,
    val fullName: String,
    val email: String,
    val isSample: Boolean
)

data class ClassOptionCampus(
    val campusId: String,
    val name: String,
    val locationVerified: Boolean
)

data class ClassOptions(
    val courses: List<ClassOptionCourse>,
    val lecturers: List<ClassOptionLecturer>,
    val students: List<ClassOptionStudent>,
    val campuses: List<ClassOptionCampus>
)

data class AdminClassItem(
    val classId: String,
    val className: String,
    val courseId: String,
    val courseName: String,
    val lecturerId: String,
    val lecturerName: String,
    val semester: String,
    val isActive: Boolean,
    val studentCount: Int,
    val sessionCount: Int
)

data class CreateClassData(
    val classId: String,
    val className: String,
    val courseId: String,
    val lecturerId: String,
    val semester: String,
    val dayOfWeek: Int,
    val startTime: String,
    val endTime: String,
    val firstSessionDate: String,
    val totalWeeks: Int,
    val room: String,
    val mode: String,
    val campusId: String,
    val studentUids: List<String>
)

data class FaceStatusResult(
    val enrolled: Boolean,
    val status: String,
    val photoCount: Int
)

data class IncidentReportItem(
    val reportId: String,
    val incidentType: String,
    val incidentTypeLabel: String,
    val title: String,
    val description: String,
    val severity: String,
    val severityLabel: String,
    val status: String,
    val statusLabel: String,
    val classId: String?,
    val sessionId: String?,
    val occurredAt: String?,
    val createdAt: String?,
    val adminNote: String? = null,
    val handledByName: String? = null,
    val reporterName: String? = null,
    val reporterCode: String? = null,
    val reporterRole: String? = null
)

data class AdminIncidentList(
    val total: Int,
    val receivedCount: Int,
    val processingCount: Int,
    val resolvedCount: Int,
    val reports: List<IncidentReportItem>
)

object ApiClient {

    private const val TAG = "API_CLIENT"

    private val BASE_URL: String = BuildConfig.BASE_URL

    private val mainHandler = Handler(Looper.getMainLooper())

    private fun executeRequest(
        token: String,
        endpoint: String,
        method: String = "GET",
        body: JSONObject? = null,
        onResult: (Boolean, JSONObject?, String) -> Unit
    ) {
        val user = FirebaseAuth.getInstance().currentUser

        if (user == null) {
            sendRequest(token, endpoint, method, body, onResult)
            return
        }

        user.getIdToken(false)
            .addOnSuccessListener { result ->
                sendRequest(result.token ?: token, endpoint, method, body, onResult)
            }
            .addOnFailureListener {
                sendRequest(token, endpoint, method, body, onResult)
            }
    }

    private fun sendRequest(
        token: String,
        endpoint: String,
        method: String,
        body: JSONObject?,
        onResult: (Boolean, JSONObject?, String) -> Unit
    ) {
        Thread {
            var connection: HttpURLConnection? = null

            try {
                if (token.isBlank()) {
                    throw IllegalArgumentException(
                        "Firebase ID Token đang trống."
                    )
                }

                val url = URL("$BASE_URL$endpoint")

                connection = url.openConnection() as HttpURLConnection

                connection.requestMethod = method
                connection.connectTimeout = 15000
                connection.readTimeout = 40000
                connection.doInput = true

                connection.setRequestProperty(
                    "Authorization",
                    "Bearer $token"
                )

                connection.setRequestProperty(
                    "Accept",
                    "application/json"
                )

                if (body != null) {
                    connection.doOutput = true

                    connection.setRequestProperty(
                        "Content-Type",
                        "application/json; charset=UTF-8"
                    )

                    connection.outputStream.use { output ->
                        output.write(
                            body.toString().toByteArray(Charsets.UTF_8)
                        )
                    }
                }

                Log.d(TAG, "$method $endpoint")

                val responseCode = connection.responseCode

                val responseStream = if (responseCode in 200..299) {
                    connection.inputStream
                } else {
                    connection.errorStream
                }

                val responseBody = responseStream
                    ?.bufferedReader()
                    ?.use { it.readText() }
                    ?: ""

                val json = try {
                    JSONObject(responseBody)
                } catch (e: Exception) {
                    JSONObject()
                }

                if (responseCode in 200..299) {
                    mainHandler.post {
                        onResult(
                            true,
                            json,
                            json.optString(
                                "message",
                                "Thao tác thành công."
                            )
                        )
                    }
                } else {
                    val errorMessage = if (responseCode == 401) {
                        "Phiên đăng nhập đã hết hạn. Vui lòng đăng xuất và đăng nhập lại."
                    } else {
                        json.optString(
                            "detail",
                            "Lỗi HTTP $responseCode"
                        )
                    }

                    Log.e(TAG, "API ERROR: $errorMessage")

                    mainHandler.post {
                        onResult(
                            false,
                            json,
                            errorMessage
                        )
                    }
                }

            } catch (e: Exception) {
                Log.e(TAG, "API REQUEST FAILED", e)

                val message = when (e) {
                    is java.net.SocketTimeoutException ->
                        "Backend phản hồi quá thời gian chờ."

                    is java.net.ConnectException ->
                        "Không thể kết nối Backend: $BASE_URL"

                    else ->
                        "Lỗi ${e.javaClass.simpleName}: ${e.message}"
                }

                mainHandler.post {
                    onResult(false, null, message)
                }

            } finally {
                connection?.disconnect()
                Log.d(TAG, "API CONNECTION CLOSED")
            }
        }.start()
    }

    fun verifyUser(
        token: String,
        onResult: (Boolean, String, UserProfile?) -> Unit
    ) {
        executeRequest(
            token = token,
            endpoint = "/auth/me"
        ) { success, json, message ->

            if (success && json != null) {
                try {
                    val userJson = json.getJSONObject("user")

                    val profile = UserProfile(
                        email = userJson.optString("email"),
                        fullName = userJson.optString("fullName"),
                        isActive = userJson.optBoolean("isActive"),
                        role = userJson.optString("role"),
                        studentId = userJson.optString("studentId"),
                        lecturerId = userJson.optString("lecturerId"),
                        mustChangePassword = userJson.optBoolean("mustChangePassword")
                    )

                    Log.d(TAG, "VERIFY SUCCESS: ${profile.role}")

                    onResult(
                        true,
                        message,
                        profile
                    )

                } catch (e: Exception) {
                    onResult(
                        false,
                        "Không thể đọc thông tin tài khoản.",
                        null
                    )
                }
            } else {
                onResult(
                    false,
                    message,
                    null
                )
            }
        }
    }

    fun createRegistrationCode(
        token: String,
        role: String,
        fullName: String,
        email: String,
        studentId: String?,
        lecturerId: String?,
        expiresInHours: Int,
        onResult: (Boolean, String, String?) -> Unit
    ) {
        val body = JSONObject().apply {
            put("role", role)
            put("fullName", fullName)
            put("email", email)
            put("expiresInHours", expiresInHours)

            if (!studentId.isNullOrBlank()) {
                put("studentId", studentId)
            }

            if (!lecturerId.isNullOrBlank()) {
                put("lecturerId", lecturerId)
            }
        }

        executeRequest(
            token = token,
            endpoint = "/admin/registration-codes",
            method = "POST",
            body = body
        ) { success, json, message ->

            val registrationCode = if (success) {
                json?.optString("registrationCode")
            } else {
                null
            }

            onResult(
                success,
                message,
                registrationCode
            )
        }
    }

    fun getRegistrationCodes(
        token: String,
        onResult: (Boolean, String, List<RegistrationCodeItem>) -> Unit
    ) {
        executeRequest(
            token = token,
            endpoint = "/admin/registration-codes"
        ) { success, json, message ->

            if (!success || json == null) {
                onResult(
                    false,
                    message,
                    emptyList()
                )
                return@executeRequest
            }

            try {
                val array = json.optJSONArray("registrationCodes")
                    ?: JSONArray()

                val codes = mutableListOf<RegistrationCodeItem>()

                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)

                    codes.add(
                        RegistrationCodeItem(
                            codeId = item.optString("codeId"),
                            role = item.optString("role"),
                            fullName = item.optString("fullName"),
                            email = item.optString("email"),
                            studentId = item.optString("studentId")
                                .takeIf { it.isNotBlank() },
                            lecturerId = item.optString("lecturerId")
                                .takeIf { it.isNotBlank() },
                            status = item.optString("status"),
                            expiresAt = item.optString("expiresAt")
                                .takeIf { it.isNotBlank() },
                            createdAt = item.optString("createdAt")
                                .takeIf { it.isNotBlank() }
                        )
                    )
                }

                onResult(
                    true,
                    message,
                    codes
                )

            } catch (e: Exception) {
                Log.e(TAG, "PARSE REGISTRATION CODES FAILED", e)

                onResult(
                    false,
                    "Không thể đọc danh sách mã đăng ký.",
                    emptyList()
                )
            }
        }
    }

    fun revokeRegistrationCode(
        token: String,
        codeId: String,
        onResult: (Boolean, String) -> Unit
    ) {
        executeRequest(
            token = token,
            endpoint = "/admin/registration-codes/$codeId",
            method = "DELETE"
        ) { success, _, message ->

            onResult(
                success,
                message
            )
        }
    }

    fun createAccount(
        token: String,
        role: String,
        fullName: String,
        email: String,
        studentId: String?,
        lecturerId: String?,
        onResult: (Boolean, String, String?) -> Unit
    ) {
        val body = JSONObject().apply {
            put("role", role)
            put("fullName", fullName)
            put("email", email)

            if (!studentId.isNullOrBlank()) {
                put("studentId", studentId)
            }

            if (!lecturerId.isNullOrBlank()) {
                put("lecturerId", lecturerId)
            }
        }

        executeRequest(
            token = token,
            endpoint = "/admin/accounts",
            method = "POST",
            body = body
        ) { success, json, message ->
            val temporaryPassword = if (success) {
                json?.optString("temporaryPassword")?.takeIf { it.isNotBlank() }
            } else {
                null
            }

            onResult(success, message, temporaryPassword)
        }
    }

    fun resetAccountPassword(
        token: String,
        uid: String,
        onResult: (Boolean, String, String?) -> Unit
    ) {
        executeRequest(
            token = token,
            endpoint = "/admin/accounts/$uid/reset-password",
            method = "POST",
            body = JSONObject()
        ) { success, json, message ->
            val temporaryPassword = if (success) {
                json?.optString("temporaryPassword")?.takeIf { it.isNotBlank() }
            } else {
                null
            }

            onResult(success, message, temporaryPassword)
        }
    }

    fun changePassword(
        token: String,
        currentPassword: String,
        newPassword: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val body = JSONObject().apply {
            put("currentPassword", currentPassword)
            put("newPassword", newPassword)
        }

        executeRequest(
            token = token,
            endpoint = "/auth/change-password",
            method = "POST",
            body = body
        ) { success, _, message ->
            onResult(success, message)
        }
    }

    fun getLecturerClasses(
        token: String,
        onResult: (Boolean, String, List<LecturerClassItem>) -> Unit
    ) {
        executeRequest(
            token = token,
            endpoint = "/lecturer/classes"
        ) { success, json, message ->
            if (!success || json == null) {
                onResult(false, message, emptyList())
                return@executeRequest
            }

            try {
                val array = json.optJSONArray("classes") ?: JSONArray()
                val items = mutableListOf<LecturerClassItem>()

                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)

                    items.add(
                        LecturerClassItem(
                            classId = item.optString("classId"),
                            className = item.optString("className"),
                            courseId = item.optString("courseId"),
                            courseName = item.optString("courseName"),
                            semester = item.optString("semester"),
                            studentCount = item.optInt("studentCount")
                        )
                    )
                }

                onResult(true, message, items)

            } catch (e: Exception) {
                Log.e(TAG, "PARSE LECTURER CLASSES FAILED", e)
                onResult(false, "Không thể đọc danh sách lớp học.", emptyList())
            }
        }
    }

    fun getClassStudents(
        token: String,
        classId: String,
        onResult: (Boolean, String, List<LecturerStudentItem>) -> Unit
    ) {
        executeRequest(
            token = token,
            endpoint = "/lecturer/classes/$classId/students"
        ) { success, json, message ->
            if (!success || json == null) {
                onResult(false, message, emptyList())
                return@executeRequest
            }

            try {
                val array = json.optJSONArray("students") ?: JSONArray()
                val items = mutableListOf<LecturerStudentItem>()

                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)

                    items.add(
                        LecturerStudentItem(
                            studentUid = item.optString("studentUid"),
                            fullName = item.optString("fullName"),
                            email = item.optString("email"),
                            studentId = item.optString("studentId"),
                            hasProfile = item.optBoolean("hasProfile")
                        )
                    )
                }

                onResult(true, message, items)

            } catch (e: Exception) {
                Log.e(TAG, "PARSE CLASS STUDENTS FAILED", e)
                onResult(false, "Không thể đọc danh sách sinh viên.", emptyList())
            }
        }
    }

    fun getClassSessions(
        token: String,
        classId: String,
        onResult: (Boolean, String, List<LecturerSessionItem>) -> Unit
    ) {
        executeRequest(
            token = token,
            endpoint = "/lecturer/classes/$classId/sessions"
        ) { success, json, message ->
            if (!success || json == null) {
                onResult(false, message, emptyList())
                return@executeRequest
            }

            try {
                val array = json.optJSONArray("sessions") ?: JSONArray()
                val items = mutableListOf<LecturerSessionItem>()

                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)

                    fun text(name: String): String? {
                        val value = item.optString(name)
                        return value.takeIf { it.isNotBlank() && it != "null" }
                    }

                    items.add(
                        LecturerSessionItem(
                            sessionId = item.optString("sessionId"),
                            weekNumber = item.optInt("weekNumber"),
                            room = item.optString("room"),
                            mode = item.optString("mode"),
                            status = item.optString("status"),
                            startAt = text("startAt"),
                            endAt = text("endAt"),
                            checkInOpensAt = text("checkInOpensAt"),
                            lateAfter = text("lateAfter"),
                            checkInClosesAt = text("checkInClosesAt"),
                            windowState = item.optString("windowState")
                        )
                    )
                }

                onResult(true, message, items)

            } catch (e: Exception) {
                Log.e(TAG, "PARSE CLASS SESSIONS FAILED", e)
                onResult(false, "Không thể đọc danh sách buổi học.", emptyList())
            }
        }
    }

    fun openAttendance(
        token: String,
        sessionId: String,
        latitude: Double,
        longitude: Double,
        accuracyMeters: Double,
        onResult: (Boolean, String) -> Unit
    ) {
        val body = JSONObject().apply {
            put("latitude", latitude)
            put("longitude", longitude)
            put("accuracyMeters", accuracyMeters)
        }

        executeRequest(
            token = token,
            endpoint = "/lecturer/sessions/$sessionId/open",
            method = "POST",
            body = body
        ) { success, _, message ->
            onResult(success, message)
        }
    }

    fun closeAttendance(
        token: String,
        sessionId: String,
        onResult: (Boolean, String) -> Unit
    ) {
        executeRequest(
            token = token,
            endpoint = "/lecturer/sessions/$sessionId/close",
            method = "POST",
            body = JSONObject()
        ) { success, _, message ->
            onResult(success, message)
        }
    }

    fun getStudentSchedule(
        token: String,
        onResult: (Boolean, String, List<StudentSessionItem>) -> Unit
    ) {
        executeRequest(
            token = token,
            endpoint = "/student/schedule"
        ) { success, json, message ->
            if (!success || json == null) {
                onResult(false, message, emptyList())
                return@executeRequest
            }

            try {
                val array = json.optJSONArray("sessions") ?: JSONArray()
                val items = mutableListOf<StudentSessionItem>()

                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)

                    fun text(name: String): String? {
                        val value = item.optString(name)
                        return value.takeIf { it.isNotBlank() && it != "null" }
                    }

                    items.add(
                        StudentSessionItem(
                            sessionId = item.optString("sessionId"),
                            classId = item.optString("classId"),
                            className = item.optString("className"),
                            weekNumber = item.optInt("weekNumber"),
                            room = item.optString("room"),
                            mode = item.optString("mode"),
                            status = item.optString("status"),
                            startAt = text("startAt"),
                            endAt = text("endAt"),
                            checkInOpensAt = text("checkInOpensAt"),
                            lateAfter = text("lateAfter"),
                            checkInClosesAt = text("checkInClosesAt"),
                            windowState = item.optString("windowState"),
                            attendanceStatus = text("attendanceStatus"),
                            checkedInAt = text("checkedInAt"),
                            canCheckIn = item.optBoolean("canCheckIn")
                        )
                    )
                }

                onResult(true, message, items)

            } catch (e: Exception) {
                Log.e(TAG, "PARSE STUDENT SCHEDULE FAILED", e)
                onResult(false, "Không thể đọc lịch học.", emptyList())
            }
        }
    }

    fun getSessionAttendance(
        token: String,
        sessionId: String,
        onResult: (Boolean, String, SessionAttendanceResult?) -> Unit
    ) {
        executeRequest(
            token = token,
            endpoint = "/lecturer/sessions/$sessionId/attendance"
        ) { success, json, message ->
            if (!success || json == null) {
                onResult(false, message, null)
                return@executeRequest
            }

            try {
                val array = json.optJSONArray("students") ?: JSONArray()
                val students = mutableListOf<AttendanceStudentItem>()

                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)

                    fun text(name: String): String? {
                        val value = item.optString(name)
                        return value.takeIf { it.isNotBlank() && it != "null" }
                    }

                    students.add(
                        AttendanceStudentItem(
                            studentUid = item.optString("studentUid"),
                            fullName = item.optString("fullName"),
                            email = item.optString("email"),
                            studentId = item.optString("studentId"),
                            hasProfile = item.optBoolean("hasProfile"),
                            attendanceStatus = text("attendanceStatus"),
                            checkedInAt = text("checkedInAt"),
                            method = text("method")
                        )
                    )
                }

                onResult(
                    true,
                    message,
                    SessionAttendanceResult(
                        sessionId = json.optString("sessionId"),
                        status = json.optString("status"),
                        windowState = json.optString("windowState"),
                        total = json.optInt("total"),
                        present = json.optInt("present"),
                        late = json.optInt("late"),
                        absent = json.optInt("absent"),
                        students = students
                    )
                )

            } catch (e: Exception) {
                Log.e(TAG, "PARSE SESSION ATTENDANCE FAILED", e)
                onResult(false, "Không thể đọc danh sách điểm danh.", null)
            }
        }
    }

    fun getClassStats(
        token: String,
        classId: String,
        onResult: (Boolean, String, ClassStatsResult?) -> Unit
    ) {
        executeRequest(
            token = token,
            endpoint = "/lecturer/classes/$classId/stats"
        ) { success, json, message ->
            if (!success || json == null) {
                onResult(false, message, null)
                return@executeRequest
            }

            try {
                val studentArray = json.optJSONArray("students") ?: JSONArray()
                val students = mutableListOf<StatsStudentItem>()

                for (i in 0 until studentArray.length()) {
                    val item = studentArray.getJSONObject(i)

                    students.add(
                        StatsStudentItem(
                            studentUid = item.optString("studentUid"),
                            fullName = item.optString("fullName"),
                            email = item.optString("email"),
                            studentId = item.optString("studentId"),
                            hasProfile = item.optBoolean("hasProfile"),
                            present = item.optInt("present"),
                            late = item.optInt("late"),
                            absent = item.optInt("absent"),
                            rate = item.optDouble("rate", 0.0)
                        )
                    )
                }

                val sessionArray = json.optJSONArray("sessions") ?: JSONArray()
                val sessions = mutableListOf<StatsSessionItem>()

                for (i in 0 until sessionArray.length()) {
                    val item = sessionArray.getJSONObject(i)

                    val startAt = item.optString("startAt")
                        .takeIf { it.isNotBlank() && it != "null" }

                    sessions.add(
                        StatsSessionItem(
                            sessionId = item.optString("sessionId"),
                            weekNumber = item.optInt("weekNumber"),
                            startAt = startAt,
                            present = item.optInt("present"),
                            late = item.optInt("late"),
                            absent = item.optInt("absent"),
                            rate = item.optDouble("rate", 0.0)
                        )
                    )
                }

                onResult(
                    true,
                    message,
                    ClassStatsResult(
                        totalSessions = json.optInt("totalSessions"),
                        totalStudents = json.optInt("totalStudents"),
                        averageRate = json.optDouble("averageRate", 0.0),
                        students = students,
                        sessions = sessions
                    )
                )

            } catch (e: Exception) {
                Log.e(TAG, "PARSE CLASS STATS FAILED", e)
                onResult(false, "Không thể đọc thống kê chuyên cần.", null)
            }
        }
    }

    fun checkIn(
        token: String,
        sessionId: String,
        latitude: Double,
        longitude: Double,
        accuracyMeters: Double,
        faceImage: String? = null,
        onResult: (Boolean, String) -> Unit
    ) {
        val body = JSONObject().apply {
            put("latitude", latitude)
            put("longitude", longitude)
            put("accuracyMeters", accuracyMeters)

            if (!faceImage.isNullOrBlank()) {
                put("faceImage", faceImage)
            }
        }

        executeRequest(
            token = token,
            endpoint = "/student/sessions/$sessionId/check-in",
            method = "POST",
            body = body
        ) { success, _, message ->
            onResult(success, message)
        }
    }

    fun getFaceStatus(
        token: String,
        onResult: (Boolean, String, FaceStatusResult?) -> Unit
    ) {
        executeRequest(
            token = token,
            endpoint = "/student/face/status"
        ) { success, json, message ->
            if (!success || json == null) {
                onResult(false, message, null)
                return@executeRequest
            }

            onResult(
                true,
                message,
                FaceStatusResult(
                    enrolled = json.optBoolean("enrolled"),
                    status = json.optString("status"),
                    photoCount = json.optInt("photoCount")
                )
            )
        }
    }

    fun enrollFace(
        token: String,
        images: List<String>,
        onResult: (Boolean, String) -> Unit
    ) {
        val body = JSONObject().apply {
            put("images", JSONArray(images))
        }

        executeRequest(
            token = token,
            endpoint = "/student/face/enroll",
            method = "POST",
            body = body
        ) { success, _, message ->
            onResult(success, message)
        }
    }

    private fun <T> parseArray(
        array: JSONArray?,
        transform: (JSONObject) -> T
    ): List<T> {
        val items = mutableListOf<T>()

        if (array != null) {
            for (i in 0 until array.length()) {
                items.add(transform(array.getJSONObject(i)))
            }
        }

        return items
    }

    fun getClassOptions(
        token: String,
        onResult: (Boolean, String, ClassOptions?) -> Unit
    ) {
        executeRequest(
            token = token,
            endpoint = "/admin/class-options"
        ) { success, json, message ->
            if (!success || json == null) {
                onResult(false, message, null)
                return@executeRequest
            }

            try {
                val options = ClassOptions(
                    courses = parseArray(json.optJSONArray("courses")) { row ->
                        ClassOptionCourse(
                            courseId = row.optString("courseId"),
                            courseName = row.optString("courseName")
                        )
                    },
                    lecturers = parseArray(json.optJSONArray("lecturers")) { row ->
                        ClassOptionLecturer(
                            uid = row.optString("uid"),
                            lecturerId = row.optString("lecturerId"),
                            fullName = row.optString("fullName"),
                            isSample = row.optBoolean("isSample")
                        )
                    },
                    students = parseArray(json.optJSONArray("students")) { row ->
                        ClassOptionStudent(
                            uid = row.optString("uid"),
                            studentId = row.optString("studentId"),
                            fullName = row.optString("fullName"),
                            email = row.optString("email"),
                            isSample = row.optBoolean("isSample")
                        )
                    },
                    campuses = parseArray(json.optJSONArray("campuses")) { row ->
                        ClassOptionCampus(
                            campusId = row.optString("campusId"),
                            name = row.optString("name"),
                            locationVerified = row.optBoolean("locationVerified")
                        )
                    }
                )

                onResult(true, message, options)

            } catch (e: Exception) {
                Log.e(TAG, "PARSE CLASS OPTIONS FAILED", e)
                onResult(false, "Không thể đọc danh sách lựa chọn.", null)
            }
        }
    }

    fun getAdminClasses(
        token: String,
        onResult: (Boolean, String, List<AdminClassItem>) -> Unit
    ) {
        executeRequest(
            token = token,
            endpoint = "/admin/classes"
        ) { success, json, message ->
            if (!success || json == null) {
                onResult(false, message, emptyList())
                return@executeRequest
            }

            try {
                val items = parseArray(json.optJSONArray("classes")) { row ->
                    AdminClassItem(
                        classId = row.optString("classId"),
                        className = row.optString("className"),
                        courseId = row.optString("courseId"),
                        courseName = row.optString("courseName"),
                        lecturerId = row.optString("lecturerId"),
                        lecturerName = row.optString("lecturerName"),
                        semester = row.optString("semester"),
                        isActive = row.optBoolean("isActive", true),
                        studentCount = row.optInt("studentCount"),
                        sessionCount = row.optInt("sessionCount")
                    )
                }

                onResult(true, message, items)

            } catch (e: Exception) {
                Log.e(TAG, "PARSE ADMIN CLASSES FAILED", e)
                onResult(false, "Không thể đọc danh sách lớp học.", emptyList())
            }
        }
    }

    fun createClass(
        token: String,
        data: CreateClassData,
        onResult: (Boolean, String, List<String>) -> Unit
    ) {
        val body = JSONObject().apply {
            put("classId", data.classId)
            put("className", data.className)
            put("courseId", data.courseId)
            put("lecturerId", data.lecturerId)
            put("semester", data.semester)
            put("dayOfWeek", data.dayOfWeek)
            put("startTime", data.startTime)
            put("endTime", data.endTime)
            put("firstSessionDate", data.firstSessionDate)
            put("totalWeeks", data.totalWeeks)
            put("room", data.room)
            put("mode", data.mode)
            put("campusId", data.campusId)
            put("studentUids", JSONArray(data.studentUids))
        }

        executeRequest(
            token = token,
            endpoint = "/admin/classes",
            method = "POST",
            body = body
        ) { success, json, message ->
            if (!success || json == null) {
                onResult(false, message, emptyList())
                return@executeRequest
            }

            val warnings = parseArray(json.optJSONArray("warnings")) { _ -> "" }
                .let {
                    val array = json.optJSONArray("warnings")
                    val list = mutableListOf<String>()

                    if (array != null) {
                        for (i in 0 until array.length()) {
                            list.add(array.optString(i))
                        }
                    }

                    list
                }

            val summary = "Đã tạo lớp ${json.optString("classId")}: " +
                    "${json.optInt("sessionCount")} buổi học, " +
                    "${json.optInt("enrolledCount")} sinh viên."

            onResult(true, summary, warnings)
        }
    }

    fun getAdminClassStudents(
        token: String,
        classId: String,
        onResult: (Boolean, String, List<LecturerStudentItem>) -> Unit
    ) {
        executeRequest(
            token = token,
            endpoint = "/admin/classes/$classId/students"
        ) { success, json, message ->
            if (!success || json == null) {
                onResult(false, message, emptyList())
                return@executeRequest
            }

            try {
                val items = parseArray(json.optJSONArray("students")) { row ->
                    LecturerStudentItem(
                        studentUid = row.optString("studentUid"),
                        fullName = row.optString("fullName"),
                        email = row.optString("email"),
                        studentId = row.optString("studentId"),
                        hasProfile = row.optBoolean("hasProfile")
                    )
                }

                onResult(true, message, items)

            } catch (e: Exception) {
                Log.e(TAG, "PARSE ADMIN CLASS STUDENTS FAILED", e)
                onResult(false, "Không thể đọc danh sách sinh viên của lớp.", emptyList())
            }
        }
    }

    fun enrollStudents(
        token: String,
        classId: String,
        studentUids: List<String>,
        onResult: (Boolean, String) -> Unit
    ) {
        val body = JSONObject().apply {
            put("studentUids", JSONArray(studentUids))
        }

        executeRequest(
            token = token,
            endpoint = "/admin/classes/$classId/enrollments",
            method = "POST",
            body = body
        ) { success, _, message ->
            onResult(success, message)
        }
    }

    fun removeEnrollment(
        token: String,
        classId: String,
        studentUid: String,
        onResult: (Boolean, String) -> Unit
    ) {
        executeRequest(
            token = token,
            endpoint = "/admin/classes/$classId/enrollments/$studentUid",
            method = "DELETE"
        ) { success, _, message ->
            onResult(success, message)
        }
    }

    fun updateClass(
        token: String,
        classId: String,
        className: String?,
        semester: String?,
        lecturerId: String?,
        room: String?,
        isActive: Boolean?,
        onResult: (Boolean, String, List<String>) -> Unit
    ) {
        val body = JSONObject().apply {
            if (className != null) put("className", className)
            if (semester != null) put("semester", semester)
            if (lecturerId != null) put("lecturerId", lecturerId)
            if (room != null) put("room", room)
            if (isActive != null) put("isActive", isActive)
        }

        executeRequest(
            token = token,
            endpoint = "/admin/classes/$classId",
            method = "PUT",
            body = body
        ) { success, json, message ->
            val warnings = mutableListOf<String>()
            val array = json?.optJSONArray("warnings")

            if (array != null) {
                for (i in 0 until array.length()) {
                    warnings.add(array.optString(i))
                }
            }

            onResult(success, message, warnings)
        }
    }

    private fun parseIncident(row: JSONObject): IncidentReportItem {
        fun text(name: String): String? {
            val value = row.optString(name)
            return value.takeIf { it.isNotBlank() && it != "null" }
        }

        return IncidentReportItem(
            reportId = row.optString("reportId"),
            incidentType = row.optString("incidentType"),
            incidentTypeLabel = row.optString("incidentTypeLabel"),
            title = row.optString("title"),
            description = row.optString("description"),
            severity = row.optString("severity"),
            severityLabel = row.optString("severityLabel"),
            status = row.optString("status"),
            statusLabel = row.optString("statusLabel"),
            classId = text("classId"),
            sessionId = text("sessionId"),
            occurredAt = text("occurredAt"),
            createdAt = text("createdAt"),
            adminNote = text("adminNote"),
            handledByName = text("handledByName"),
            reporterName = text("reporterName"),
            reporterCode = text("reporterCode"),
            reporterRole = text("reporterRole")
        )
    }

    fun createIncident(
        token: String,
        incidentType: String,
        title: String,
        description: String,
        occurredAt: String?,
        sessionId: String?,
        onResult: (Boolean, String, IncidentReportItem?) -> Unit
    ) {
        val body = JSONObject().apply {
            put("incidentType", incidentType)
            put("title", title)
            put("description", description)

            if (!occurredAt.isNullOrBlank()) {
                put("occurredAt", occurredAt)
            }

            if (!sessionId.isNullOrBlank()) {
                put("sessionId", sessionId)
            }
        }

        executeRequest(
            token = token,
            endpoint = "/incidents",
            method = "POST",
            body = body
        ) { success, json, message ->
            if (!success || json == null) {
                onResult(false, message, null)
                return@executeRequest
            }

            try {
                onResult(true, message, parseIncident(json))
            } catch (e: Exception) {
                Log.e(TAG, "PARSE INCIDENT FAILED", e)
                onResult(false, "Không thể đọc kết quả báo cáo.", null)
            }
        }
    }

    fun getMyIncidents(
        token: String,
        onResult: (Boolean, String, List<IncidentReportItem>) -> Unit
    ) {
        executeRequest(
            token = token,
            endpoint = "/incidents/mine"
        ) { success, json, message ->
            if (!success || json == null) {
                onResult(false, message, emptyList())
                return@executeRequest
            }

            try {
                val items = parseArray(json.optJSONArray("reports")) { row ->
                    parseIncident(row)
                }

                onResult(true, message, items)
            } catch (e: Exception) {
                Log.e(TAG, "PARSE MY INCIDENTS FAILED", e)
                onResult(false, "Không thể đọc danh sách báo cáo.", emptyList())
            }
        }
    }

    fun getAdminIncidents(
        token: String,
        status: String?,
        onResult: (Boolean, String, AdminIncidentList?) -> Unit
    ) {
        val endpoint = if (status.isNullOrBlank()) {
            "/admin/incidents"
        } else {
            "/admin/incidents?status=$status"
        }

        executeRequest(
            token = token,
            endpoint = endpoint
        ) { success, json, message ->
            if (!success || json == null) {
                onResult(false, message, null)
                return@executeRequest
            }

            try {
                val counts = json.optJSONObject("counts")
                val items = parseArray(json.optJSONArray("reports")) { row ->
                    parseIncident(row)
                }

                onResult(
                    true,
                    message,
                    AdminIncidentList(
                        total = json.optInt("total"),
                        receivedCount = counts?.optInt("received") ?: 0,
                        processingCount = counts?.optInt("processing") ?: 0,
                        resolvedCount = counts?.optInt("resolved") ?: 0,
                        reports = items
                    )
                )
            } catch (e: Exception) {
                Log.e(TAG, "PARSE ADMIN INCIDENTS FAILED", e)
                onResult(false, "Không thể đọc danh sách báo cáo.", null)
            }
        }
    }

    fun updateAdminIncident(
        token: String,
        reportId: String,
        status: String,
        adminNote: String,
        onResult: (Boolean, String, IncidentReportItem?) -> Unit
    ) {
        val body = JSONObject().apply {
            put("status", status)
            put("adminNote", adminNote)
        }

        executeRequest(
            token = token,
            endpoint = "/admin/incidents/$reportId",
            method = "PUT",
            body = body
        ) { success, json, message ->
            if (!success || json == null) {
                onResult(false, message, null)
                return@executeRequest
            }

            try {
                onResult(true, message, parseIncident(json))
            } catch (e: Exception) {
                Log.e(TAG, "PARSE ADMIN UPDATE FAILED", e)
                onResult(false, "Không thể đọc kết quả cập nhật.", null)
            }
        }
    }
}