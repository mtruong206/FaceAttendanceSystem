from app.firebase import db


documents = list(db.collection("face_profiles").limit(3).stream())

print("So document doc duoc:", len(documents))

for document in documents:
    print("=" * 40)
    print("document id:", document.id)

    for field, value in sorted(document.to_dict().items()):
        if isinstance(value, (list, tuple)):
            print(f"  {field} (list, {len(value)} phan tu)")
        else:
            text = str(value)

            if len(text) > 80:
                text = text[:80] + "..."

            print(f"  {field} ({type(value).__name__}): {text}")