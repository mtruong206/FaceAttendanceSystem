import sys

from google.cloud import firestore

from app.firebase import db


APPLY = "--apply" in sys.argv
REMOVE_DEMO_STUDENT = "--remove-demo-student" in sys.argv

VALID_ROLES = {"student", "lecturer", "admin"}
NEW_COURSES = {"CS201": "Cấu trúc dữ liệu"}
DEMO_STUDENT_UID = "demo-student-001"

operations = []

for document in db.collection("users").stream():
    data = document.to_dict() or {}
    bad_keys = [key for key in data if key != key.strip()]

    if not bad_keys:
        continue

    cleaned = {}

    for key, value in data.items():
        clean_key = key.strip()

        if key == clean_key or clean_key not in data:
            cleaned[clean_key] = value

    role = cleaned.get("role")
    active = cleaned.get("isActive")

    if role not in VALID_ROLES or not isinstance(active, bool):
        print(
            f"BO QUA users/{document.id}: sau khi sua van thieu role/isActive hop le "
            f"(role={role!r}, isActive={active!r})"
        )
        continue

    operations.append((
        f"users/{document.id}: doi ten truong {bad_keys} thanh {[key.strip() for key in bad_keys]} "
        f"(role={role}, isActive={active})",
        lambda ref=document.reference, payload=cleaned: ref.set(payload)
    ))

for course_id, course_name in NEW_COURSES.items():
    reference = db.collection("courses").document(course_id)

    if reference.get().exists:
        continue

    operations.append((
        f"courses/{course_id}: them mon hoc '{course_name}'",
        lambda ref=reference, cid=course_id, name=course_name: ref.set({
            "courseId": cid,
            "courseName": name,
            "isActive": True
        })
    ))

if REMOVE_DEMO_STUDENT:
    for collection_name in ("enrollments", "attendance_records"):
        documents = (
            db.collection(collection_name)
            .where(
                filter=firestore.FieldFilter("studentUid", "==", DEMO_STUDENT_UID)
            )
            .stream()
        )

        for document in documents:
            if (document.to_dict() or {}).get("isDemo") is not True:
                print(f"BO QUA {document.reference.path}: khong co isDemo = true")
                continue

            operations.append((
                f"XOA {document.reference.path}",
                lambda ref=document.reference: ref.delete()
            ))

print("=" * 60)
print("KE HOACH:", len(operations), "thao tac")

for description, _ in operations:
    print("  -", description)

if not operations:
    print("Khong co gi can sua.")
elif not APPLY:
    print("=" * 60)
    print("CHAY THU: chua ghi gi vao Firestore. Them --apply de ghi that.")
else:
    print("=" * 60)

    for description, action in operations:
        action()
        print("DA LAM:", description)