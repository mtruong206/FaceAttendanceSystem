import logging
import os

from datetime import datetime, timezone

import requests

from fastapi import APIRouter, Depends, HTTPException, status
from fastapi.security import HTTPBearer, HTTPAuthorizationCredentials

from firebase_admin import auth as firebase_auth
from app.firebase import db
from app.schemas.password import ChangePasswordRequest


logger = logging.getLogger("auth")

router = APIRouter(
    prefix="/auth",
    tags=["Authentication"]
)

security = HTTPBearer(auto_error=False)

WRONG_PASSWORD_ERRORS = {
    "INVALID_PASSWORD",
    "INVALID_LOGIN_CREDENTIALS"
}


def authenticate_user(
    credentials: HTTPAuthorizationCredentials | None
):
    logger.info("AUTH STEP 1: Checking Bearer Token")

    if credentials is None:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Vui lòng đăng nhập để tiếp tục."
        )

    token = credentials.credentials

    try:
        logger.info("AUTH STEP 2: Verifying Firebase ID Token")

        decoded_token = firebase_auth.verify_id_token(token)

        uid = decoded_token.get("uid")

        if not uid:
            raise HTTPException(
                status_code=status.HTTP_401_UNAUTHORIZED,
                detail="Token không chứa UID hợp lệ."
            )

        logger.info("AUTH STEP 2 SUCCESS: Firebase Token verified")

    except HTTPException:
        raise

    except Exception:
        logger.exception("AUTH ERROR: Firebase Token verification failed")

        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Token không hợp lệ hoặc đã hết hạn."
        )

    try:
        logger.info("AUTH STEP 3: Reading Firestore user profile")

        user_doc = (
            db.collection("users")
            .document(uid)
            .get(timeout=10)
        )

        logger.info("AUTH STEP 3 SUCCESS: Firestore response received")

    except Exception:
        logger.exception("AUTH ERROR: Firestore query failed")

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

    logger.info("AUTH STEP 4: Checking account status")

    if user_data.get("isActive") is not True:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Tài khoản đã bị vô hiệu hóa."
        )

    role = user_data.get("role")

    if role not in ["student", "lecturer", "admin"]:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Vai trò tài khoản không hợp lệ."
        )

    logger.info("AUTH SUCCESS: User verified, role=%s", role)

    return uid, decoded_token, user_data


@router.get("/me")
def get_current_user(
    credentials: HTTPAuthorizationCredentials | None = Depends(security)
):
    uid, decoded_token, user_data = authenticate_user(credentials)

    return {
        "success": True,
        "message": "Xác thực tài khoản thành công!",
        "user": {
            "uid": uid,
            "email": decoded_token.get("email"),
            "fullName": user_data.get("fullName", ""),
            "role": user_data.get("role"),
            "isActive": True,
            "studentId": user_data.get("studentId", ""),
            "lecturerId": user_data.get("lecturerId", ""),
            "mustChangePassword": user_data.get("mustChangePassword") is True
        }
    }


@router.post("/change-password")
def change_password(
    request: ChangePasswordRequest,
    credentials: HTTPAuthorizationCredentials | None = Depends(security)
):
    uid, decoded_token, user_data = authenticate_user(credentials)

    if request.currentPassword == request.newPassword:
        raise HTTPException(
            status_code=422,
            detail="Mật khẩu mới phải khác mật khẩu hiện tại."
        )

    has_letter = any(char.isalpha() for char in request.newPassword)
    has_digit = any(char.isdigit() for char in request.newPassword)

    if not (has_letter and has_digit):
        raise HTTPException(
            status_code=422,
            detail="Mật khẩu mới phải có cả chữ và số."
        )

    email = decoded_token.get("email")

    if not email:
        raise HTTPException(
            status_code=400,
            detail="Tài khoản không có email để xác minh."
        )

    api_key = os.getenv("FIREBASE_WEB_API_KEY")

    if not api_key:
        logger.error("CHANGE PASSWORD: FIREBASE_WEB_API_KEY is not set")

        raise HTTPException(
            status_code=500,
            detail="Backend chưa cấu hình FIREBASE_WEB_API_KEY."
        )

    try:
        response = requests.post(
            "https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword",
            params={"key": api_key},
            json={
                "email": email,
                "password": request.currentPassword,
                "returnSecureToken": False
            },
            timeout=15
        )

    except requests.RequestException:
        logger.exception("CHANGE PASSWORD: cannot reach Firebase")

        raise HTTPException(
            status_code=503,
            detail="Không thể kết nối dịch vụ xác thực."
        )

    if response.status_code != 200:
        try:
            error_message = response.json().get("error", {}).get("message", "")
        except ValueError:
            error_message = ""

        if error_message in WRONG_PASSWORD_ERRORS:
            raise HTTPException(
                status_code=400,
                detail="Mật khẩu hiện tại không đúng."
            )

        if error_message.startswith("TOO_MANY_ATTEMPTS_TRY_LATER"):
            raise HTTPException(
                status_code=429,
                detail="Thử sai quá nhiều lần. Vui lòng thử lại sau."
            )

        logger.error(
            "CHANGE PASSWORD: verify current password failed: %s",
            error_message
        )

        raise HTTPException(
            status_code=502,
            detail="Không thể xác minh mật khẩu hiện tại."
        )

    try:
        firebase_auth.update_user(
            uid,
            password=request.newPassword
        )

        firebase_auth.revoke_refresh_tokens(uid)

    except Exception:
        logger.exception("CHANGE PASSWORD: update_user failed")

        raise HTTPException(
            status_code=500,
            detail="Không thể đổi mật khẩu."
        )

    try:
        db.collection("users").document(uid).update({
            "mustChangePassword": False,
            "passwordChangedAt": datetime.now(timezone.utc)
        })

    except Exception:
        logger.exception("CHANGE PASSWORD: Firestore update failed")

        raise HTTPException(
            status_code=500,
            detail="Mật khẩu đã được đổi nhưng chưa cập nhật được trạng thái. Hãy đăng nhập lại bằng mật khẩu mới."
        )

    return {
        "success": True,
        "message": "Đổi mật khẩu thành công. Vui lòng đăng nhập lại."
    }