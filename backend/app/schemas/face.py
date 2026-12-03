from pydantic import BaseModel, Field


class FaceEnrollRequest(BaseModel):
    images: list[str] = Field(min_length=3, max_length=5)