from typing import Annotated, Literal

from pydantic import BaseModel, StringConstraints


IncidentStatus = Literal["received", "processing", "resolved"]


class UpdateIncidentRequest(BaseModel):
    status: IncidentStatus
    adminNote: Annotated[
        str,
        StringConstraints(strip_whitespace=True, max_length=500)
    ] | None = None