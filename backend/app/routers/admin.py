import hashlib
import secrets
import string


from datetime import datetime, timedelta, timezone

from fastapi import APIRouter, Depends, HTTPException
from firebase_admin import auth as firebase_auth
from google.api_core.exceptions import AlreadyExists
from google.cloud import firestore

from app.auth import get_current_admin
from app.firebase import db
from app.schemas.account import CreateAccountRequest
from app.schemas.registration import CreateRegistrationCodeRequest



router = APIRouter(
    prefix="/admin",
    tags=["Admin"]
)


@router.post("/registration-codes")
def create_registration_code(
    request: CreateRegistrationCodeRequest,
    admin: dict = Depends(get_current_admin)
):
    if request.role == "student":
        if not request.studentId:
            raise HTTPException(
                status_code=422,
                detail="Sinh viên phải có studentId."
            )

        if request.lecturerId:
            raise HTTPException(
                status_code=422,
                detail="Sinh viên không được có lecturerId."
            )

    elif request.role == "lecturer":
        if not request.lecturerId:
            raise HTTPException(
                status_code=422,
                detail="Giảng viên phải có lecturerId."
            )

        if request.studentId:
            raise HTTPException(
                status_code=422,
                detail="Giảng viên không được có studentId."
            )

    raw_code = secrets.token_urlsafe(24)

    code_hash = hashlib.sha256(
        raw_code.encode("utf-8")
    ).hexdigest()

    now = datetime.now(timezone.utc)

    expires_at = now + timedelta(
        hours=request.expiresInHours
    )

    code_data = {
        "codeHash": code_hash,
        "role": request.role,
        "fullName": request.fullName,
        "email": str(request.email),
        "isUsed": False,
        "status": "available",
        "expiresAt": expires_at,
        "createdAt": now,
        "createdBy": admin["uid"]
    }

    if request.role == "student":
        code_data["studentId"] = request.studentId

    if request.role == "lecturer":
        code_data["lecturerId"] = request.lecturerId

    try:
        db.collection("registration_codes").document(
            code_hash
        ).create(code_data)

    except AlreadyExists:
        raise HTTPException(
            status_code=500,
            detail="Không thể tạo mã đăng ký. Vui lòng thử lại."
        )

    except Exception:
        raise HTTPException(
            status_code=500,
            detail="Lỗi khi lưu mã đăng ký."
        )

    return {
        "success": True,
        "message": "Tạo mã đăng ký thành công.",
        "registrationCode": raw_code,
        "role": request.role,
        "fullName": request.fullName,
        "email": str(request.email),
        "expiresAt": expires_at.isoformat()
    }


@router.get("/registration-codes")
def get_registration_codes(
    admin: dict = Depends(get_current_admin)
):
    now = datetime.now(timezone.utc)

    try:
        documents = (
            db.collection("registration_codes")
            .order_by(
                "createdAt",
                direction=firestore.Query.DESCENDING
            )
            .limit(100)
            .stream()
        )

        results = []

        for document in documents:
            data = document.to_dict()

            expires_at = data.get("expiresAt")
            is_used = data.get("isUsed", False)
            saved_status = data.get("status", "available")

            if is_used:
                status = "used"

            elif saved_status == "revoked":
                status = "revoked"

            elif expires_at and expires_at <= now:
                status = "expired"

            else:
                status = "available"

            results.append({
                "codeId": document.id,
                "role": data.get("role"),
                "fullName": data.get("fullName"),
                "email": data.get("email"),
                "studentId": data.get("studentId"),
                "lecturerId": data.get("lecturerId"),
                "status": status,
                "isUsed": is_used,
                "expiresAt": (
                    expires_at.isoformat()
                    if expires_at else None
                ),
                "createdAt": (
                    data.get("createdAt").isoformat()
                    if data.get("createdAt") else None
                )
            })

        return {
            "success": True,
            "total": len(results),
            "registrationCodes": results
        }

    except Exception:
        raise HTTPException(
            status_code=500,
            detail="Không thể lấy danh sách mã đăng ký."
        )


@router.delete("/registration-codes/{code_id}")
def revoke_registration_code(
    code_id: str,
    admin: dict = Depends(get_current_admin)
):
    document_ref = (
        db.collection("registration_codes")
        .document(code_id)
    )

    transaction = db.transaction()

    @firestore.transactional
    def revoke_transaction(transaction):
        snapshot = document_ref.get(
            transaction=transaction
        )

        if not snapshot.exists:
            raise HTTPException(
                status_code=404,
                detail="Không tìm thấy mã đăng ký."
            )

        data = snapshot.to_dict()

        if data.get("isUsed", False):
            raise HTTPException(
                status_code=400,
                detail="Không thể thu hồi mã đã được sử dụng."
            )

        if data.get("status") == "revoked":
            raise HTTPException(
                status_code=400,
                detail="Mã đăng ký đã được thu hồi."
            )

        expires_at = data.get("expiresAt")
        now = datetime.now(timezone.utc)

        if expires_at and expires_at <= now:
            raise HTTPException(
                status_code=400,
                detail="Không thể thu hồi mã đã hết hạn."
            )

        transaction.update(
            document_ref,
            {
                "status": "revoked",
                "revokedAt": now,
                "revokedBy": admin["uid"]
            }
        )

        return True

    try:
        revoke_transaction(transaction)

        return {
            "success": True,
            "message": "Thu hồi mã đăng ký thành công."
        }

    except HTTPException:
        raise

    except Exception:
        raise HTTPException(
            status_code=500,
            detail="Lỗi khi thu hồi mã đăng ký."
        )


@router.get("/me")
def get_admin_profile(
    admin: dict = Depends(get_current_admin)
):
    return {
        "success": True,
        "message": "Xác thực Admin thành công!",
        "user": admin
    }


def generate_temporary_password(length: int = 12) -> str:
    alphabet = string.ascii_letters + string.digits

    while True:
        password = "".join(
            secrets.choice(alphabet) for _ in range(length)
        )

        if (
            any(char.islower() for char in password)
            and any(char.isupper() for char in password)
            and any(char.isdigit() for char in password)
        ):
            return password


@router.post("/accounts")
def create_account(
    request: CreateAccountRequest,
    admin: dict = Depends(get_current_admin)
):
    if request.role == "student":
        if not request.studentId:
            raise HTTPException(
                status_code=422,
                detail="Sinh viên phải có studentId."
            )

        if request.lecturerId:
            raise HTTPException(
                status_code=422,
                detail="Sinh viên không được có lecturerId."
            )

        id_field = "studentId"
        id_value = request.studentId

    else:
        if not request.lecturerId:
            raise HTTPException(
                status_code=422,
                detail="Giảng viên phải có lecturerId."
            )

        if request.studentId:
            raise HTTPException(
                status_code=422,
                detail="Giảng viên không được có studentId."
            )

        id_field = "lecturerId"
        id_value = request.lecturerId

    try:
        duplicated = list(
            db.collection("users")
            .where(filter=firestore.FieldFilter(id_field, "==", id_value))
            .limit(1)
            .stream()
        )

    except Exception:
        raise HTTPException(
            status_code=500,
            detail="Không thể kiểm tra mã định danh."
        )

    if duplicated:
        raise HTTPException(
            status_code=409,
            detail=f"Mã {id_value} đã có tài khoản."
        )

    temporary_password = generate_temporary_password()

    try:
        user_record = firebase_auth.create_user(
            email=str(request.email),
            password=temporary_password,
            display_name=request.fullName
        )

    except firebase_auth.EmailAlreadyExistsError:
        raise HTTPException(
            status_code=409,
            detail="Email này đã có tài khoản."
        )

    except Exception:
        raise HTTPException(
            status_code=500,
            detail="Không thể tạo tài khoản đăng nhập."
        )

    now = datetime.now(timezone.utc)

    user_data = {
        "fullName": request.fullName,
        "email": str(request.email),
        "role": request.role,
        "isActive": True,
        "mustChangePassword": True,
        "createdAt": now,
        "createdBy": admin["uid"],
        id_field: id_value
    }

    try:
        db.collection("users").document(user_record.uid).set(user_data)

    except Exception:
        firebase_auth.delete_user(user_record.uid)

        raise HTTPException(
            status_code=500,
            detail="Không thể lưu hồ sơ người dùng."
        )

    return {
        "success": True,
        "message": "Tạo tài khoản thành công.",
        "uid": user_record.uid,
        "role": request.role,
        "fullName": request.fullName,
        "email": str(request.email),
        id_field: id_value,
        "temporaryPassword": temporary_password
    }


@router.post("/accounts/{uid}/reset-password")
def reset_temporary_password(
    uid: str,
    admin: dict = Depends(get_current_admin)
):
    user_ref = db.collection("users").document(uid)

    try:
        snapshot = user_ref.get()

    except Exception:
        raise HTTPException(
            status_code=500,
            detail="Không thể đọc hồ sơ người dùng."
        )

    if not snapshot.exists:
        raise HTTPException(
            status_code=404,
            detail="Không tìm thấy tài khoản."
        )

    user_data = snapshot.to_dict() or {}

    if user_data.get("role") not in ["student", "lecturer"]:
        raise HTTPException(
            status_code=403,
            detail="Chỉ cấp lại mật khẩu cho sinh viên hoặc giảng viên."
        )

    temporary_password = generate_temporary_password()

    try:
        firebase_auth.update_user(
            uid,
            password=temporary_password
        )

        firebase_auth.revoke_refresh_tokens(uid)

    except firebase_auth.UserNotFoundError:
        raise HTTPException(
            status_code=404,
            detail="Tài khoản đăng nhập không tồn tại."
        )

    except Exception:
        raise HTTPException(
            status_code=500,
            detail="Không thể cấp lại mật khẩu."
        )

    user_ref.update({
        "mustChangePassword": True,
        "passwordResetAt": datetime.now(timezone.utc),
        "passwordResetBy": admin["uid"]
    })

    return {
        "success": True,
        "message": "Cấp lại mật khẩu tạm thành công.",
        "uid": uid,
        "temporaryPassword": temporary_password
    }