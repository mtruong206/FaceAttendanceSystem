import logging

from datetime import date, datetime, timedelta, timezone

from fastapi import APIRouter, Depends, HTTPException
from google.cloud import firestore

from app.auth import get_current_admin
from app.firebase import db
from app.routers.lecturer import load_class_students
from app.schemas.admin_class import (
    CreateClassRequest,
    EnrollStudentsRequest,
    UpdateClassRequest
)


logger = logging.getLogger("uvicorn.error")

VIETNAM_TIME = timezone(timedelta(hours=7))

DAY_CODES = {1: "MON", 2: "TUE", 3: "WED", 4: "THU", 5: "FRI", 6: "SAT", 7: "SUN"}

DAY_NAMES = {
    1: "Thứ Hai",
    2: "Thứ Ba",
    3: "Thứ Tư",
    4: "Thứ Năm",
    5: "Thứ Sáu",
    6: "Thứ Bảy",
    7: "Chủ Nhật"
}

router = APIRouter(
    prefix="/admin",
    tags=["Admin Classes"]
)


def parse_clock(text):
    hour, minute = text.split(":")
    return int(hour), int(minute)


def load_active_students(student_uids):
    unique = list(dict.fromkeys(student_uids))

    if not unique:
        return {}

    references = [db.collection("users").document(uid) for uid in unique]
    result = {}

    for snapshot in db.get_all(references):
        data = snapshot.to_dict() if snapshot.exists else None

        if (
            data is None
            or data.get("role") != "student"
            or data.get("isActive") is not True
        ):
            raise HTTPException(
                status_code=422,
                detail=f"{snapshot.id} không phải tài khoản sinh viên đang hoạt động."
            )

        result[snapshot.id] = data

    return result


def find_lecturer(lecturer_code):
    candidates = []

    documents = (
        db.collection("users")
        .where(filter=firestore.FieldFilter("lecturerId", "==", lecturer_code))
        .stream()
    )

    for document in documents:
        data = document.to_dict() or {}

        if data.get("role") == "lecturer" and data.get("isActive") is True:
            candidates.append((document.id, data))

    if not candidates:
        return None

    candidates.sort(key=lambda item: item[0] == lecturer_code)

    return candidates[0]


def find_conflict(field, value, sessions, campus_id=None, exclude_class=None):
    existing = []

    documents = (
        db.collection("sessions")
        .where(filter=firestore.FieldFilter(field, "==", value))
        .stream()
    )

    for document in documents:
        data = document.to_dict() or {}

        if exclude_class and data.get("classId") == exclude_class:
            continue

        if campus_id and data.get("campusId") != campus_id:
            continue

        if data.get("startAt") and data.get("endAt"):
            existing.append((
                data["startAt"],
                data["endAt"],
                document.id,
                data.get("classId", "")
            ))

    for session in sessions.values():
        for start_at, end_at, other_id, other_class in existing:
            if session["startAt"] < end_at and start_at < session["endAt"]:
                return session["sessionId"], other_id, other_class

    return None


def build_windows(items):
    return {
        session_id: {
            "sessionId": session_id,
            "startAt": data["startAt"],
            "endAt": data["endAt"]
        }
        for session_id, data in items
        if data.get("startAt") and data.get("endAt")
    }


@router.get("/class-options")
def get_class_options(
    admin: dict = Depends(get_current_admin)
):
    try:
        courses = []

        for document in db.collection("courses").stream():
            data = document.to_dict() or {}

            if data.get("isActive") is False:
                continue

            courses.append({
                "courseId": document.id,
                "courseName": data.get("courseName", document.id)
            })

        lecturers = []
        students = []

        for document in db.collection("users").stream():
            data = document.to_dict() or {}

            if data.get("isActive") is not True:
                continue

            if data.get("role") == "lecturer" and data.get("lecturerId"):
                lecturers.append({
                    "uid": document.id,
                    "lecturerId": data["lecturerId"],
                    "fullName": data.get("fullName", ""),
                    "isSample": document.id == data["lecturerId"]
                })

            elif data.get("role") == "student":
                students.append({
                    "uid": document.id,
                    "studentId": data.get("studentId", ""),
                    "fullName": data.get("fullName", ""),
                    "email": data.get("email", ""),
                    "isSample": document.id == data.get("studentId")
                })

        campuses = []

        for document in db.collection("campuses").stream():
            data = document.to_dict() or {}

            if data.get("isActive") is False:
                continue

            campuses.append({
                "campusId": document.id,
                "name": data.get("name", document.id),
                "locationVerified": data.get("locationVerified") is True
            })

        courses.sort(key=lambda item: item["courseName"].lower())
        lecturers.sort(key=lambda item: item["fullName"].lower())
        students.sort(key=lambda item: item["fullName"].lower())
        campuses.sort(key=lambda item: item["name"].lower())

        return {
            "success": True,
            "courses": courses,
            "lecturers": lecturers,
            "students": students,
            "campuses": campuses
        }

    except HTTPException:
        raise

    except Exception:
        logger.exception("ADMIN: get class options failed")

        raise HTTPException(
            status_code=500,
            detail="Không thể lấy danh sách lựa chọn."
        )


@router.get("/classes")
def list_classes(
    admin: dict = Depends(get_current_admin)
):
    try:
        course_names = {
            document.id: (document.to_dict() or {}).get("courseName", "")
            for document in db.collection("courses").stream()
        }

        lecturer_names = {}

        for document in db.collection("users").stream():
            data = document.to_dict() or {}

            if data.get("role") == "lecturer" and data.get("lecturerId"):
                lecturer_names[data["lecturerId"]] = data.get("fullName", "")

        student_counts = {}

        for document in db.collection("enrollments").stream():
            data = document.to_dict() or {}

            if data.get("status") == "active":
                key = data.get("classId")
                student_counts[key] = student_counts.get(key, 0) + 1

        session_counts = {}

        for document in db.collection("sessions").select(["classId"]).stream():
            key = (document.to_dict() or {}).get("classId")
            session_counts[key] = session_counts.get(key, 0) + 1

        classes = []

        for document in db.collection("classes").stream():
            data = document.to_dict() or {}

            classes.append({
                "classId": document.id,
                "className": data.get("className", ""),
                "courseId": data.get("courseId", ""),
                "courseName": course_names.get(data.get("courseId"), ""),
                "lecturerId": data.get("lecturerId", ""),
                "lecturerName": lecturer_names.get(data.get("lecturerId"), ""),
                "semester": data.get("semester", ""),
                "isActive": data.get("isActive") is not False,
                "studentCount": student_counts.get(document.id, 0),
                "sessionCount": session_counts.get(document.id, 0)
            })

        classes.sort(key=lambda item: item["classId"].lower())

        return {
            "success": True,
            "total": len(classes),
            "classes": classes
        }

    except HTTPException:
        raise

    except Exception:
        logger.exception("ADMIN: list classes failed")

        raise HTTPException(
            status_code=500,
            detail="Không thể lấy danh sách lớp học."
        )


@router.post("/classes")
def create_class(
    request: CreateClassRequest,
    admin: dict = Depends(get_current_admin)
):
    try:
        class_ref = db.collection("classes").document(request.classId)

        if class_ref.get().exists:
            raise HTTPException(
                status_code=409,
                detail=f"Lớp {request.classId} đã tồn tại."
            )

        course_doc = db.collection("courses").document(request.courseId).get()

        if (
            not course_doc.exists
            or (course_doc.to_dict() or {}).get("isActive") is False
        ):
            raise HTTPException(
                status_code=422,
                detail="Môn học không tồn tại hoặc đã ngừng hoạt động."
            )

        lecturer = find_lecturer(request.lecturerId)

        if lecturer is None:
            raise HTTPException(
                status_code=422,
                detail="Không có giảng viên đang hoạt động nào có mã này."
            )

        campus_doc = db.collection("campuses").document(request.campusId).get()

        if not campus_doc.exists:
            raise HTTPException(
                status_code=422,
                detail="Cơ sở không tồn tại."
            )

        campus = campus_doc.to_dict() or {}

        if campus.get("isActive") is False:
            raise HTTPException(
                status_code=422,
                detail="Cơ sở này đang ngừng hoạt động."
            )

        start_hour, start_minute = parse_clock(request.startTime)
        end_hour, end_minute = parse_clock(request.endTime)

        if (end_hour, end_minute) <= (start_hour, start_minute):
            raise HTTPException(
                status_code=422,
                detail="Giờ kết thúc phải sau giờ bắt đầu."
            )

        try:
            first_date = date.fromisoformat(request.firstSessionDate)
        except ValueError:
            raise HTTPException(
                status_code=422,
                detail="Ngày học đầu tiên không hợp lệ."
            )

        actual_day = first_date.weekday() + 1

        if actual_day != request.dayOfWeek:
            raise HTTPException(
                status_code=422,
                detail=(
                    f"Ngày {request.firstSessionDate} là {DAY_NAMES[actual_day]}, "
                    f"không khớp với {DAY_NAMES[request.dayOfWeek]} đã chọn."
                )
            )

        students = load_active_students(request.studentUids)

        schedule_id = (
            f"{request.classId}-{DAY_CODES[request.dayOfWeek]}"
            f"{start_hour:02d}{start_minute:02d}"
        )

        offline = request.mode == "offline"
        sessions = {}

        for week in range(1, request.totalWeeks + 1):
            day = first_date + timedelta(days=7 * (week - 1))

            start_at = datetime(
                day.year, day.month, day.day,
                start_hour, start_minute,
                tzinfo=VIETNAM_TIME
            )

            end_at = datetime(
                day.year, day.month, day.day,
                end_hour, end_minute,
                tzinfo=VIETNAM_TIME
            )

            session_id = f"BH-{request.classId}-W{week:02d}"

            sessions[session_id] = {
                "sessionId": session_id,
                "classId": request.classId,
                "scheduleId": schedule_id,
                "lecturerId": request.lecturerId,
                "campusId": request.campusId,
                "room": request.room,
                "mode": request.mode,
                "weekNumber": week,
                "status": "scheduled",
                "timeZone": "Asia/Ho_Chi_Minh",
                "requiresStudentOnCampus": offline,
                "requiresTeacherOnCampus": offline,
                "checkInOpensAt": (start_at - timedelta(minutes=10)).astimezone(timezone.utc),
                "startAt": start_at.astimezone(timezone.utc),
                "lateAfter": start_at.astimezone(timezone.utc),
                "checkInClosesAt": (start_at + timedelta(minutes=15)).astimezone(timezone.utc),
                "endAt": end_at.astimezone(timezone.utc)
            }

        session_refs = [
            db.collection("sessions").document(session_id)
            for session_id in sessions
        ]

        for snapshot in db.get_all(session_refs):
            if snapshot.exists:
                raise HTTPException(
                    status_code=409,
                    detail=f"Buổi học {snapshot.id} đã tồn tại."
                )

        lecturer_conflict = find_conflict(
            "lecturerId", request.lecturerId, sessions
        )

        if lecturer_conflict:
            new_id, other_id, other_class = lecturer_conflict

            raise HTTPException(
                status_code=409,
                detail=(
                    f"Giảng viên bị trùng lịch: buổi {new_id} trùng với "
                    f"buổi {other_id} của lớp {other_class}."
                )
            )

        if offline:
            room_conflict = find_conflict(
                "room", request.room, sessions, campus_id=request.campusId
            )

            if room_conflict:
                new_id, other_id, other_class = room_conflict

                raise HTTPException(
                    status_code=409,
                    detail=(
                        f"Phòng {request.room} bị trùng lịch: buổi {new_id} trùng với "
                        f"buổi {other_id} của lớp {other_class}."
                    )
                )

        now = datetime.now(timezone.utc)
        lecturer_uid, _ = lecturer

        batch = db.batch()

        batch.set(class_ref, {
            "classId": request.classId,
            "className": request.className,
            "courseId": request.courseId,
            "isActive": True,
            "lecturerId": request.lecturerId,
            "semester": request.semester,
            "createdAt": now,
            "createdBy": admin["uid"]
        })

        batch.set(db.collection("class_schedules").document(schedule_id), {
            "classId": request.classId,
            "dayOfWeek": request.dayOfWeek,
            "endTime": request.endTime,
            "firstSessionDate": request.firstSessionDate,
            "mode": request.mode,
            "room": request.room,
            "startTime": request.startTime,
            "timeZone": "Asia/Ho_Chi_Minh",
            "totalWeeks": request.totalWeeks
        })

        for session_id, session_doc in sessions.items():
            batch.set(db.collection("sessions").document(session_id), session_doc)

        for uid in students:
            batch.set(
                db.collection("enrollments").document(f"{request.classId}_{uid}"),
                {
                    "classId": request.classId,
                    "studentUid": uid,
                    "status": "active",
                    "enrolledAt": now,
                    "enrolledBy": admin["uid"]
                }
            )

        batch.commit()

        warnings = []

        if offline and campus.get("locationVerified") is not True:
            warnings.append(
                "Vị trí cơ sở chưa được xác minh nên giảng viên chưa thể mở điểm danh."
            )

        if lecturer_uid == request.lecturerId:
            warnings.append(
                "Giảng viên này chỉ là hồ sơ mẫu, chưa có tài khoản đăng nhập."
            )

        return {
            "success": True,
            "message": "Tạo lớp học thành công.",
            "classId": request.classId,
            "sessionCount": len(sessions),
            "enrolledCount": len(students),
            "warnings": warnings
        }

    except HTTPException:
        raise

    except Exception:
        logger.exception("ADMIN: create class failed")

        raise HTTPException(
            status_code=500,
            detail="Không thể tạo lớp học."
        )

@router.put("/classes/{class_id}")
def update_class(
    class_id: str,
    request: UpdateClassRequest,
    admin: dict = Depends(get_current_admin)
):
    try:
        class_ref = db.collection("classes").document(class_id)
        class_doc = class_ref.get()

        if not class_doc.exists:
            raise HTTPException(
                status_code=404,
                detail="Không tìm thấy lớp học."
            )

        current = class_doc.to_dict() or {}
        changes = request.model_dump(exclude_none=True)

        if not changes:
            raise HTTPException(
                status_code=422,
                detail="Chưa có thông tin nào để cập nhật."
            )

        now = datetime.now(timezone.utc)
        warnings = []
        class_updates = {}

        for field in ("className", "semester", "isActive"):
            if field in changes:
                class_updates[field] = changes[field]

        lecturer_changed = (
            "lecturerId" in changes
            and changes["lecturerId"] != current.get("lecturerId")
        )

        room_changed = "room" in changes

        future = []

        if lecturer_changed or room_changed:
            documents = (
                db.collection("sessions")
                .where(filter=firestore.FieldFilter("classId", "==", class_id))
                .stream()
            )

            for document in documents:
                data = document.to_dict() or {}

                if (
                    data.get("status") == "scheduled"
                    and data.get("startAt")
                    and data["startAt"] > now
                ):
                    future.append((document.id, data))

        session_updates = {}

        if lecturer_changed:
            new_lecturer = changes["lecturerId"]
            lecturer = find_lecturer(new_lecturer)

            if lecturer is None:
                raise HTTPException(
                    status_code=422,
                    detail="Không có giảng viên đang hoạt động nào có mã này."
                )

            conflict = find_conflict(
                "lecturerId",
                new_lecturer,
                build_windows(future),
                exclude_class=class_id
            )

            if conflict:
                new_id, other_id, other_class = conflict

                raise HTTPException(
                    status_code=409,
                    detail=(
                        f"Giảng viên bị trùng lịch: buổi {new_id} trùng với "
                        f"buổi {other_id} của lớp {other_class}."
                    )
                )

            class_updates["lecturerId"] = new_lecturer

            for session_id, _ in future:
                session_updates.setdefault(session_id, {})["lecturerId"] = new_lecturer

            if lecturer[0] == new_lecturer:
                warnings.append(
                    "Giảng viên này chỉ là hồ sơ mẫu, chưa có tài khoản đăng nhập."
                )

        if room_changed:
            new_room = changes["room"]
            by_campus = {}

            for session_id, data in future:
                if data.get("mode") == "offline":
                    by_campus.setdefault(data.get("campusId"), []).append(
                        (session_id, data)
                    )

            for campus_id, items in by_campus.items():
                conflict = find_conflict(
                    "room",
                    new_room,
                    build_windows(items),
                    campus_id=campus_id,
                    exclude_class=class_id
                )

                if conflict:
                    new_id, other_id, other_class = conflict

                    raise HTTPException(
                        status_code=409,
                        detail=(
                            f"Phòng {new_room} bị trùng lịch: buổi {new_id} trùng với "
                            f"buổi {other_id} của lớp {other_class}."
                        )
                    )

            for session_id, _ in future:
                session_updates.setdefault(session_id, {})["room"] = new_room

        class_updates["updatedAt"] = now
        class_updates["updatedBy"] = admin["uid"]

        batch = db.batch()
        batch.update(class_ref, class_updates)

        for session_id, fields in session_updates.items():
            batch.update(db.collection("sessions").document(session_id), fields)

        if room_changed:
            schedules = (
                db.collection("class_schedules")
                .where(filter=firestore.FieldFilter("classId", "==", class_id))
                .stream()
            )

            for schedule in schedules:
                batch.update(schedule.reference, {"room": changes["room"]})

        batch.commit()

        if changes.get("isActive") is False:
            warnings.append(
                "Lớp đã được tắt. Các buổi chưa diễn ra vẫn được giữ nguyên."
            )

        return {
            "success": True,
            "message": "Cập nhật lớp học thành công.",
            "classId": class_id,
            "updatedSessions": len(session_updates),
            "warnings": warnings
        }

    except HTTPException:
        raise

    except Exception:
        logger.exception("ADMIN: update class failed")

        raise HTTPException(
            status_code=500,
            detail="Không thể cập nhật lớp học."
        )


@router.get("/classes/{class_id}/students")
def get_enrolled_students(
    class_id: str,
    admin: dict = Depends(get_current_admin)
):
    try:
        if not db.collection("classes").document(class_id).get().exists:
            raise HTTPException(
                status_code=404,
                detail="Không tìm thấy lớp học."
            )

        student_uids, profiles = load_class_students(class_id)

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
        logger.exception("ADMIN: get enrolled students failed")

        raise HTTPException(
            status_code=500,
            detail="Không thể lấy danh sách sinh viên của lớp."
        )


@router.post("/classes/{class_id}/enrollments")
def enroll_students(
    class_id: str,
    request: EnrollStudentsRequest,
    admin: dict = Depends(get_current_admin)
):
    try:
        if not db.collection("classes").document(class_id).get().exists:
            raise HTTPException(
                status_code=404,
                detail="Không tìm thấy lớp học."
            )

        students = load_active_students(request.studentUids)
        now = datetime.now(timezone.utc)

        batch = db.batch()
        enrolled = []
        skipped = []

        for uid in students:
            reference = db.collection("enrollments").document(f"{class_id}_{uid}")
            existing = reference.get()

            if (
                existing.exists
                and (existing.to_dict() or {}).get("status") == "active"
            ):
                skipped.append(uid)
                continue

            batch.set(
                reference,
                {
                    "classId": class_id,
                    "studentUid": uid,
                    "status": "active",
                    "enrolledAt": now,
                    "enrolledBy": admin["uid"]
                },
                merge=True
            )

            enrolled.append(uid)

        if enrolled:
            batch.commit()

        return {
            "success": True,
            "message": f"Đã ghi danh {len(enrolled)} sinh viên.",
            "enrolled": enrolled,
            "skipped": skipped
        }

    except HTTPException:
        raise

    except Exception:
        logger.exception("ADMIN: enroll students failed")

        raise HTTPException(
            status_code=500,
            detail="Không thể ghi danh sinh viên."
        )


@router.delete("/classes/{class_id}/enrollments/{student_uid}")
def remove_enrollment(
    class_id: str,
    student_uid: str,
    admin: dict = Depends(get_current_admin)
):
    try:
        reference = db.collection("enrollments").document(f"{class_id}_{student_uid}")
        snapshot = reference.get()

        if (
            not snapshot.exists
            or (snapshot.to_dict() or {}).get("status") != "active"
        ):
            raise HTTPException(
                status_code=404,
                detail="Sinh viên này không có trong lớp."
            )

        reference.update({
            "status": "removed",
            "removedAt": datetime.now(timezone.utc),
            "removedBy": admin["uid"]
        })

        return {
            "success": True,
            "message": "Đã gỡ sinh viên khỏi lớp."
        }

    except HTTPException:
        raise

    except Exception:
        logger.exception("ADMIN: remove enrollment failed")

        raise HTTPException(
            status_code=500,
            detail="Không thể gỡ sinh viên khỏi lớp."
        )