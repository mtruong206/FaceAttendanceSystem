from datetime import datetime
from typing import Annotated, Literal

from pydantic import BaseModel, StringConstraints


IncidentType = Literal[
    "face_not_recognized",
    "wrong_student",
    "result_not_saved",
    "camera_unavailable",
    "account_error",
    "other"
]


class CreateIncidentRequest(BaseModel):
    incidentType: IncidentType
    title: Annotated[
        str,
        StringConstraints(strip_whitespace=True, min_length=1, max_length=120)
    ]
    description: Annotated[
        str,
        StringConstraints(strip_whitespace=True, min_length=1, max_length=1000)
    ]
    occurredAt: datetime | None = None
    sessionId: Annotated[
        str,
        StringConstraints(strip_whitespace=True, max_length=100)
    ] | None = None