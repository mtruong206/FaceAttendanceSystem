import logging
import math

from datetime import datetime, timezone

from fastapi import APIRouter, Depends, HTTPException
from google.cloud import firestore

from app.auth import get_current_lecturer
from app.firebase import db
from app.schemas.lecturer import OpenSessionRequest


logger = logging.getLogger("uvicorn.error")

router = APIRouter(
    prefix="/lecturer",
    tags=["Lecturer"]
)


def to_iso(value):
    return value.isoformat() if value else None


def distance_meters(lat1, lon1, lat2, lon2):
    earth_radius = 6371000

    phi1 = math.radians(lat1)
    phi2 = math.radians(lat2)
    delta_phi = math.radians(lat2 - lat1)
    delta_lambda = math.radians(lon2 - lon1)

    a = (
        math.sin(delta_phi / 2) ** 2
        + math.cos(phi1) * math.cos(phi2) * math.sin(delta_lambda / 2) ** 2
    )

    return 2 * earth_radius * math.asin(math.sqrt(a))


def get_window_state(data, now):
    opens_at = data.get("checkInOpensAt")
    closes_at = data.get("checkInClosesAt")

    if opens_at and now < opens_at:
        return "upcoming"

    if closes_at and now > closes_at:
        return "ended"

    return "active"


def get_owned_class(class_id, lecturer):
    snapshot = db.collection("classes").document(class_id).get()

    if not snapshot.exists:
        raise HTTPException(
            status_code=404,
            detail="Không tìm thấy lớp học."
        )

    data = snapshot.to_dict() or {}

    if data.get("lecturerId") != lecturer["lecturerId"]:
        raise HTTPException(
            status_code=403,
            detail="Bạn không phụ trách lớp học này."
        )

    return data


def get_owned_session(session_id, lecturer):
    session_ref = db.collection("sessions").document(session_id)
    snapshot = session_ref.get()

    if not snapshot.exists:
        raise HTTPException(
            status_code=404,
            detail="Không tìm thấy buổi học."
        )

    data = snapshot.to_dict() or {}

    if data.get("lecturerId") != lecturer["lecturerId"]:
        raise HTTPException(
            status_code=403,
            detail="Bạn không phụ trách buổi học này."
        )

    return session_ref, data


@router.get("/classes")
def get_my_classes(
    lecturer: dict = Depends(get_current_lecturer)
):
    try:
        class_docs = list(
            db.collection("classes")
            .where(
                filter=firestore.FieldFilter(
                    "lecturerId", "==", lecturer["lecturerId"]
                )
            )
            .stream()
        )

        results = []

        for class_doc in class_docs:
            data = class_doc.to_dict() or {}

            if data.get("isActive") is False:
                continue

            course_id = data.get("courseId", "")
            course_name = ""

            if course_id:
                course_doc = (
                    db.collection("courses").document(course_id).get()
                )

                if course_doc.exists:
                    course_name = (
                        course_doc.to_dict() or {}
                    ).get("courseName", "")

            enrollment_docs = (
                db.collection("enrollments")
                .where(
                    filter=firestore.FieldFilter(
                        "classId", "==", class_doc.id
                    )
                )
                .stream()
            )

            student_count = sum(
                1 for enrollment_doc in enrollment_docs
                if (enrollment_doc.to_dict() or {}).get("status") == "active"
            )

            results.append({
                "classId": data.get("classId", class_doc.id),
                "className": data.get("className", ""),
                "courseId": course_id,
                "courseName": course_name,
                "semester": data.get("semester", ""),
                "studentCount": student_count
            })

        results.sort(key=lambda item: item["className"].lower())

        return {
            "success": True,
            "total": len(results),
            "classes": results
        }

    except HTTPException:
        raise

    except Exception:
        logger.exception("LECTURER: get classes failed")

        raise HTTPException(
            status_code=500,
            detail="Không thể lấy danh sách lớp học."
        )


@router.get("/classes/{class_id}/students")
def get_class_students(
    class_id: str,
    lecturer: dict = Depends(get_current_lecturer)
):
    try:
        get_owned_class(class_id, lecturer)

        enrollment_docs = (
            db.collection("enrollments")
            .where(
                filter=firestore.FieldFilter("classId", "==", class_id)
            )
            .stream()
        )

        student_uids = []

        for enrollment_doc in enrollment_docs:
            enrollment = enrollment_doc.to_dict() or {}

            if (
                enrollment.get("status") == "active"
                and enrollment.get("studentUid")
            ):
                student_uids.append(enrollment["studentUid"])

        profiles = {}

        if student_uids:
            references = [
                db.collection("users").document(uid)
                for uid in student_uids
            ]

            for snapshot in db.get_all(references):
                if snapshot.exists:
                    profiles[snapshot.id] = snapshot.to_dict() or {}

        students = []

        for uid in student_uids:
            profile = profiles.get(uid)

            students.append({
                "studentUid": uid,
                "fullName": profile.get("fullName", "") if profile else "",
                "email": profile.get("email", "") if profile else "",
                "studentId": profile.get("studentId", "") if profile else "",
                "hasProfile": profile is not None
            })

        students.sort(
            key=lambda item: (item["fullName"] or item["studentUid"]).lower()
        )

        return {
            "success": True,
            "total": len(students),
            "students": students
        }

    except HTTPException:
        raise

    except Exception:
        logger.exception("LECTURER: get students failed")

        raise HTTPException(
            status_code=500,
            detail="Không thể lấy danh sách sinh viên."
        )


@router.get("/classes/{class_id}/sessions")
def get_class_sessions(
    class_id: str,
    lecturer: dict = Depends(get_current_lecturer)
):
    try:
        get_owned_class(class_id, lecturer)

        session_docs = (
            db.collection("sessions")
            .where(
                filter=firestore.FieldFilter("classId", "==", class_id)
            )
            .stream()
        )

        now = datetime.now(timezone.utc)
        sessions = []

        for session_doc in session_docs:
            data = session_doc.to_dict() or {}

            sessions.append({
                "sessionId": session_doc.id,
                "weekNumber": data.get("weekNumber"),
                "room": data.get("room", ""),
                "mode": data.get("mode", ""),
                "status": data.get("status", "scheduled"),
                "startAt": to_iso(data.get("startAt")),
                "endAt": to_iso(data.get("endAt")),
                "checkInOpensAt": to_iso(data.get("checkInOpensAt")),
                "lateAfter": to_iso(data.get("lateAfter")),
                "checkInClosesAt": to_iso(data.get("checkInClosesAt")),
                "windowState": get_window_state(data, now)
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
        logger.exception("LECTURER: get sessions failed")

        raise HTTPException(
            status_code=500,
            detail="Không thể lấy danh sách buổi học."
        )


@router.post("/sessions/{session_id}/open")
def open_attendance(
    session_id: str,
    request: OpenSessionRequest,
    lecturer: dict = Depends(get_current_lecturer)
):
    try:
        session_ref, session = get_owned_session(session_id, lecturer)

        current_status = session.get("status", "scheduled")

        if current_status == "open":
            raise HTTPException(
                status_code=409,
                detail="Buổi học này đang mở điểm danh."
            )

        if current_status != "scheduled":
            raise HTTPException(
                status_code=409,
                detail="Buổi học này không thể mở điểm danh."
            )

        now = datetime.now(timezone.utc)
        window_state = get_window_state(session, now)

        if window_state == "upcoming":
            raise HTTPException(
                status_code=400,
                detail="Chưa đến giờ mở điểm danh của buổi học này."
            )

        if window_state == "ended":
            raise HTTPException(
                status_code=400,
                detail="Đã quá giờ điểm danh của buổi học này."
            )

        other_open = list(
            db.collection("sessions")
            .where(
                filter=firestore.FieldFilter(
                    "lecturerId", "==", lecturer["lecturerId"]
                )
            )
            .where(filter=firestore.FieldFilter("status", "==", "open"))
            .limit(1)
            .stream()
        )

        if other_open and other_open[0].id != session_id:
            raise HTTPException(
                status_code=409,
                detail="Bạn đang mở điểm danh ở một buổi học khác. Hãy đóng buổi đó trước."
            )

        presence = None

        if session.get("requiresTeacherOnCampus", True):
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

            presence = {
                "sessionId": session_id,
                "lecturerId": lecturer["lecturerId"],
                "lecturerUid": lecturer["uid"],
                "campusId": campus_id,
                "canOpenAttendance": True,
                "locationVerified": True,
                "accuracyAcceptable": True,
                "sampleLatitude": request.latitude,
                "sampleLongitude": request.longitude,
                "sampleAccuracyMeters": request.accuracyMeters,
                "distanceMeters": round(distance, 1),
                "createdAt": now,
                "source": "gps"
            }

        transaction = db.transaction()

        @firestore.transactional
        def open_transaction(transaction):
            snapshot = session_ref.get(transaction=transaction)
            saved_status = (snapshot.to_dict() or {}).get("status", "scheduled")

            if saved_status != "scheduled":
                raise HTTPException(
                    status_code=409,
                    detail="Trạng thái buổi học vừa thay đổi. Vui lòng tải lại."
                )

            if presence is not None:
                transaction.set(
                    db.collection("teacher_presence").document(
                        f"{session_id}_{lecturer['uid']}"
                    ),
                    presence
                )

            transaction.update(
                session_ref,
                {
                    "status": "open",
                    "openedAt": now,
                    "openedBy": lecturer["uid"]
                }
            )

        open_transaction(transaction)

        return {
            "success": True,
            "message": "Đã mở điểm danh.",
            "sessionId": session_id,
            "status": "open"
        }

    except HTTPException:
        raise

    except Exception:
        logger.exception("LECTURER: open attendance failed")

        raise HTTPException(
            status_code=500,
            detail="Không thể mở điểm danh."
        )


@router.post("/sessions/{session_id}/close")
def close_attendance(
    session_id: str,
    lecturer: dict = Depends(get_current_lecturer)
):
    try:
        session_ref, session = get_owned_session(session_id, lecturer)

        if session.get("status") != "open":
            raise HTTPException(
                status_code=409,
                detail="Buổi học này chưa mở điểm danh."
            )

        session_ref.update({
            "status": "closed",
            "closedAt": datetime.now(timezone.utc),
            "closedBy": lecturer["uid"]
        })

        return {
            "success": True,
            "message": "Đã đóng điểm danh.",
            "sessionId": session_id,
            "status": "closed"
        }

    except HTTPException:
        raise

    except Exception:
        logger.exception("LECTURER: close attendance failed")

        raise HTTPException(
            status_code=500,
            detail="Không thể đóng điểm danh."
        )

def load_class_students(class_id):
    enrollment_docs = (
        db.collection("enrollments")
        .where(filter=firestore.FieldFilter("classId", "==", class_id))
        .stream()
    )

    student_uids = []

    for enrollment_doc in enrollment_docs:
        enrollment = enrollment_doc.to_dict() or {}

        if (
            enrollment.get("status") == "active"
            and enrollment.get("studentUid")
        ):
            student_uids.append(enrollment["studentUid"])

    profiles = {}

    if student_uids:
        references = [
            db.collection("users").document(uid)
            for uid in student_uids
        ]

        for snapshot in db.get_all(references):
            if snapshot.exists:
                profiles[snapshot.id] = snapshot.to_dict() or {}

    return student_uids, profiles


@router.get("/sessions/{session_id}/attendance")
def get_session_attendance(
    session_id: str,
    lecturer: dict = Depends(get_current_lecturer)
):
    try:
        _, session = get_owned_session(session_id, lecturer)

        class_id = session.get("classId", "")
        student_uids, profiles = load_class_students(class_id)

        records = {}

        if student_uids:
            references = [
                db.collection("attendance_records").document(
                    f"{session_id}_{uid}"
                )
                for uid in student_uids
            ]

            for snapshot in db.get_all(references):
                if snapshot.exists:
                    records[snapshot.id] = snapshot.to_dict() or {}

        students = []
        present = 0
        late = 0

        for uid in student_uids:
            profile = profiles.get(uid)
            record = records.get(f"{session_id}_{uid}")
            attendance_status = record.get("status") if record else None

            if attendance_status == "present":
                present += 1
            elif attendance_status == "late":
                late += 1

            students.append({
                "studentUid": uid,
                "fullName": profile.get("fullName", "") if profile else "",
                "email": profile.get("email", "") if profile else "",
                "studentId": profile.get("studentId", "") if profile else "",
                "hasProfile": profile is not None,
                "attendanceStatus": attendance_status,
                "checkedInAt": (
                    to_iso(record.get("checkedInAt")) if record else None
                ),
                "method": record.get("method") if record else None
            })

        students.sort(
            key=lambda item: (item["fullName"] or item["studentUid"]).lower()
        )

        now = datetime.now(timezone.utc)

        return {
            "success": True,
            "sessionId": session_id,
            "status": session.get("status", "scheduled"),
            "windowState": get_window_state(session, now),
            "total": len(students),
            "present": present,
            "late": late,
            "absent": len(students) - present - late,
            "students": students
        }

    except HTTPException:
        raise

    except Exception:
        logger.exception("LECTURER: get session attendance failed")

        raise HTTPException(
            status_code=500,
            detail="Không thể lấy danh sách điểm danh."
        )


@router.get("/classes/{class_id}/stats")
def get_class_stats(
    class_id: str,
    lecturer: dict = Depends(get_current_lecturer)
):
    try:
        get_owned_class(class_id, lecturer)

        now = datetime.now(timezone.utc)

        session_docs = (
            db.collection("sessions")
            .where(filter=firestore.FieldFilter("classId", "==", class_id))
            .stream()
        )

        ended_sessions = {}

        for session_doc in session_docs:
            data = session_doc.to_dict() or {}

            if get_window_state(data, now) == "ended":
                ended_sessions[session_doc.id] = data

        student_uids, profiles = load_class_students(class_id)
        enrolled = set(student_uids)

        status_by_student = {}
        status_by_session = {}

        record_docs = (
            db.collection("attendance_records")
            .where(filter=firestore.FieldFilter("classId", "==", class_id))
            .stream()
        )

        for record_doc in record_docs:
            record = record_doc.to_dict() or {}
            record_session = record.get("sessionId")
            record_student = record.get("studentUid")

            if record_session in ended_sessions and record_student in enrolled:
                record_status = record.get("status")

                status_by_student.setdefault(
                    record_student, {}
                )[record_session] = record_status

                status_by_session.setdefault(
                    record_session, {}
                )[record_student] = record_status

        total_sessions = len(ended_sessions)
        attended_total = 0
        students = []

        for uid in student_uids:
            statuses = status_by_student.get(uid, {})
            present = sum(1 for value in statuses.values() if value == "present")
            late = sum(1 for value in statuses.values() if value == "late")
            attended = present + late
            attended_total += attended
            profile = profiles.get(uid)

            students.append({
                "studentUid": uid,
                "fullName": profile.get("fullName", "") if profile else "",
                "email": profile.get("email", "") if profile else "",
                "studentId": profile.get("studentId", "") if profile else "",
                "hasProfile": profile is not None,
                "present": present,
                "late": late,
                "absent": total_sessions - attended,
                "rate": (
                    round(attended / total_sessions, 4)
                    if total_sessions else 0
                )
            })

        students.sort(
            key=lambda item: (
                item["rate"],
                (item["fullName"] or item["studentUid"]).lower()
            )
        )

        sessions = []

        for session_id, data in ended_sessions.items():
            statuses = status_by_session.get(session_id, {})
            present = sum(1 for value in statuses.values() if value == "present")
            late = sum(1 for value in statuses.values() if value == "late")
            attended = present + late

            sessions.append({
                "sessionId": session_id,
                "weekNumber": data.get("weekNumber"),
                "startAt": to_iso(data.get("startAt")),
                "present": present,
                "late": late,
                "absent": len(student_uids) - attended,
                "rate": (
                    round(attended / len(student_uids), 4)
                    if student_uids else 0
                )
            })

        sessions.sort(key=lambda item: item["startAt"] or "")

        denominator = total_sessions * len(student_uids)

        return {
            "success": True,
            "classId": class_id,
            "totalSessions": total_sessions,
            "totalStudents": len(student_uids),
            "averageRate": (
                round(attended_total / denominator, 4)
                if denominator else 0
            ),
            "students": students,
            "sessions": sessions
        }

    except HTTPException:
        raise

    except Exception:
        logger.exception("LECTURER: get class stats failed")

        raise HTTPException(
            status_code=500,
            detail="Không thể lấy thống kê chuyên cần."
        )