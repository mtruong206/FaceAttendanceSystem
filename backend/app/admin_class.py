from typing import Literal

from pydantic import BaseModel, Field


class CreateClassRequest(BaseModel):
    classId: str = Field(min_length=2, max_length=40, pattern=r"^[A-Za-z0-9_-]+$")
    className: str = Field(min_length=2, max_length=120)
    courseId: str = Field(min_length=1, max_length=80)
    lecturerId: str = Field(min_length=1, max_length=80)
    semester: str = Field(min_length=3, max_length=20)
    dayOfWeek: int = Field(ge=1, le=7)
    startTime: str = Field(pattern=r"^([01]\d|2[0-3]):[0-5]\d$")
    endTime: str = Field(pattern=r"^([01]\d|2[0-3]):[0-5]\d$")
    firstSessionDate: str = Field(pattern=r"^\d{4}-\d{2}-\d{2}$")
    totalWeeks: int = Field(ge=1, le=30)
    room: str = Field(min_length=1, max_length=40)
    mode: Literal["offline", "online"] = "offline"
    campusId: str = Field(min_length=1, max_length=80)
    studentUids: list[str] = Field(default_factory=list, max_length=200)


class EnrollStudentsRequest(BaseModel):
    studentUids: list[str] = Field(min_length=1, max_length=200)
    

class UpdateClassRequest(BaseModel):
    className: str | None = Field(default=None, min_length=2, max_length=120)
    semester: str | None = Field(default=None, min_length=3, max_length=20)
    lecturerId: str | None = Field(default=None, min_length=1, max_length=80)
    room: str | None = Field(default=None, min_length=1, max_length=40)
    isActive: bool | None = None