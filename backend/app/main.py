from fastapi import FastAPI, HTTPException

from app.firebase import db
from app.routers.admin import router as admin_router
from app.routers.admin_classes import router as admin_classes_router
from app.routers.admin_incidents import router as admin_incidents_router
from app.routers.auth import router as auth_router
from app.routers.face import router as face_router
from app.routers.incidents import router as incidents_router
from app.routers.lecturer import router as lecturer_router
from app.routers.student import router as student_router


app = FastAPI(
    title="Campus Face Attendance API",
    description="Backend API for Campus Face Attendance System",
    version="1.0.0"
)

app.include_router(admin_router)
app.include_router(admin_classes_router)
app.include_router(admin_incidents_router)
app.include_router(auth_router)
app.include_router(lecturer_router)
app.include_router(student_router)
app.include_router(face_router)
app.include_router(incidents_router)


@app.get("/")
def home():
    return {
        "message": "Campus Face Attendance Backend is running!"
    }


@app.get("/health")
def health_check():
    try:
        list(db.collections())

        return {
            "status": "healthy",
            "firebase": "connected",
            "firestore": "connected"
        }

    except Exception as error:
        raise HTTPException(
            status_code=503,
            detail={
                "status": "error",
                "message": str(error)
            }
        )