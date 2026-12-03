import sys
from datetime import datetime, timedelta, timezone

from google.cloud import firestore

from app.firebase import db

TEMPLATE_ID = "BH-CS201-TEST"
SESSION_ID = "BH-CS201-FACETEST"


def delete_records():
    docs = list(
        db.collection("attendance_records")
        .where(filter=firestore.FieldFilter("sessionId", "==", SESSION_ID))
        .stream()
    )
    for doc in docs:
        doc.reference.delete()
    return len(docs)


def main():
    if "--delete" in sys.argv:
        removed = delete_records()
        db.collection("sessions").document(SESSION_ID).delete()
        print("Da xoa buoi", SESSION_ID, "va", removed, "ban ghi diem danh")
        return

    template = db.collection("sessions").document(TEMPLATE_ID).get()
    if not template.exists:
        raise SystemExit("Khong thay buoi mau " + TEMPLATE_ID)

    now = datetime.now(timezone.utc)
    data = template.to_dict() or {}
    data.update(
        {
            "sessionId": SESSION_ID,
            "status": "open",
            "requiresFace": True,
            "requiresStudentOnCampus": True,
            "checkInOpensAt": now - timedelta(minutes=10),
            "startAt": now - timedelta(minutes=5),
            "lateAfter": now + timedelta(minutes=30),
            "checkInClosesAt": now + timedelta(minutes=60),
            "endAt": now + timedelta(minutes=90),
        }
    )

    print("Se ghi buoi:", SESSION_ID)
    print("  Lop:", data.get("classId"))
    print("  Co so:", data.get("campusId"))
    print("  Phong:", data.get("room"))
    print("  Trang thai: open, bat buoc khuon mat, mo diem danh 60 phut")
    print("  Ban ghi diem danh cu cua buoi nay (neu co) se bi xoa")
    if input("Tiep tuc? (y/n): ").strip().lower() != "y":
        print("Da huy")
        return

    delete_records()
    db.collection("sessions").document(SESSION_ID).set(data)
    print("Xong. Buoi", SESSION_ID, "dang mo.")


main()