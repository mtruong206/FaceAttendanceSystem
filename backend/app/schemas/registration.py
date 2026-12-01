from pydantic import BaseModel, EmailStr, Field
from typing import Literal


class CreateRegistrationCodeRequest(BaseModel):
    role: Literal["student", "lecturer"]

    fullName: str = Field(
        min_length=2,
        max_length=100
    )

    email: EmailStr

    studentId: str | None = Field(
        default=None,
        max_length=30
    )

    lecturerId: str | None = Field(
        default=None,
        max_length=30
    )

    expiresInHours: int = Field(
        default=24,
        ge=1,
        le=168
    )
