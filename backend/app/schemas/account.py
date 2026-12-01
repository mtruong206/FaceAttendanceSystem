from typing import Literal

from pydantic import BaseModel, EmailStr, Field


class CreateAccountRequest(BaseModel):
    role: Literal["student", "lecturer"]
    fullName: str = Field(min_length=2, max_length=100)
    email: EmailStr
    studentId: str | None = None
    lecturerId: str | None = None