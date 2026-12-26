from datetime import datetime

from pydantic import BaseModel, Field


class ServerCreate(BaseModel):
    name: str = Field(min_length=3, max_length=100)
    subdomain: str = Field(min_length=3, max_length=100, pattern=r"^[a-z0-9-]+$")
    mc_version: str = "1.20.4"
    ram_mb: int = Field(default=2048, ge=512, le=16384)
    port: int | None = None  # auto-allocated if omitted


class ServerOut(BaseModel):
    id: int
    owner_id: int
    name: str
    subdomain: str
    status: str
    mc_version: str
    ram_mb: int
    port: int
    rcon_port: int
    created_at: datetime

    class Config:
        from_attributes = True


class ServerCommand(BaseModel):
    command: str = Field(min_length=1, max_length=512)
