import base64
from pathlib import Path

from fastapi import HTTPException

from app.firebase import db
from app.routers.face import enroll_face, verify_student_face
from app.schemas.face import FaceEnrollRequest

FOLDER = Path("D:/FaceTest")
STUDENT = {
    "uid": "TEST_FACE_VERIFY",
    "email": "test@example.com",
    "fullName": "Test Face",
    "studentId": "TEST000",
}


def b64(name):
    return base64.b64encode((FOLDER / name).read_bytes()).decode("ascii")


def attempt(title, name, uid):
    try:
        score = verify_student_face(uid, b64(name))
        print(f"   {title}: KHOP, diem {score:.3f}")
    except HTTPException as error:
        print(f"   {title}: TU CHOI {error.status_code}: {error.detail}")


def main():
    try:
        enroll_face(FaceEnrollRequest(images=[b64("a2.jpg"), b64("a3.jpg"), b64("b1.jpg")]), STUDENT)
        attempt("Test 1 c1 (cung nguoi, ky vong KHOP)", "c1.jpg", STUDENT["uid"])
        attempt("Test 2 b2 (nguoi khac, ky vong tu choi)", "b2.jpg", STUDENT["uid"])
        attempt("Test 3 d1 (nguoi khac, ky vong tu choi)", "d1.jpg", STUDENT["uid"])
        attempt("Test 4 a1 (anh bi che, ky vong tu choi)", "a1.jpg", STUDENT["uid"])
        attempt("Test 5 chua dang ky, ky vong tu choi", "c1.jpg", "TEST_FACE_NO_PROFILE")
    finally:
        db.collection("face_profiles").document(STUDENT["uid"]).delete()
        print("--- Da xoa document thu TEST_FACE_VERIFY")


main()