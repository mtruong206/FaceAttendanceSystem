from datetime import datetime, timedelta, timezone

from app.firebase import db


now = datetime.now(timezone.utc)
session_id = "BH-CS201-TEST"

db.collection("sessions").document(session_id).set({
    "sessionId": session_id,
    "classId": "CS201-01",
    "lecturerId": "demo-teacher-001",
    "scheduleId": "CS201-01-TUE1450",
    "campusId": "UTH-VO-OANH-02",
    "room": "B204",
    "mode": "offline",
    "weekNumber": 99,
    "status": "scheduled",
    "timeZone": "Asia/Ho_Chi_Minh",
    "requiresStudentOnCampus": True,
    "requiresTeacherOnCampus": True,
    "checkInOpensAt": now - timedelta(minutes=10),
    "startAt": now,
    "lateAfter": now + timedelta(minutes=10),
    "checkInClosesAt": now + timedelta(minutes=60),
    "endAt": now + timedelta(minutes=120),
    "isDemo": True
})

print("Da tao buoi hoc thu:", session_id)