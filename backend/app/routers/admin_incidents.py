import logging

from fastapi import APIRouter, Depends, HTTPException
from google.cloud import firestore

from app.auth import get_current_admin
from app.firebase import db
from app.routers.incidents import serialize_report, to_iso
from app.schemas.admin_incident import UpdateIncidentRequest


logger = logging.getLogger("uvicorn.error")

router = APIRouter(
    prefix="/admin/incidents",
    tags=["Admin Incidents"]
)

VALID_STATUSES = ("received", "processing", "resolved")


def serialize_admin_report(data):
    report = serialize_report(data)

    report["reporterUid"] = data.get("reporterUid")
    report["reporterRole"] = data.get("reporterRole")
    report["reporterName"] = data.get("reporterName")
    report["reporterCode"] = data.get("reporterCode")
    report["reporterEmail"] = data.get("reporterEmail")
    report["handledByName"] = data.get("handledByName")
    report["updatedAt"] = to_iso(data.get("updatedAt"))
    report["resolvedAt"] = to_iso(data.get("resolvedAt"))

    return report


@router.get("")
def list_incidents(
    status: str | None = None,
    admin=Depends(get_current_admin)
):
    if status is not None and status not in VALID_STATUSES:
        raise HTTPException(
            status_code=400,
            detail="Trạng thái lọc không hợp lệ."
        )

    try:
        docs = list(db.collection("incident_reports").stream())

    except Exception as error:
        logger.error(
            "ADMIN INCIDENT: list failed: %s - %s",
            type(error).__name__,
            error
        )

        raise HTTPException(
            status_code=503,
            detail="Không thể tải danh sách báo cáo."
        )

    rows = [doc.to_dict() or {} for doc in docs]

    counts = {key: 0 for key in VALID_STATUSES}

    for row in rows:
        key = row.get("status", "received")

        if key in counts:
            counts[key] += 1

    if status is not None:
        rows = [row for row in rows if row.get("status", "received") == status]

    reports = [serialize_admin_report(row) for row in rows]
    reports.sort(key=lambda item: item["createdAt"] or "", reverse=True)

    return {
        "total": len(reports),
        "counts": counts,
        "reports": reports[:200]
    }


@router.get("/{report_id}")
def get_incident(
    report_id: str,
    admin=Depends(get_current_admin)
):
    try:
        doc = db.collection("incident_reports").document(report_id).get(
            timeout=10
        )

    except Exception as error:
        logger.error(
            "ADMIN INCIDENT: get failed: %s - %s",
            type(error).__name__,
            error
        )

        raise HTTPException(
            status_code=503,
            detail="Không thể tải báo cáo."
        )

    if not doc.exists:
        raise HTTPException(
            status_code=404,
            detail="Không tìm thấy báo cáo."
        )

    return serialize_admin_report(doc.to_dict() or {})


@router.put("/{report_id}")
def update_incident(
    report_id: str,
    request: UpdateIncidentRequest,
    admin=Depends(get_current_admin)
):
    ref = db.collection("incident_reports").document(report_id)

    try:
        doc = ref.get(timeout=10)

        if not doc.exists:
            raise HTTPException(
                status_code=404,
                detail="Không tìm thấy báo cáo."
            )

        updates = {
            "status": request.status,
            "handledByUid": admin["uid"],
            "handledByName": admin["fullName"],
            "updatedAt": firestore.SERVER_TIMESTAMP
        }

        if request.adminNote is not None:
            updates["adminNote"] = request.adminNote

        if request.status == "resolved":
            updates["resolvedAt"] = firestore.SERVER_TIMESTAMP
        else:
            updates["resolvedAt"] = firestore.DELETE_FIELD

        ref.update(updates)

        saved = ref.get(timeout=10)

    except HTTPException:
        raise

    except Exception as error:
        logger.error(
            "ADMIN INCIDENT: update failed: %s - %s",
            type(error).__name__,
            error
        )

        raise HTTPException(
            status_code=503,
            detail="Không thể cập nhật báo cáo. Vui lòng thử lại."
        )

    return serialize_admin_report(saved.to_dict() or {})