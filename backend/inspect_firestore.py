from app.firebase import db


COLLECTIONS = [
    "classes",
    "sessions",
    "enrollments",
    "class_schedules",
    "attendance_records",
    "teacher_presence",
    "campuses"
]

for name in COLLECTIONS:
    print("=" * 50)
    print("COLLECTION:", name)

    documents = list(db.collection(name).limit(1).stream())

    if not documents:
        print("(trong)")
        continue

    document = documents[0]
    print("document id:", document.id)

    for field, value in sorted(document.to_dict().items()):
        text = str(value)

        if len(text) > 80:
            text = text[:80] + "..."

        print(f"  {field} ({type(value).__name__}): {text}")