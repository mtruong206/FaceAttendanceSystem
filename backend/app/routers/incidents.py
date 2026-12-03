import logging

from datetime import datetime, timedelta, timezone

from fastapi import APIRouter, Depends, HTTPException
from fastapi.security import HTTPAuthorizationCredentials
from google.cloud import firestore

from app.auth import get_active_user, security
from app.firebase import db
from app.schemas.incident import CreateIncidentRequest


logger = logging.getLogger("uvicorn.error")

VIETNAM_TIME = timezone(timedelta(hours=7))

router = APIRouter(
    prefix="/incidents",
    tags=["Incidents"]
)

INCIDENT_TYPES = {
    "face_not_recognized": ("Không nhận diện được khuôn mặt", "medium"),
    "wrong_student": ("Điểm danh sai học sinh", "high"),
    "result_not_saved": ("Không lưu được kết quả điểm danh", "high"),
    "camera_unavailable": ("Không mở được camera", "medium"),
    "account_error": ("Lỗi đăng nhập hoặc tài khoản", "medium"),
    "other": ("Lỗi khác", "low")
}

SEVERITY_LABELS = {
    "high": "Cao",
    "medium": "Trung bình",
    "low": "Thấp"
}

STATUS_LABELS = {
    "received": "Đã tiếp nhận",
    "processing": "Đang xử lý",
    "resolved": "Đã giải quyết"
}


def get_current_reporter(
    credentials: HTTPAuthorizationCredentials | None = Depends(security)
):
    uid, decoded_token, user_data = get_active_user(credentials)

    role = user_data.get("role")

    if role not in ("student", "lecturer"):
        raise HTTPException(
            status_code=403,
            detail="Chức năng này chỉ dành cho sinh viên và giảng viên."
        )

    if role == "student":
        code = user_data.get("studentId", "")
    else:
        code = user_data.get("lecturerId", "")

    return {
        "uid": uid,
        "email": decoded_token.get("email"),
        "role": role,
        "fullName": user_data.get("fullName"),
        "code": code
    }


def to_iso(value):
    if value is None:
        return None

    return value.astimezone(timezone.utc).isoformat()


def serialize_report(data):
    incident_type = data.get("incidentType", "other")
    type_label = INCIDENT_TYPES.get(incident_type, INCIDENT_TYPES["other"])[0]
    severity = data.get("severity", "low")
    report_status = data.get("status", "received")

    return {
        "reportId": data.get("reportId"),
        "incidentType": incident_type,
        "incidentTypeLabel": type_label,
        "title": data.get("title", ""),
        "description": data.get("description", ""),
        "severity": severity,
        "severityLabel": SEVERITY_LABELS.get(severity, severity),
        "status": report_status,
        "statusLabel": STATUS_LABELS.get(report_status, report_status),
        "classId": data.get("classId"),
        "sessionId": data.get("sessionId"),
        "occurredAt": to_iso(data.get("occurredAt")),
        "createdAt": to_iso(data.get("createdAt")),
        "adminNote": data.get("adminNote")
    }

@firestore.transactional
def save_report(transaction, counter_ref, year, payload):
    snapshot = counter_ref.get(transaction=transaction)

    current = 0

    if snapshot.exists:
        current = int((snapshot.to_dict() or {}).get("count", 0))

    number = current + 1
    report_id = f"RP-{year}-{number:03d}"

    data = dict(payload)
    data["reportId"] = report_id
    data["createdAt"] = firestore.SERVER_TIMESTAMP
    data["updatedAt"] = firestore.SERVER_TIMESTAMP

    transaction.set(counter_ref, {"count": number})
    transaction.set(
        db.collection("incident_reports").document(report_id),
        data
    )

    return report_id


@router.post("", status_code=201)
def create_incident(
    request: CreateIncidentRequest,
    reporter=Depends(get_current_reporter)
):
    now = datetime.now(VIETNAM_TIME)

    occurred_at = None

    if request.occurredAt is not None:
        occurred_at = request.occurredAt

        if occurred_at.tzinfo is None:
            occurred_at = occurred_at.replace(tzinfo=VIETNAM_TIME)

        if occurred_at > now + timedelta(minutes=5):
            raise HTTPException(
                status_code=400,
                detail="Thời gian xảy ra sự cố không được ở tương lai."
            )

    session_id = request.sessionId or None
    class_id = None

    try:
        if session_id:
            session_doc = db.collection("sessions").document(session_id).get(
                timeout=10
            )

            if not session_doc.exists:
                raise HTTPException(
                    status_code=404,
                    detail="Không tìm thấy buổi học."
                )

            class_id = (session_doc.to_dict() or {}).get("classId")

        payload = {
            "incidentType": request.incidentType,
            "title": request.title,
            "description": request.description,
            "severity": INCIDENT_TYPES[request.incidentType][1],
            "status": "received",
            "reporterUid": reporter["uid"],
            "reporterRole": reporter["role"],
            "reporterName": reporter["fullName"],
            "reporterCode": reporter["code"],
            "reporterEmail": reporter["email"],
            "classId": class_id,
            "sessionId": session_id,
            "occurredAt": occurred_at
        }

        counter_ref = db.collection("counters").document(
            f"incident_reports_{now.year}"
        )

        transaction = db.transaction()
        report_id = save_report(transaction, counter_ref, now.year, payload)

        saved = db.collection("incident_reports").document(report_id).get(
            timeout=10
        )

    except HTTPException:
        raise

    except Exception as error:
        logger.error(
            "INCIDENT: create failed: %s - %s",
            type(error).__name__,
            error
        )

        raise HTTPException(
            status_code=503,
            detail="Không thể lưu báo cáo. Vui lòng thử lại."
        )

    return serialize_report(saved.to_dict() or {})


@router.get("/mine")
def list_my_incidents(reporter=Depends(get_current_reporter)):
    try:
        docs = db.collection("incident_reports").where(
            filter=firestore.FieldFilter("reporterUid", "==", reporter["uid"])
        ).stream()

        reports = [serialize_report(doc.to_dict() or {}) for doc in docs]

    except Exception as error:
        logger.error(
            "INCIDENT: list failed: %s - %s",
            type(error).__name__,
            error
        )

        raise HTTPException(
            status_code=503,
            detail="Không thể tải danh sách báo cáo."
        )

    reports.sort(key=lambda item: item["createdAt"] or "", reverse=True)

    return {
        "total": len(reports),
        "reports": reports
    }


@router.get("/{report_id}")
def get_my_incident(
    report_id: str,
    reporter=Depends(get_current_reporter)
):
    try:
        doc = db.collection("incident_reports").document(report_id).get(
            timeout=10
        )

    except Exception as error:
        logger.error(
            "INCIDENT: get failed: %s - %s",
            type(error).__name__,
            error
        )

        raise HTTPException(
            status_code=503,
            detail="Không thể tải báo cáo."
        )

    data = doc.to_dict() or {}

    if not doc.exists or data.get("reporterUid") != reporter["uid"]:
        raise HTTPException(
            status_code=404,
            detail="Không tìm thấy báo cáo."
        )

    return serialize_report(data)