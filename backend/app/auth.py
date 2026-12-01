import logging

from fastapi import Depends, HTTPException, status
from fastapi.security import HTTPBearer, HTTPAuthorizationCredentials

from firebase_admin import auth as firebase_auth
from app.firebase import db


logger = logging.getLogger("uvicorn.error")

security = HTTPBearer(auto_error=False)


def get_active_user(
    credentials: HTTPAuthorizationCredentials | None
):
    if credentials is None:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Vui lòng đăng nhập để tiếp tục."
        )

    try:
        decoded_token = firebase_auth.verify_id_token(
            credentials.credentials
        )

    except Exception as error:
        logger.error(
            "AUTH: verify_id_token failed: %s - %s",
            type(error).__name__,
            error
        )

        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Token không hợp lệ hoặc đã hết hạn."
        )

    uid = decoded_token.get("uid")

    try:
        user_doc = db.collection("users").document(uid).get(timeout=10)

    except Exception as error:
        logger.error(
            "AUTH: Firestore read failed: %s - %s",
            type(error).__name__,
            error
        )

        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail="Không thể truy cập dữ liệu người dùng trên Firestore."
        )

    if not user_doc.exists:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Tài khoản chưa có hồ sơ trong hệ thống."
        )

    user_data = user_doc.to_dict() or {}

    if user_data.get("isActive") is not True:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Tài khoản đã bị vô hiệu hóa."
        )

    return uid, decoded_token, user_data


def get_current_admin(
    credentials: HTTPAuthorizationCredentials | None = Depends(security)
):
    uid, decoded_token, user_data = get_active_user(credentials)

    if user_data.get("role") != "admin":
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Bạn không có quyền thực hiện chức năng này."
        )

    return {
        "uid": uid,
        "email": decoded_token.get("email"),
        "fullName": user_data.get("fullName")
    }


def get_current_lecturer(
    credentials: HTTPAuthorizationCredentials | None = Depends(security)
):
    uid, decoded_token, user_data = get_active_user(credentials)

    if user_data.get("role") != "lecturer":
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Chức năng này chỉ dành cho giảng viên."
        )

    lecturer_id = user_data.get("lecturerId")

    if not lecturer_id:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Tài khoản giảng viên chưa có mã giảng viên."
        )

    return {
        "uid": uid,
        "email": decoded_token.get("email"),
        "fullName": user_data.get("fullName"),
        "lecturerId": lecturer_id
    }
def get_current_student(
    credentials: HTTPAuthorizationCredentials | None = Depends(security)
):
    uid, decoded_token, user_data = get_active_user(credentials)

    if user_data.get("role") != "student":
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Chức năng này chỉ dành cho sinh viên."
        )

    return {
        "uid": uid,
        "email": decoded_token.get("email"),
        "fullName": user_data.get("fullName"),
        "studentId": user_data.get("studentId", "")
    }