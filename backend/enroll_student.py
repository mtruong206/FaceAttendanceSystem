from app.firebase import db


def fail(message):
    raise SystemExit("LOI: " + message)


classes = {
    document.id: document.to_dict() or {}
    for document in db.collection("classes").stream()
}

users = {
    document.id: document.to_dict() or {}
    for document in db.collection("users").stream()
}

students = {
    uid: user for uid, user in users.items() if user.get("role") == "student"
}

print("Cac lop hien co:")

for class_id, item in sorted(classes.items()):
    print(f"  {class_id} | {item.get('className')}")

class_id = input("Ma lop: ").strip()

if class_id not in classes:
    fail(f"lop {class_id} khong ton tai")

print("Cac sinh vien hien co:")

for uid, user in sorted(students.items()):
    print(f"  UID={uid} | MSSV={user.get('studentId')} | {user.get('fullName')}")

uid_text = input("UID sinh vien (cach nhau dau phay): ").strip()
uids = [item.strip() for item in uid_text.split(",") if item.strip()]

if not uids:
    fail("chua nhap UID nao")

plan = []

for uid in uids:
    if uid not in students:
        fail(f"{uid} khong phai tai khoan sinh vien trong users")

    reference = db.collection("enrollments").document(f"{class_id}_{uid}")
    existing = reference.get()

    if existing.exists and (existing.to_dict() or {}).get("status") == "active":
        print(f"BO QUA {uid}: da duoc ghi danh vao lop {class_id}")
        continue

    plan.append((uid, reference))

if not plan:
    raise SystemExit("Khong co gi can ghi.")

print("=" * 60)
print("KE HOACH GHI VAO FIRESTORE")

for uid, _ in plan:
    print(f"  enrollments/{class_id}_{uid}: {students[uid].get('fullName')}")

print("=" * 60)

if input("Ghi vao Firestore? (y/n): ").strip().lower() != "y":
    raise SystemExit("Da huy, chua ghi gi.")

for uid, reference in plan:
    reference.set(
        {"classId": class_id, "studentUid": uid, "status": "active"},
        merge=True
    )

print("DA GHI XONG:", len(plan), "ghi danh")