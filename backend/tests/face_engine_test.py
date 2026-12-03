import sys
from pathlib import Path

from app import face_engine


def main():
    paths = sys.argv[1:]
    if len(paths) < 2:
        print("Cách dùng: python face_engine_test.py anh1.jpg anh2.jpg [anh3.jpg ...]")
        return

    loaded = []
    for path in paths:
        try:
            image = face_engine.decode_image(Path(path).read_bytes())
            embedding = face_engine.extract_embedding(image)
            loaded.append((path, embedding))
            print(f"OK   {path}")
        except face_engine.FaceError as error:
            print(f"LOI  {path}: {error.message} ({error.code})")
        except FileNotFoundError:
            print(f"LOI  {path}: không tìm thấy file")

    print()
    for i in range(len(loaded)):
        for j in range(i + 1, len(loaded)):
            score = face_engine.cosine_similarity(loaded[i][1], loaded[j][1])
            verdict = "CUNG NGUOI" if face_engine.is_match(score) else "KHAC NGUOI"
            print(f"{score:.3f}  {verdict}  |  {Path(loaded[i][0]).name}  vs  {Path(loaded[j][0]).name}")


main()