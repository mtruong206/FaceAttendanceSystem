package com.example.campusfaceattendance.ui.course

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campusfaceattendance.ui.theme.AppCard
import com.example.campusfaceattendance.ui.theme.AppColors
import com.example.campusfaceattendance.ui.theme.AppSearchField
import com.example.campusfaceattendance.ui.theme.ScreenHeader
import com.example.campusfaceattendance.ui.theme.StatusBadge
import com.google.firebase.firestore.FirebaseFirestore

private data class CourseItem(
    val courseId: String,
    val courseName: String,
    val credits: Long
)

@Composable
fun CourseManagementScreen(
    onBack: () -> Unit
) {
    var courses by remember { mutableStateOf(emptyList<CourseItem>()) }
    var searchText by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        val registration = FirebaseFirestore.getInstance()
            .collection("courses")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    errorMessage = error.message ?: "Không thể tải danh sách môn học"
                    isLoading = false
                    return@addSnapshotListener
                }

                courses = snapshot?.documents?.map { doc ->
                    CourseItem(
                        courseId = doc.getString("courseId") ?: doc.id,
                        courseName = doc.getString("courseName") ?: "",
                        credits = doc.getLong("credits") ?: 0L
                    )
                }?.sortedBy { it.courseId } ?: emptyList()

                errorMessage = ""
                isLoading = false
            }

        onDispose { registration.remove() }
    }

    val filteredCourses = courses.filter {
        it.courseId.contains(searchText, ignoreCase = true) ||
                it.courseName.contains(searchText, ignoreCase = true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
    ) {
        ScreenHeader(
            title = "Quản lý môn học",
            subtitle = "${courses.size} môn học",
            onBack = onBack
        )

        Spacer(modifier = Modifier.height(16.dp))

        AppSearchField(
            value = searchText,
            onValueChange = { searchText = it },
            placeholder = "Tìm theo mã hoặc tên môn học",
            modifier = Modifier.padding(horizontal = 20.dp)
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

            filteredCourses.isEmpty() -> {
                Text(
                    text = "Không có môn học nào",
                    color = AppColors.TextSecondary,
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
                    items(filteredCourses) { course ->
                        CourseCard(course)
                    }
                }
            }
        }
    }
}

@Composable
private fun CourseCard(course: CourseItem) {
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AppColors.PrimaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.MenuBook,
                    contentDescription = null,
                    tint = AppColors.Primary,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = course.courseName,
                    color = AppColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Mã môn: ${course.courseId}",
                    color = AppColors.TextSecondary,
                    fontSize = 13.sp
                )
            }

            StatusBadge(
                text = "${course.credits} TC",
                textColor = AppColors.Primary,
                backgroundColor = AppColors.PrimaryContainer
            )
        }
    }
}