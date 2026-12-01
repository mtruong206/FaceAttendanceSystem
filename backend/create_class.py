from datetime import date, datetime, time, timedelta, timezone

from app.firebase import db


VN = timezone(timedelta(hours=7))
DAY_CODES = {1: "MON", 2: "TUE", 3: "WED", 4: "THU", 5: "FRI", 6: "SAT", 7: "SUN"}
DAY_NAMES = {1: "Thu Hai", 2: "Thu Ba", 3: "Thu Tu", 4: "Thu Nam", 5: "Thu Sau", 6: "Thu Bay", 7: "Chu Nhat"}


def fail(message):
    raise SystemExit("LOI: " + message)


def ask(label, default=""):
    suffix = f" [{default}]" if default else ""
    value = input(f"{label}{suffix}: ").strip()
    return value or default


def parse_time(text):
    try:
        hour, minute = text.split(":")
        return time(int(hour), int(minute))
    except Exception:
        fail(f"gio khong hop le: {text} (can dang HH:MM)")


courses = {
    document.id: document.to_dict() or {}
    for document in db.collection("courses").stream()
}

users = {
    document.id: document.to_dict() or {}
    for document in db.collection("users").stream()
}

campuses = {
    document.id: document.to_dict() or {}
    for document in db.collection("campuses").stream()
}

lecturers = {
    user.get("lecturerId"): (uid, user)
    for uid, user in users.items()
    if user.get("role") == "lecturer" and user.get("lecturerId")
}

class_id = ask("Ma lop (vi du CS201-02)")

if not class_id or "/" in class_id or " " in class_id:
    fail("ma lop khong duoc rong, khong co dau cach hoac dau /")

if db.collection("classes").document(class_id).get().exists:
    fail(f"lop {class_id} da ton tai, khong ghi de")

class_name = ask("Ten lop (vi du Cau truc du lieu - Nhom 02)")

if not class_name:
    fail("ten lop khong duoc rong")

print("Cac mon hoc hien co:")

for course_id, course in sorted(courses.items()):
    print(f"  {course_id} | {course.get('courseName')}")

course_id = ask("Ma mon hoc")

if course_id not in courses:
    fail(f"mon hoc {course_id} khong co trong courses")

print("Cac giang vien hien co:")

for code, (uid, user) in sorted(lecturers.items()):
    print(f"  lecturerId={code} | document={uid} | {user.get('fullName')}")

lecturer_code = ask("Ma giang vien (lecturerId)")

if lecturer_code not in lecturers:
    fail(f"khong co giang vien nao co lecturerId = {lecturer_code}")

semester = ask("Hoc ky", "2026-1")

print("Thu trong tuan: 1=Thu Hai, 2=Thu Ba, 3=Thu Tu, 4=Thu Nam, 5=Thu Sau, 6=Thu Bay, 7=Chu Nhat")
day_of_week = int(ask("Thu"))

if day_of_week not in DAY_CODES:
    fail("thu phai tu 1 den 7")

start_text = ask("Gio bat dau (HH:MM)")
end_text = ask("Gio ket thuc (HH:MM)")
start_time = parse_time(start_text)
end_time = parse_time(end_text)

if end_time <= start_time:
    fail("gio ket thuc phai sau gio bat dau")

first_text = ask("Ngay hoc dau tien (YYYY-MM-DD)")

try:
    first_date = date.fromisoformat(first_text)
except ValueError:
    fail("ngay khong hop le")

if first_date.weekday() + 1 != day_of_week:
    fail(f"{first_text} la {DAY_NAMES[first_date.weekday() + 1]}, khong khop thu da chon")

total_weeks = int(ask("So tuan", "10"))

if not 1 <= total_weeks <= 30:
    fail("so tuan phai tu 1 den 30")

room = ask("Phong hoc")
mode = ask("Hinh thuc (offline/online)", "offline")

if mode not in ("offline", "online"):
    fail("hinh thuc phai la offline hoac online")

active_campuses = [cid for cid, campus in campuses.items() if campus.get("isActive") is not False]

if not active_campuses:
    fail("chua co co so nao dang hoat dong trong campuses")

campus_id = ask("Ma co so", active_campuses[0])

if campus_id not in campuses:
    fail(f"co so {campus_id} khong ton tai")

student_text = ask("UID sinh vien ghi danh (cach nhau dau phay, co the bo trong)")
student_uids = [item.strip() for item in student_text.split(",") if item.strip()]

for uid in student_uids:
    user = users.get(uid)

    if user is None or user.get("role") != "student":
        fail(f"{uid} khong phai tai khoan sinh vien trong users")

schedule_id = f"{class_id}-{DAY_CODES[day_of_week]}{start_time.strftime('%H%M')}"
offline = mode == "offline"

class_doc = {
    "classId": class_id,
    "className": class_name,
    "courseId": course_id,
    "isActive": True,
    "lecturerId": lecturer_code,
    "semester": semester
}

schedule_doc = {
    "classId": class_id,
    "dayOfWeek": day_of_week,
    "endTime": end_time.strftime("%H:%M"),
    "firstSessionDate": first_text,
    "mode": mode,
    "room": room,
    "startTime": start_time.strftime("%H:%M"),
    "timeZone": "Asia/Ho_Chi_Minh",
    "totalWeeks": total_weeks
}

session_docs = {}

for week in range(1, total_weeks + 1):
    day = first_date + timedelta(days=7 * (week - 1))
    start_at = datetime.combine(day, start_time, tzinfo=VN)
    end_at = datetime.combine(day, end_time, tzinfo=VN)
    session_id = f"BH-{class_id}-W{week:02d}"

    session_docs[session_id] = {
        "sessionId": session_id,
        "classId": class_id,
        "scheduleId": schedule_id,
        "lecturerId": lecturer_code,
        "campusId": campus_id,
        "room": room,
        "mode": mode,
        "weekNumber": week,
        "status": "scheduled",
        "timeZone": "Asia/Ho_Chi_Minh",
        "requiresStudentOnCampus": offline,
        "requiresTeacherOnCampus": offline,
        "checkInOpensAt": (start_at - timedelta(minutes=10)).astimezone(timezone.utc),
        "startAt": start_at.astimezone(timezone.utc),
        "lateAfter": start_at.astimezone(timezone.utc),
        "checkInClosesAt": (start_at + timedelta(minutes=15)).astimezone(timezone.utc),
        "endAt": end_at.astimezone(timezone.utc)
    }

for session_id in session_docs:
    if db.collection("sessions").document(session_id).get().exists:
        fail(f"buoi hoc {session_id} da ton tai")

print("=" * 60)
print("KE HOACH GHI VAO FIRESTORE")
print(f"  classes/{class_id}: {class_name} | mon {course_id} | giang vien {lecturer_code} | hoc ky {semester}")
print(f"  class_schedules/{schedule_id}: {DAY_NAMES[day_of_week]} {start_text}-{end_text} | phong {room} | {mode} | {total_weeks} tuan")

first_session = session_docs[f"BH-{class_id}-W01"]
last_session = session_docs[f"BH-{class_id}-W{total_weeks:02d}"]

print(
    f"  sessions: {total_weeks} buoi tu {first_date.isoformat()} "
    f"den {(first_date + timedelta(days=7 * (total_weeks - 1))).isoformat()}"
)
print(f"    mo diem danh truoc gio hoc 10 phut, tinh tre tu gio hoc, dong sau 15 phut, co so {campus_id}")

for uid in student_uids:
    print(f"  enrollments/{class_id}_{uid}: {users[uid].get('fullName')}")

print("=" * 60)

if input("Ghi vao Firestore? (y/n): ").strip().lower() != "y":
    raise SystemExit("Da huy, chua ghi gi.")

batch = db.batch()
batch.set(db.collection("classes").document(class_id), class_doc)
batch.set(db.collection("class_schedules").document(schedule_id), schedule_doc)

for session_id, session_doc in session_docs.items():
    batch.set(db.collection("sessions").document(session_id), session_doc)

for uid in student_uids:
    batch.set(
        db.collection("enrollments").document(f"{class_id}_{uid}"),
        {"classId": class_id, "studentUid": uid, "status": "active"}
    )

batch.commit()

print("DA GHI XONG:", 2 + len(session_docs) + len(student_uids), "document")