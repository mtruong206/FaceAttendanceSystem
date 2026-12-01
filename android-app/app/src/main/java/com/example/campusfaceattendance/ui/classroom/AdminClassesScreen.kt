package com.example.campusfaceattendance.ui.classroom

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.campusfaceattendance.network.AdminClassItem
import com.example.campusfaceattendance.network.ApiClient
import com.example.campusfaceattendance.network.ClassOptionStudent
import com.example.campusfaceattendance.network.ClassOptions
import com.example.campusfaceattendance.network.CreateClassData
import com.example.campusfaceattendance.network.LecturerStudentItem
import com.example.campusfaceattendance.ui.theme.AppCard
import com.example.campusfaceattendance.ui.theme.AppColors
import com.example.campusfaceattendance.ui.theme.AppSearchField
import com.example.campusfaceattendance.ui.theme.PrimaryButton
import com.example.campusfaceattendance.ui.theme.ScreenHeader
import com.example.campusfaceattendance.ui.theme.StatusBadge

private enum class ClassPage {
    LIST,
    CREATE,
    DETAIL
}

private val DAY_OPTIONS = listOf(
    "1" to "Thứ Hai",
    "2" to "Thứ Ba",
    "3" to "Thứ Tư",
    "4" to "Thứ Năm",
    "5" to "Thứ Sáu",
    "6" to "Thứ Bảy",
    "7" to "Chủ Nhật"
)

private val MODE_OPTIONS = listOf(
    "offline" to "Học trực tiếp (offline)",
    "online" to "Học trực tuyến (online)"
)

@Composable
fun AdminClassesScreen(
    token: String,
    onBack: () -> Unit
) {
    var page by remember { mutableStateOf(ClassPage.LIST) }
    var classes by remember { mutableStateOf<List<AdminClassItem>>(emptyList()) }
    var options by remember { mutableStateOf<ClassOptions?>(null) }
    var selected by remember { mutableStateOf<AdminClassItem?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }

    fun reload() {
        loading = true
        error = null

        ApiClient.getAdminClasses(token) { success, message, items ->
            loading = false

            if (success) {
                classes = items
            } else {
                error = message
            }
        }

        ApiClient.getClassOptions(token) { success, message, result ->
            if (success) {
                options = result
            } else {
                error = message
            }
        }
    }

    LaunchedEffect(Unit) {
        reload()
    }

    BackHandler(enabled = page != ClassPage.LIST) {
        page = ClassPage.LIST
        reload()
    }

    when (page) {
        ClassPage.LIST -> {
            ClassListPage(
                classes = classes,
                loading = loading,
                error = error,
                notice = notice,
                onBack = onBack,
                onCreate = {
                    notice = null
                    page = ClassPage.CREATE
                },
                onOpen = { item ->
                    notice = null
                    selected = item
                    page = ClassPage.DETAIL
                },
                onDismissNotice = { notice = null },
                onRetry = { reload() }
            )
        }

        ClassPage.CREATE -> {
            CreateClassPage(
                token = token,
                options = options,
                onBack = {
                    page = ClassPage.LIST
                },
                onCreated = { text ->
                    notice = text
                    page = ClassPage.LIST
                    reload()
                }
            )
        }

        ClassPage.DETAIL -> {
            val current = selected

            if (current != null) {
                ClassDetailPage(
                    token = token,
                    item = current,
                    options = options,
                    onBack = {
                        page = ClassPage.LIST
                        reload()
                    },
                    onUpdated = { text ->
                        notice = text
                        page = ClassPage.LIST
                        reload()
                    }
                )
            }
        }
    }
}


@Composable
private fun ClassListPage(
    classes: List<AdminClassItem>,
    loading: Boolean,
    error: String?,
    notice: String?,
    onBack: () -> Unit,
    onCreate: () -> Unit,
    onOpen: (AdminClassItem) -> Unit,
    onDismissNotice: () -> Unit,
    onRetry: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var showInactive by remember { mutableStateOf(true) }

    val filteredClasses = remember(classes, query, showInactive) {
        val keyword = query.trim().lowercase()
        classes.filter { item ->
            (showInactive || item.isActive) &&
                    (keyword.isBlank() ||
                            item.classId.lowercase().contains(keyword) ||
                            item.className.lowercase().contains(keyword) ||
                            item.courseName.lowercase().contains(keyword) ||
                            item.lecturerName.lowercase().contains(keyword))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
    ) {
        ScreenHeader(
            title = "Quản lý lớp học",
            subtitle = "Danh sách và thông tin các lớp",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PrimaryButton(
                text = "➕ Tạo lớp học",
                onClick = onCreate
            )

            AppSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = "Tìm mã lớp, tên lớp, môn học..."
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = showInactive,
                    onCheckedChange = { showInactive = it }
                )
                Text(
                    text = "Hiển thị cả lớp đã ngừng hoạt động",
                    color = AppColors.TextSecondary,
                    fontSize = 13.sp
                )
            }

            if (notice != null) {
                MessageBox(
                    text = notice,
                    color = AppColors.Success,
                    background = AppColors.SuccessContainer,
                    actionLabel = "Đóng",
                    onAction = onDismissNotice
                )
            }

            if (error != null) {
                MessageBox(
                    text = error,
                    color = AppColors.Danger,
                    background = AppColors.DangerContainer,
                    actionLabel = "Thử lại",
                    onAction = onRetry
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 4.dp,
                bottom = 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (loading) {
                item {
                    Text(
                        text = "⏳ Đang tải danh sách lớp học...",
                        color = AppColors.TextSecondary,
                        fontSize = 14.sp
                    )
                }
            } else if (filteredClasses.isEmpty()) {
                item {
                    Text(
                        text = if (classes.isEmpty()) {
                            "Chưa có lớp học nào."
                        } else {
                            "Không tìm thấy lớp học phù hợp."
                        },
                        color = AppColors.TextSecondary,
                        fontSize = 14.sp
                    )
                }
            } else {
                items(
                    items = filteredClasses,
                    key = { classItem -> classItem.classId }
                ) { classItem ->
                    ClassCard(
                        item = classItem,
                        onOpen = onOpen
                    )
                }
            }
        }
    }
}

@Composable
private fun ClassDetailPage(
    token: String,
    item: AdminClassItem,
    options: ClassOptions?,
    onBack: () -> Unit,
    onUpdated: (String) -> Unit
) {
    var students by remember { mutableStateOf<List<LecturerStudentItem>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf<String?>(null) }
    var messageIsError by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<Set<String>>(emptySet()) }
    var working by remember { mutableStateOf(false) }
    var removeTarget by remember { mutableStateOf<LecturerStudentItem?>(null) }
    var editing by remember { mutableStateOf(false) }

    fun load() {
        loading = true

        ApiClient.getAdminClassStudents(token, item.classId) { success, text, list ->
            loading = false

            if (success) {
                students = list
            } else {
                message = text
                messageIsError = true
            }
        }
    }

    LaunchedEffect(item.classId) {
        load()
    }

    val enrolled = students.map { it.studentUid }.toSet()
    val candidates = options?.students.orEmpty().filter { it.uid !in enrolled }

    val target = removeTarget

    if (target != null) {
        AlertDialog(
            onDismissRequest = { removeTarget = null },
            title = { Text("Gỡ sinh viên khỏi lớp?") },
            text = {
                Text(
                    "Gỡ ${target.fullName.ifBlank { target.studentUid }} khỏi lớp ${item.classId}? " +
                            "Lịch sử điểm danh cũ vẫn được giữ lại."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        removeTarget = null

                        ApiClient.removeEnrollment(
                            token,
                            item.classId,
                            target.studentUid
                        ) { success, text ->
                            message = text
                            messageIsError = !success

                            if (success) {
                                load()
                            }
                        }
                    }
                ) {
                    Text("Gỡ", color = AppColors.Danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { removeTarget = null }) {
                    Text("Huỷ")
                }
            }
        )
    }

    if (editing && options != null) {
        EditClassDialog(
            token = token,
            item = item,
            options = options,
            onDismiss = { editing = false },
            onSaved = { text ->
                editing = false
                onUpdated(text)
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
    ) {
        ScreenHeader(
            title = item.className.ifBlank { item.classId },
            subtitle = item.classId,
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                AppCard {
                    InfoRow("📘 Môn học", item.courseName.ifBlank { item.courseId })
                    InfoRow("👨‍🏫 Giảng viên", item.lecturerName.ifBlank { item.lecturerId })
                    InfoRow("🗓️ Học kỳ", item.semester)
                    InfoRow("📅 Số buổi học", "${item.sessionCount}")
                    InfoRow("📌 Trạng thái", if (item.isActive) "Đang hoạt động" else "Đã tắt")
                }
            }

            item {
                PrimaryButton(
                    text = "✏️ Sửa thông tin lớp",
                    onClick = { editing = true }
                )
            }

            if (message != null) {
                item {
                    MessageBox(
                        text = message!!,
                        color = if (messageIsError) AppColors.Danger else AppColors.Success,
                        background = if (messageIsError) AppColors.DangerContainer else AppColors.SuccessContainer,
                        actionLabel = "Đóng",
                        onAction = { message = null }
                    )
                }
            }

            if (adding) {
                item {
                    AppCard {
                        Text(
                            text = "➕ Chọn sinh viên cần thêm · đã chọn ${pending.size}",
                            color = AppColors.TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        StudentChecklist(
                            students = candidates,
                            selected = pending,
                            onToggle = { uid ->
                                pending = if (uid in pending) pending - uid else pending + uid
                            }
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        PrimaryButton(
                            text = if (working) "⏳ Đang ghi danh..." else "✅ Ghi danh ${pending.size} sinh viên",
                            onClick = {
                                if (!working && pending.isNotEmpty()) {
                                    working = true

                                    ApiClient.enrollStudents(
                                        token,
                                        item.classId,
                                        pending.toList()
                                    ) { success, text ->
                                        working = false
                                        message = text
                                        messageIsError = !success

                                        if (success) {
                                            adding = false
                                            pending = emptySet()
                                            load()
                                        }
                                    }
                                }
                            }
                        )

                        TextButton(
                            onClick = {
                                adding = false
                                pending = emptySet()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Huỷ", color = AppColors.TextSecondary)
                        }
                    }
                }
            } else {
                item {
                    PrimaryButton(
                        text = "➕ Thêm sinh viên vào lớp",
                        onClick = { adding = true }
                    )
                }
            }

            item {
                Text(
                    text = "👥 Sinh viên trong lớp (${students.size})",
                    color = AppColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (loading) {
                item {
                    Text(
                        text = "⏳ Đang tải danh sách...",
                        color = AppColors.TextSecondary,
                        fontSize = 14.sp
                    )
                }
            }

            if (!loading && students.isEmpty()) {
                item {
                    Text(
                        text = "Lớp chưa có sinh viên nào.",
                        color = AppColors.TextSecondary,
                        fontSize = 14.sp
                    )
                }
            }

            items(students, key = { it.studentUid }) { student ->
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = student.fullName.ifBlank { student.studentUid },
                                color = AppColors.TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )

                            Text(
                                text = listOf(student.studentId, student.email)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" · "),
                                color = AppColors.TextSecondary,
                                fontSize = 12.sp
                            )

                            if (!student.hasProfile) {
                                Spacer(modifier = Modifier.height(4.dp))

                                StatusBadge(
                                    text = "Thiếu hồ sơ",
                                    textColor = AppColors.Warning,
                                    backgroundColor = AppColors.WarningContainer
                                )
                            }
                        }

                        TextButton(onClick = { removeTarget = student }) {
                            Text("Gỡ", color = AppColors.Danger)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClassCard(
    item: AdminClassItem,
    onOpen: (AdminClassItem) -> Unit
) {
    AppCard(
        modifier = Modifier.clickable { onOpen(item) }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = item.className.ifBlank { item.classId },
                color = AppColors.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )

            StatusBadge(
                text = item.classId,
                textColor = AppColors.Primary,
                backgroundColor = AppColors.PrimaryContainer
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "📘 ${item.courseName.ifBlank { item.courseId }}",
            color = AppColors.TextSecondary,
            fontSize = 13.sp
        )

        Text(
            text = "👨‍🏫 ${item.lecturerName.ifBlank { item.lecturerId }}",
            color = AppColors.TextSecondary,
            fontSize = 13.sp
        )

        Text(
            text = "🗓️ Học kỳ ${item.semester}",
            color = AppColors.TextSecondary,
            fontSize = 13.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "👥 ${item.studentCount} sinh viên",
                color = AppColors.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.width(16.dp))

            Text(
                text = "📅 ${item.sessionCount} buổi",
                color = AppColors.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )

            if (!item.isActive) {
                Spacer(modifier = Modifier.width(12.dp))

                StatusBadge(
                    text = "Ngừng hoạt động",
                    textColor = AppColors.Danger,
                    backgroundColor = AppColors.DangerContainer
                )
            }
        }
    }
}

@Composable
private fun CreateClassPage(
    token: String,
    options: ClassOptions?,
    onBack: () -> Unit,
    onCreated: (String) -> Unit
) {
    var classId by remember { mutableStateOf("") }
    var className by remember { mutableStateOf("") }
    var semester by remember { mutableStateOf("") }
    var courseId by remember { mutableStateOf("") }
    var lecturerId by remember { mutableStateOf("") }
    var campusId by remember { mutableStateOf("") }
    var dayOfWeek by remember { mutableStateOf("1") }
    var mode by remember { mutableStateOf("offline") }
    var startTime by remember { mutableStateOf("07:00") }
    var endTime by remember { mutableStateOf("09:30") }
    var firstDate by remember { mutableStateOf("") }
    var totalWeeks by remember { mutableStateOf("10") }
    var room by remember { mutableStateOf("") }
    var chosen by remember { mutableStateOf<Set<String>>(emptySet()) }
    var submitting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun submit() {
        val timePattern = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")
        val datePattern = Regex("^\\d{4}-\\d{2}-\\d{2}$")
        val idPattern = Regex("^[A-Za-z0-9_-]{2,40}$")

        val problem = when {
            !idPattern.matches(classId.trim()) ->
                "Mã lớp chỉ gồm chữ, số, dấu - và _ (từ 2 ký tự)."
            className.trim().length < 2 ->
                "Vui lòng nhập tên lớp."
            semester.trim().length < 3 ->
                "Vui lòng nhập học kỳ (ít nhất 3 ký tự)."
            courseId.isBlank() ->
                "Vui lòng chọn môn học."
            lecturerId.isBlank() ->
                "Vui lòng chọn giảng viên."
            campusId.isBlank() ->
                "Vui lòng chọn cơ sở."
            !timePattern.matches(startTime.trim()) ->
                "Giờ bắt đầu phải có dạng HH:mm, ví dụ 07:00."
            !timePattern.matches(endTime.trim()) ->
                "Giờ kết thúc phải có dạng HH:mm, ví dụ 09:30."
            !datePattern.matches(firstDate.trim()) ->
                "Ngày học đầu tiên phải có dạng yyyy-MM-dd, ví dụ 2026-12-07."
            totalWeeks.trim().toIntOrNull()?.let { it in 1..30 } != true ->
                "Số tuần phải từ 1 đến 30."
            room.isBlank() ->
                "Vui lòng nhập phòng học."
            else -> null
        }

        if (problem != null) {
            error = problem
            return
        }

        error = null
        submitting = true

        ApiClient.createClass(
            token = token,
            data = CreateClassData(
                classId = classId.trim(),
                className = className.trim(),
                courseId = courseId,
                lecturerId = lecturerId,
                semester = semester.trim(),
                dayOfWeek = dayOfWeek.toInt(),
                startTime = startTime.trim(),
                endTime = endTime.trim(),
                firstSessionDate = firstDate.trim(),
                totalWeeks = totalWeeks.trim().toInt(),
                room = room.trim(),
                mode = mode,
                campusId = campusId,
                studentUids = chosen.toList()
            )
        ) { success, message, warnings ->
            submitting = false

            if (success) {
                val extra = warnings.joinToString("") { "\n⚠️ $it" }
                onCreated("✅ $message$extra")
            } else {
                error = message
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .imePadding()
    ) {
        ScreenHeader(
            title = "Tạo lớp học",
            subtitle = "Tự sinh lịch tuần và các buổi học",
            onBack = onBack
        )

        if (options == null) {
            Text(
                text = "⏳ Đang tải danh sách lựa chọn...",
                color = AppColors.TextSecondary,
                fontSize = 14.sp,
                modifier = Modifier.padding(20.dp)
            )
            return@Column
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FormField(
                label = "Mã lớp",
                value = classId,
                onChange = { classId = it },
                placeholder = "Ví dụ: ML-24"
            )

            FormField(
                label = "Tên lớp",
                value = className,
                onChange = { className = it },
                placeholder = "Ví dụ: Máy học - Nhóm 24"
            )

            FormField(
                label = "Học kỳ",
                value = semester,
                onChange = { semester = it },
                placeholder = "Ví dụ: HK1-2026"
            )

            PickerField(
                label = "Môn học",
                selectedKey = courseId,
                options = options.courses.map {
                    it.courseId to it.courseName.ifBlank { it.courseId }
                },
                onSelect = { courseId = it }
            )

            PickerField(
                label = "Giảng viên",
                selectedKey = lecturerId,
                options = options.lecturers.map {
                    val name = it.fullName.ifBlank { it.lecturerId }
                    val tag = if (it.isSample) " · hồ sơ mẫu" else ""
                    it.lecturerId to "$name (${it.lecturerId})$tag"
                },
                onSelect = { lecturerId = it }
            )

            PickerField(
                label = "Cơ sở",
                selectedKey = campusId,
                options = options.campuses.map {
                    val tag = if (it.locationVerified) "" else " · ⚠️ chưa xác minh vị trí"
                    it.campusId to "${it.name}$tag"
                },
                onSelect = { campusId = it }
            )

            PickerField(
                label = "Thứ trong tuần",
                selectedKey = dayOfWeek,
                options = DAY_OPTIONS,
                onSelect = { dayOfWeek = it }
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    FormField(
                        label = "Giờ bắt đầu",
                        value = startTime,
                        onChange = { startTime = it },
                        placeholder = "07:00"
                    )
                }

                Box(modifier = Modifier.weight(1f)) {
                    FormField(
                        label = "Giờ kết thúc",
                        value = endTime,
                        onChange = { endTime = it },
                        placeholder = "09:30"
                    )
                }
            }

            FormField(
                label = "Ngày học đầu tiên",
                value = firstDate,
                onChange = { firstDate = it },
                placeholder = "yyyy-MM-dd, ví dụ 2026-12-07"
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    FormField(
                        label = "Số tuần",
                        value = totalWeeks,
                        onChange = { totalWeeks = it },
                        keyboardType = KeyboardType.Number
                    )
                }

                Box(modifier = Modifier.weight(1f)) {
                    FormField(
                        label = "Phòng học",
                        value = room,
                        onChange = { room = it },
                        placeholder = "B101"
                    )
                }
            }

            PickerField(
                label = "Hình thức học",
                selectedKey = mode,
                options = MODE_OPTIONS,
                onSelect = { mode = it }
            )

            AppCard {
                Text(
                    text = "👥 Ghi danh sinh viên (tuỳ chọn) · đã chọn ${chosen.size}",
                    color = AppColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(8.dp))

                StudentChecklist(
                    students = options.students,
                    selected = chosen,
                    onToggle = { uid ->
                        chosen = if (uid in chosen) chosen - uid else chosen + uid
                    }
                )
            }

            if (error != null) {
                MessageBox(
                    text = error!!,
                    color = AppColors.Danger,
                    background = AppColors.DangerContainer
                )
            }

            PrimaryButton(
                text = if (submitting) "⏳ Đang tạo lớp..." else "✅ Tạo lớp học",
                onClick = {
                    if (!submitting) {
                        submit()
                    }
                }
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun StudentChecklist(
    students: List<ClassOptionStudent>,
    selected: Set<String>,
    onToggle: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }

    val filtered = remember(students, query) {
        val key = query.trim().lowercase()

        if (key.isEmpty()) {
            students
        } else {
            students.filter {
                it.fullName.lowercase().contains(key) ||
                        it.studentId.lowercase().contains(key) ||
                        it.email.lowercase().contains(key)
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        AppSearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = "Tìm theo tên, mã SV, email"
        )

        if (filtered.isEmpty()) {
            Text(
                text = "Không có sinh viên phù hợp.",
                color = AppColors.TextSecondary,
                fontSize = 13.sp,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }

        filtered.take(40).forEach { student ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle(student.uid) }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = selected.contains(student.uid),
                    onCheckedChange = { onToggle(student.uid) }
                )

                Column {
                    val tag = if (student.isSample) " · hồ sơ mẫu" else ""

                    Text(
                        text = student.fullName.ifBlank { student.uid } + tag,
                        color = AppColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Text(
                        text = listOf(student.studentId, student.email)
                            .filter { it.isNotBlank() }
                            .joinToString(" · "),
                        color = AppColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        }

        if (filtered.size > 40) {
            Text(
                text = "Còn ${filtered.size - 40} sinh viên nữa, hãy gõ tên để thu hẹp danh sách.",
                color = AppColors.TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun PickerField(
    label: String,
    selectedKey: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    val text = options.firstOrNull { it.first == selectedKey }?.second ?: ""

    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = text,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = {
                Text(
                    text = "▾",
                    color = AppColors.TextSecondary,
                    modifier = Modifier.padding(end = 12.dp)
                )
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = formColors()
        )

        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable { expanded = true }
        )

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.second) },
                    onClick = {
                        onSelect(option.first)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun FormField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    placeholder: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        placeholder = if (placeholder != null) {
            { Text(placeholder, fontSize = 13.sp) }
        } else {
            null
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = formColors()
    )
}

@Composable
private fun formColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = AppColors.Primary,
    unfocusedBorderColor = AppColors.Border,
    focusedContainerColor = AppColors.Surface,
    unfocusedContainerColor = AppColors.Surface
)

@Composable
private fun InfoRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
    ) {
        Text(
            text = label,
            color = AppColors.TextSecondary,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f)
        )

        Text(
            text = value,
            color = AppColors.TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun MessageBox(
    text: String,
    color: Color,
    background: Color,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(background)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f)
        )

        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(
                    text = actionLabel,
                    color = color,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

}

@Composable
private fun EditClassDialog(
    token: String,
    item: AdminClassItem,
    options: ClassOptions,
    onDismiss: () -> Unit,
    onSaved: (String) -> Unit
) {
    var className by remember { mutableStateOf(item.className) }
    var semester by remember { mutableStateOf(item.semester) }
    var lecturerId by remember { mutableStateOf(item.lecturerId) }
    var room by remember { mutableStateOf("") }
    var isActive by remember { mutableStateOf(item.isActive) }
    var submitting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun submit() {
        val newName = className.trim()
        val newSemester = semester.trim()
        val newRoom = room.trim()

        val problem = when {
            newName.length < 2 -> "Tên lớp phải có ít nhất 2 ký tự."
            newSemester.length < 3 -> "Học kỳ phải có ít nhất 3 ký tự."
            else -> null
        }

        if (problem != null) {
            error = problem
            return
        }

        val nameChange = newName.takeIf { it != item.className }
        val semesterChange = newSemester.takeIf { it != item.semester }
        val lecturerChange = lecturerId.takeIf { it.isNotBlank() && it != item.lecturerId }
        val roomChange = newRoom.takeIf { it.isNotEmpty() }
        val activeChange = isActive.takeIf { it != item.isActive }

        if (
            nameChange == null &&
            semesterChange == null &&
            lecturerChange == null &&
            roomChange == null &&
            activeChange == null
        ) {
            error = "Chưa có thay đổi nào để lưu."
            return
        }

        error = null
        submitting = true

        ApiClient.updateClass(
            token = token,
            classId = item.classId,
            className = nameChange,
            semester = semesterChange,
            lecturerId = lecturerChange,
            room = roomChange,
            isActive = activeChange
        ) { success, message, warnings ->
            submitting = false

            if (success) {
                val extra = warnings.joinToString("") { "\n⚠️ $it" }
                onSaved("✅ $message$extra")
            } else {
                error = message
            }
        }
    }

    AlertDialog(
        onDismissRequest = {
            if (!submitting) onDismiss()
        },
        containerColor = AppColors.Surface,
        title = {
            Text(
                text = "Sửa lớp ${item.classId}",
                color = AppColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FormField(
                    label = "Tên lớp",
                    value = className,
                    onChange = { className = it }
                )

                FormField(
                    label = "Học kỳ",
                    value = semester,
                    onChange = { semester = it }
                )

                PickerField(
                    label = "Giảng viên",
                    selectedKey = lecturerId,
                    options = options.lecturers.map {
                        val name = it.fullName.ifBlank { it.lecturerId }
                        val tag = if (it.isSample) " · hồ sơ mẫu" else ""
                        it.lecturerId to "$name (${it.lecturerId})$tag"
                    },
                    onSelect = { lecturerId = it }
                )

                FormField(
                    label = "Phòng học mới",
                    value = room,
                    onChange = { room = it },
                    placeholder = "Để trống nếu không đổi"
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Lớp đang hoạt động",
                        color = AppColors.TextPrimary,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f)
                    )

                    Switch(
                        checked = isActive,
                        onCheckedChange = { isActive = it }
                    )
                }

                Text(
                    text = "Đổi giảng viên hoặc phòng học chỉ áp dụng cho các buổi chưa diễn ra.",
                    color = AppColors.TextSecondary,
                    fontSize = 12.sp
                )

                if (error != null) {
                    MessageBox(
                        text = error!!,
                        color = AppColors.Danger,
                        background = AppColors.DangerContainer
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !submitting,
                onClick = { submit() }
            ) {
                Text(
                    text = if (submitting) "Đang lưu..." else "Lưu thay đổi",
                    color = AppColors.Primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            TextButton(
                enabled = !submitting,
                onClick = onDismiss
            ) {
                Text("Huỷ", color = AppColors.TextSecondary)
            }
        }
    )
}
