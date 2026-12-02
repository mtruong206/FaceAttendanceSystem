from pydantic import BaseModel, Field


class CheckInRequest(BaseModel):
    latitude: float = Field(ge=-90, le=90)
    longitude: float = Field(ge=-180, le=180)
    accuracyMeters: float = Field(ge=0, le=100000)
    faceImage: str | None = Field(default=None, max_length=6000000)
    isMockLocation: bool = False
