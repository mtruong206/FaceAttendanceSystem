from datetime import datetime, timezone

from app.firebase import db


student_uid = input("UID sinh vien: ").strip()
class_id = "CS201-01"

records = [
    ("BH-CS201-001", "present", datetime(2026, 11, 10, 7, 48, tzinfo=timezone.utc)),
    ("BH-CS201-002", "late", datetime(2026, 11, 17, 7, 55, tzinfo=timezone.utc)),
]

for session_id, status, checked_in_at in records:
    db.collection("attendance_records").document(f"{session_id}_{student_uid}").set({
        "sessionId": session_id,
        "classId": class_id,
        "studentUid": student_uid,
        "status": status,
        "method": "face",
        "mode": "offline",
        "verified": True,
        "checkedInAt": checked_in_at,
        "monthKey": checked_in_at.strftime("%Y-%m"),
        "isDemo": True
    })

print("Da tao du lieu diem danh mau cho", student_uid)