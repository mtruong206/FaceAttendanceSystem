import base64
import binascii
import logging

import numpy as np
from fastapi import APIRouter, Depends, HTTPException
from google.cloud import firestore

from app import face_engine
from app.auth import get_current_student
from app.firebase import db
from app.schemas.face import FaceEnrollRequest


logger = logging.getLogger("uvicorn.error")

MAX_IMAGE_BYTES = 4 * 1024 * 1024
MODEL_VERSION = "yunet-2023mar+sface-2021dec"

router = APIRouter(
    prefix="/student/face",
    tags=["Student Face"]
)


def decode_base64_image(value: str, position: int) -> bytes:
    text = "".join(value.split())
    if text.startswith("data:") and "," in text:
        text = text.split(",", 1)[1]
    try:
        data = base64.b64decode(text, validate=True)
    except (binascii.Error, ValueError):
        raise HTTPException(
            status_code=422,
            detail=f"Ảnh {position}: dữ liệu ảnh không hợp lệ."
        )
    if len(data) > MAX_IMAGE_BYTES:
        raise HTTPException(
            status_code=413,
            detail=f"Ảnh {position}: dung lượng quá lớn (tối đa 4 MB)."
        )
    return data


def verify_student_face(student_uid: str, image_b64: str) -> float:
    snapshot = db.collection("face_profiles").document(student_uid).get()
    data = snapshot.to_dict() if snapshot.exists else None

    if not data or not data.get("embeddingReady") or not data.get("embedding"):
        raise HTTPException(
            status_code=409,
            detail="Bạn chưa đăng ký khuôn mặt. Hãy đăng ký trước khi điểm danh."
        )

    raw = decode_base64_image(image_b64, 1)

    try:
        image = face_engine.decode_image(raw)
        probe = face_engine.extract_embedding(image)
    except face_engine.FaceError as error:
        raise HTTPException(status_code=422, detail=error.message)

    stored = np.array(data["embedding"], dtype=np.float32)
    score = face_engine.cosine_similarity(probe, stored)
    logger.info("FACE: verify uid=%s score=%.3f", student_uid, score)

    if not face_engine.is_match(score):
        raise HTTPException(
            status_code=403,
            detail="Khuôn mặt không khớp với hồ sơ đã đăng ký."
        )

    return score


@router.post("/enroll")
def enroll_face(
    request: FaceEnrollRequest,
    student: dict = Depends(get_current_student)
):
    embeddings = []

    for position, value in enumerate(request.images, start=1):
        data = decode_base64_image(value, position)
        try:
            image = face_engine.decode_image(data)
            embeddings.append(face_engine.extract_embedding(image))
        except face_engine.FaceError as error:
            raise HTTPException(
                status_code=422,
                detail=f"Ảnh {position}: {error.message}"
            )

    for first in range(len(embeddings)):
        for second in range(first + 1, len(embeddings)):
            score = face_engine.cosine_similarity(
                embeddings[first], embeddings[second]
            )
            if not face_engine.is_match(score):
                raise HTTPException(
                    status_code=422,
                    detail=(
                        f"Ảnh {first + 1} và ảnh {second + 1} không giống cùng một người. "
                        "Hãy chụp lại, chỉ một người trong khung hình."
                    )
                )

    profile = face_engine.mean_embedding(embeddings)

    try:
        db.collection("face_profiles").document(student["uid"]).set(
            {
                "userId": student["uid"],
                "studentId": student.get("studentId", ""),
                "role": "student",
                "isDemo": False,
                "embedding": [float(value) for value in profile],
                "embeddingReady": True,
                "enrollmentStatus": "registered",
                "photoCount": len(embeddings),
                "modelVersion": MODEL_VERSION,
                "enrolledAt": firestore.SERVER_TIMESTAMP,
            },
            merge=True
        )
    except Exception as error:
        logger.error("FACE: Firestore write failed: %s", error)
        raise HTTPException(
            status_code=500,
            detail="Không thể lưu dữ liệu khuôn mặt."
        )

    return {
        "enrolled": True,
        "photoCount": len(embeddings),
        "message": "Đăng ký khuôn mặt thành công."
    }


@router.get("/status")
def face_status(student: dict = Depends(get_current_student)):
    snapshot = db.collection("face_profiles").document(student["uid"]).get()

    if not snapshot.exists:
        return {
            "enrolled": False,
            "status": "not_registered",
            "photoCount": 0,
            "enrolledAt": None
        }

    data = snapshot.to_dict() or {}
    enrolled_at = data.get("enrolledAt")

    return {
        "enrolled": bool(data.get("embeddingReady")),
        "status": data.get("enrollmentStatus", "not_registered"),
        "photoCount": int(data.get("photoCount", 0)),
        "enrolledAt": enrolled_at.isoformat() if enrolled_at else None
    }