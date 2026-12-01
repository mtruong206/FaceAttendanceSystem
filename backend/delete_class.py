from google.cloud import firestore

from app.firebase import db


class_id = input("Ma lop can xoa: ").strip()

if not class_id:
    raise SystemExit("LOI: chua nhap ma lop")

class_ref = db.collection("classes").document(class_id)

if not class_ref.get().exists:
    raise SystemExit(f"LOI: lop {class_id} khong ton tai")


def references(collection):
    return [
        document.reference
        for document in db.collection(collection)
        .where(filter=firestore.FieldFilter("classId", "==", class_id))
        .stream()
    ]


sessions = references("sessions")
schedules = references("class_schedules")
enrollments = references("enrollments")
records = references("attendance_records")

print("=" * 60)
print(f"LOP {class_id}")
print("  buoi hoc:", len(sessions))
print("  lich hoc:", len(schedules))
print("  ghi danh:", len(enrollments))
print("  ban ghi diem danh:", len(records))

if records:
    raise SystemExit("LOI: lop da co ban ghi diem danh, khong xoa de bao toan du lieu")

print("=" * 60)

if input(f"Go lai ma lop {class_id} de xac nhan xoa: ").strip() != class_id:
    raise SystemExit("Da huy, chua xoa gi.")

targets = [class_ref] + schedules + sessions + enrollments

for start in range(0, len(targets), 400):
    batch = db.batch()

    for reference in targets[start:start + 400]:
        batch.delete(reference)

    batch.commit()

print("DA XOA:", len(targets), "document")