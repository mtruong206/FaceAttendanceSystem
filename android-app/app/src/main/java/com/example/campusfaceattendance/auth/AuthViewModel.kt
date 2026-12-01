package com.example.campusfaceattendance.auth

import android.util.Log
import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

data class UserProfile(
    val email: String = "",
    val fullName: String = "",
    val isActive: Boolean = false,
    val role: String = "",
    val studentId: String = "",
    val lecturerId: String = "",
    val mustChangePassword: Boolean = false
)

class AuthViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    companion object {
        private const val TAG = "AUTH_CHECK"
    }

    // ĐĂNG NHẬP
    fun login(
        email: String,
        password: String,
        onResult: (Boolean, String, UserProfile?) -> Unit
    ) {
        if (email.isBlank() || password.isBlank()) {
            onResult(false, "Vui lòng nhập email và mật khẩu!", null)
            return
        }

        auth.signInWithEmailAndPassword(
            email.trim(),
            password
        ).addOnCompleteListener { task ->

            if (!task.isSuccessful) {
                onResult(
                    false,
                    task.exception?.message ?: "Đăng nhập thất bại!",
                    null
                )
                return@addOnCompleteListener
            }

            val uid = auth.currentUser?.uid

            if (uid.isNullOrBlank()) {
                auth.signOut()
                onResult(false, "Không tìm thấy UID!", null)
                return@addOnCompleteListener
            }

            Log.d(TAG, "Firebase login thành công")
            Log.d(TAG, "UID: $uid")

            getUserProfile(uid, onResult)
        }
    }

    // ĐỌC HỒ SƠ FIRESTORE
    private fun getUserProfile(
        uid: String,
        onResult: (Boolean, String, UserProfile?) -> Unit
    ) {
        db.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { document ->

                if (!document.exists()) {
                    auth.signOut()
                    onResult(
                        false,
                        "Tài khoản chưa có hồ sơ trong hệ thống!",
                        null
                    )
                    return@addOnSuccessListener
                }

                val data = document.data

                if (data == null) {
                    auth.signOut()
                    onResult(false, "Dữ liệu hồ sơ trống!", null)
                    return@addOnSuccessListener
                }

                Log.d(TAG, "Firestore DATA: $data")

                // KIỂM TRA TRẠNG THÁI TÀI KHOẢN
                val activeValue = data["isActive"]

                if (activeValue !is Boolean) {
                    auth.signOut()
                    onResult(
                        false,
                        "Trường isActive bị thiếu hoặc sai kiểu dữ liệu!",
                        null
                    )
                    return@addOnSuccessListener
                }

                if (!activeValue) {
                    auth.signOut()
                    onResult(false, "Tài khoản đã bị khóa!", null)
                    return@addOnSuccessListener
                }

                // KIỂM TRA ROLE
                val roleValue = data["role"]

                if (roleValue !is String) {
                    auth.signOut()
                    onResult(
                        false,
                        "Không tìm thấy vai trò tài khoản!",
                        null
                    )
                    return@addOnSuccessListener
                }

                val validRoles = listOf(
                    "student",
                    "lecturer",
                    "admin"
                )

                val role: String = roleValue.trim().lowercase()

                if (role !in validRoles) {
                    auth.signOut()
                    onResult(
                        false,
                        "Vai trò tài khoản không hợp lệ: $role",
                        null
                    )
                    return@addOnSuccessListener
                }

                // TẠO USER PROFILE
                val profile = UserProfile(
                    email = data["email"] as? String
                        ?: auth.currentUser?.email.orEmpty(),

                    fullName = data["fullName"] as? String
                        ?: "",

                    isActive = activeValue,

                    role = role,

                    studentId = data["studentId"] as? String
                        ?: "",

                    lecturerId = data["lecturerId"] as? String
                        ?: ""
                )

                Log.d(TAG, "isActive: ${profile.isActive}")
                Log.d(TAG, "role: ${profile.role}")

                onResult(
                    true,
                    "Đăng nhập Firebase thành công!",
                    profile
                )
            }
            .addOnFailureListener { exception ->

                auth.signOut()

                Log.e(TAG, "Firestore error", exception)

                onResult(
                    false,
                    exception.message
                        ?: "Không thể đọc dữ liệu Firestore!",
                    null
                )
            }
    }

    // LẤY FIREBASE ID TOKEN
    fun getFirebaseIdToken(
        onResult: (Boolean, String?) -> Unit
    ) {
        val currentUser = auth.currentUser

        if (currentUser == null) {
            onResult(false, "Người dùng chưa đăng nhập!")
            return
        }

        currentUser.getIdToken(false)
            .addOnSuccessListener { result ->

                val token = result.token

                if (token.isNullOrBlank()) {
                    onResult(false, "Không lấy được Firebase ID Token!")
                } else {
                    onResult(true, token)
                }
            }
            .addOnFailureListener { exception ->

                onResult(
                    false,
                    exception.message
                        ?: "Lỗi lấy Firebase ID Token!"
                )
            }
    }

    // ĐĂNG XUẤT
    fun logout() {
        auth.signOut()
    }

    // LẤY EMAIL HIỆN TẠI
    fun getCurrentUserEmail(): String? {
        return auth.currentUser?.email
    }

    // KIỂM TRA ĐĂNG NHẬP
    fun isLoggedIn(): Boolean {
        return auth.currentUser != null
    }
}
