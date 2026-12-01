from app.firebase import db


student_uid = input("UID sinh vien: ").strip()
class_id = "CS201-01"

db.collection("enrollments").document(f"{class_id}_{student_uid}").set({
    "classId": class_id,
    "studentUid": student_uid,
    "status": "active",
    "isDemo": True
})

print("Da ghi danh", student_uid, "vao lop", class_id)