import logging

from datetime import datetime, timedelta, timezone

from fastapi import APIRouter, Depends, HTTPException
from google.api_core.exceptions import AlreadyExists
from google.cloud import firestore

from app.auth import get_current_student
from app.firebase import db
from app.routers.face import verify_student_face
from app.routers.lecturer import distance_meters, get_window_state, to_iso
from app.schemas.student import CheckInRequest


logger = logging.getLogger("uvicorn.error")

VIETNAM_TIME = timezone(timedelta(hours=7))

router = APIRouter(
    prefix="/student",
    tags=["Student"]
)


def verify_on_campus(session, request):
    campus_id = session.get("campusId")

    if not campus_id:
        raise HTTPException(
            status_code=409,
            detail="Buổi học chưa được gán cơ sở."
        )

    campus_doc = db.collection("campuses").document(campus_id).get()

    if not campus_doc.exists:
        raise HTTPException(
            status_code=409,
            detail="Không tìm thấy cơ sở của buổi học."
        )

    campus = campus_doc.to_dict() or {}

    if campus.get("isActive") is False:
        raise HTTPException(
            status_code=409,
            detail="Cơ sở này đang ngừng hoạt động."
        )

    if campus.get("locationVerified") is not True:
        raise HTTPException(
            status_code=409,
            detail="Vị trí cơ sở chưa được xác minh. Vui lòng liên hệ Admin."
        )

    center = campus.get("center")

    if center is None:
        raise HTTPException(
            status_code=409,
            detail="Cơ sở chưa có tọa độ."
        )

    max_accuracy = campus.get("maxAccuracyMeters", 50)
    radius = campus.get("radiusMeters", 100)

    if request.accuracyMeters > max_accuracy:
        raise HTTPException(
            status_code=400,
            detail=(
                f"Sai số GPS quá lớn ({round(request.accuracyMeters)} m, "
                f"tối đa {max_accuracy} m). Hãy ra nơi thoáng hơn rồi thử lại."
            )
        )

    distance = distance_meters(
        request.latitude,
        request.longitude,
        center.latitude,
        center.longitude
    )

    if distance > radius:
        raise HTTPException(
            status_code=403,
            detail=(
                f"Bạn đang cách cơ sở khoảng {round(distance)} m, "
                f"ngoài bán kính cho phép {radius} m."
            )
        )

    return distance


@router.get("/schedule")
def get_my_schedule(
    student: dict = Depends(get_current_student)
):
    try:
        enrollment_docs = (
            db.collection("enrollments")
            .where(
                filter=firestore.FieldFilter(
                    "studentUid", "==", student["uid"]
                )
            )
            .stream()
        )

        class_ids = []

        for enrollment_doc in enrollment_docs:
            enrollment = enrollment_doc.to_dict() or {}
            class_id = enrollment.get("classId")

            if enrollment.get("status") == "active" and class_id:
                class_ids.append(class_id)

        now = datetime.now(timezone.utc)
        entries = []

        for class_id in class_ids:
            class_doc = db.collection("classes").document(class_id).get()

            if not class_doc.exists:
                continue

            class_data = class_doc.to_dict() or {}

            if class_data.get("isActive") is False:
                continue

            class_name = class_data.get("className", class_id)

            session_docs = (
                db.collection("sessions")
                .where(
                    filter=firestore.FieldFilter("classId", "==", class_id)
                )
                .stream()
            )

            for session_doc in session_docs:
                entries.append((
                    session_doc.id,
                    class_id,
                    class_name,
                    session_doc.to_dict() or {}
                ))

        records = {}

        if entries:
            references = [
                db.collection("attendance_records").document(
                    f"{session_id}_{student['uid']}"
                )
                for session_id, _, _, _ in entries
            ]

            for snapshot in db.get_all(references):
                if snapshot.exists:
                    records[snapshot.id] = snapshot.to_dict() or {}

        sessions = []

        for session_id, class_id, class_name, data in entries:
            record = records.get(f"{session_id}_{student['uid']}")
            window_state = get_window_state(data, now)
            session_status = data.get("status", "scheduled")

            sessions.append({
                "sessionId": session_id,
                "classId": class_id,
                "className": class_name,
                "weekNumber": data.get("weekNumber"),
                "room": data.get("room", ""),
                "mode": data.get("mode", ""),
                "status": session_status,
                "startAt": to_iso(data.get("startAt")),
                "endAt": to_iso(data.get("endAt")),
                "checkInOpensAt": to_iso(data.get("checkInOpensAt")),
                "lateAfter": to_iso(data.get("lateAfter")),
                "checkInClosesAt": to_iso(data.get("checkInClosesAt")),
                "windowState": window_state,
                "attendanceStatus": record.get("status") if record else None,
                "checkedInAt": (
                    to_iso(record.get("checkedInAt")) if record else None
                ),
                "canCheckIn": (
                    session_status == "open"
                    and window_state == "active"
                    and record is None
                )
            })

        sessions.sort(key=lambda item: item["startAt"] or "")

        return {
            "success": True,
            "total": len(sessions),
            "sessions": sessions
        }

    except HTTPException:
        raise

    except Exception:
        logger.exception("STUDENT: get schedule failed")

        raise HTTPException(
            status_code=500,
            detail="Không thể lấy lịch học."
        )


@router.post("/sessions/{session_id}/check-in")
def check_in(
    session_id: str,
    request: CheckInRequest,
    student: dict = Depends(get_current_student)
):
    try:
        session_doc = db.collection("sessions").document(session_id).get()

        if not session_doc.exists:
            raise HTTPException(
                status_code=404,
                detail="Không tìm thấy buổi học."
            )

        session = session_doc.to_dict() or {}
        class_id = session.get("classId", "")

        enrollment_docs = list(
            db.collection("enrollments")
            .where(filter=firestore.FieldFilter("classId", "==", class_id))
            .where(filter=firestore.FieldFilter("studentUid", "==", student["uid"]))
            .limit(1)
            .stream()
        )

        if (
            not enrollment_docs
            or (enrollment_docs[0].to_dict() or {}).get("status") != "active"
        ):
            raise HTTPException(
                status_code=403,
                detail="Bạn không thuộc lớp học của buổi này."
            )

        if session.get("status") != "open":
            raise HTTPException(
                status_code=409,
                detail="Giảng viên chưa mở điểm danh cho buổi học này."
            )

        now = datetime.now(timezone.utc)
        window_state = get_window_state(session, now)

        if window_state == "upcoming":
            raise HTTPException(
                status_code=400,
                detail="Chưa đến giờ điểm danh của buổi học này."
            )

        if window_state == "ended":
            raise HTTPException(
                status_code=400,
                detail="Đã quá giờ điểm danh của buổi học này."
            )

        if request.isMockLocation:
            raise HTTPException(
                status_code=403,
                detail="Phát hiện ứng dụng giả lập vị trí. Hãy tắt vị trí giả để điểm danh."
            )

        distance = None

        if session.get("requiresStudentOnCampus", True):
            distance = verify_on_campus(session, request)

        face_score = None

        if request.faceImage:
            face_score = verify_student_face(student["uid"], request.faceImage)
        elif session.get("requiresFace", False):
            raise HTTPException(
                status_code=400,
                detail="Buổi học này yêu cầu xác thực khuôn mặt."
            )

        late_after = session.get("lateAfter")
        status = "present"
        late_minutes = 0

        if late_after and now > late_after:
            status = "late"
            late_minutes = max(1, int((now - late_after).total_seconds() // 60))

        record_ref = db.collection("attendance_records").document(
            f"{session_id}_{student['uid']}"
        )

        try:
            record_ref.create({
                "sessionId": session_id,
                "classId": class_id,
                "studentUid": student["uid"],
                "status": status,
                "lateMinutes": late_minutes,
                "method": "face" if face_score is not None else "gps",
                "mode": session.get("mode", ""),
                "verified": face_score is not None,
                "locationVerified": distance is not None,
                "distanceMeters": (
                    round(distance, 1) if distance is not None else None
                ),
                "accuracyMeters": request.accuracyMeters,
                "faceScore": (
                    round(face_score, 3) if face_score is not None else None
                ),
                "checkedInAt": now,
                "createdAt": now,
                "sessionStartAt": session.get("startAt"),
                "monthKey": now.astimezone(VIETNAM_TIME).strftime("%Y-%m")
            })

        except AlreadyExists:
            raise HTTPException(
                status_code=409,
                detail="Bạn đã điểm danh buổi học này rồi."
            )

        return {
            "success": True,
            "message": (
                "Điểm danh thành công." if status == "present"
                else f"Điểm danh thành công, bạn đi trễ {late_minutes} phút."
            ),
            "sessionId": session_id,
            "attendanceStatus": status,
            "lateMinutes": late_minutes,
            "checkedInAt": now.isoformat()
        }

    except HTTPException:
        raise

    except Exception:
        logger.exception("STUDENT: check-in failed")

        raise HTTPException(
            status_code=500,
            detail="Không thể điểm danh."
        )