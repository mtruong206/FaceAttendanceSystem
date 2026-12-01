from app.firebase import db


NAMES = [
    "users",
    "courses",
    "classes",
    "class_schedules",
    "sessions",
    "enrollments",
    "attendance_records",
    "teacher_presence",
    "campuses",
    "face_profiles",
    "registration_codes"
]


def load(name):
    return {
        document.id: (document.to_dict() or {})
        for document in db.collection(name).limit(1000).stream()
    }


data = {name: load(name) for name in NAMES}

users = data["users"]
courses = data["courses"]
classes = data["classes"]
schedules = data["class_schedules"]
sessions = data["sessions"]
enrollments = data["enrollments"]
records = data["attendance_records"]
campuses = data["campuses"]

print("=" * 60)
print("SO LUONG DOCUMENT")

for name in NAMES:
    print(f"  {name}: {len(data[name])}")

print("=" * 60)
print("TEN TRUONG VA KIEU DU LIEU (khong in gia tri)")

for name in NAMES:
    fields = {}

    for document in data[name].values():
        for field, value in document.items():
            fields.setdefault(field, set()).add(type(value).__name__)

    print(name)

    for field in sorted(fields):
        print(f"  {field}: {', '.join(sorted(fields[field]))}")

print("=" * 60)
print("USERS")

for uid, user in sorted(users.items()):
    print(
        f"  {uid} | role={user.get('role')} | active={user.get('isActive')}"
        f" | studentId={user.get('studentId')} | lecturerId={user.get('lecturerId')}"
    )

print("=" * 60)
print("COURSES")

for course_id, course in sorted(courses.items()):
    text = str(course)
    print(f"  {course_id} | {text[:140]}")

print("=" * 60)
print("CLASSES")

for class_id, item in sorted(classes.items()):
    print(
        f"  {class_id} | courseId={item.get('courseId')}"
        f" | lecturerId={item.get('lecturerId')} | active={item.get('isActive')}"
    )

print("=" * 60)
print("CLASS_SCHEDULES")

for schedule_id, item in sorted(schedules.items()):
    print(
        f"  {schedule_id} | classId={item.get('classId')} | day={item.get('dayOfWeek')}"
        f" | {item.get('startTime')}-{item.get('endTime')} | weeks={item.get('totalWeeks')}"
    )

problems = []

lecturer_codes = {
    user.get("lecturerId") for user in users.values() if user.get("lecturerId")
}

for uid, user in users.items():
    role = user.get("role")

    if role not in ("student", "lecturer", "admin"):
        problems.append(f"users/{uid}: role khong hop le ({role})")

    if user.get("isActive") is not True:
        problems.append(f"users/{uid}: isActive khong phai true")

    if not user.get("fullName"):
        problems.append(f"users/{uid}: thieu fullName")

    if role == "student" and not user.get("studentId"):
        problems.append(f"users/{uid}: sinh vien thieu studentId")

    if role == "lecturer" and not user.get("lecturerId"):
        problems.append(f"users/{uid}: giang vien thieu lecturerId")

for class_id, item in classes.items():
    if item.get("courseId") not in courses:
        problems.append(f"classes/{class_id}: courseId khong co trong courses")

    if item.get("lecturerId") not in lecturer_codes:
        problems.append(
            f"classes/{class_id}: lecturerId {item.get('lecturerId')} khong khop tai khoan giang vien nao"
        )

for schedule_id, item in schedules.items():
    if item.get("classId") not in classes:
        problems.append(f"class_schedules/{schedule_id}: classId khong co trong classes")

sessions_per_class = {}

for session_id, item in sessions.items():
    class_id = item.get("classId")
    sessions_per_class[class_id] = sessions_per_class.get(class_id, 0) + 1

    if class_id not in classes:
        problems.append(f"sessions/{session_id}: classId khong co trong classes")
    elif item.get("lecturerId") != classes[class_id].get("lecturerId"):
        problems.append(f"sessions/{session_id}: lecturerId khac voi lop")

    if item.get("campusId") not in campuses:
        problems.append(f"sessions/{session_id}: campusId khong co trong campuses")

for schedule_id, item in schedules.items():
    class_id = item.get("classId")
    expected = item.get("totalWeeks")
    actual = sessions_per_class.get(class_id, 0)

    if expected and actual != expected:
        problems.append(
            f"class_schedules/{schedule_id}: lop {class_id} co {actual} buoi hoc, lich ghi {expected} tuan"
        )

for enrollment_id, item in enrollments.items():
    if item.get("classId") not in classes:
        problems.append(f"enrollments/{enrollment_id}: classId khong co trong classes")

    if item.get("studentUid") not in users:
        problems.append(f"enrollments/{enrollment_id}: studentUid khong co trong users")

enrolled = {
    (item.get("classId"), item.get("studentUid")) for item in enrollments.values()
}

for record_id, item in records.items():
    if item.get("sessionId") not in sessions:
        problems.append(f"attendance_records/{record_id}: sessionId khong co trong sessions")

    if (item.get("classId"), item.get("studentUid")) not in enrolled:
        problems.append(f"attendance_records/{record_id}: sinh vien khong duoc ghi danh vao lop")

print("=" * 60)
print("VAN DE PHAT HIEN:", len(problems))

for problem in problems:
    print("  -", problem)

if not problems:
    print("  Khong phat hien van de nao.")