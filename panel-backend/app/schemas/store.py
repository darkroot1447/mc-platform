from datetime import datetime

from pydantic import BaseModel


class StoreItemOut(BaseModel):
    id: int
    server_id: int
    name: str
    price: float
    command_on_purchase: str

    class Config:
        from_attributes = True


class OrderCreate(BaseModel):
    item_id: int
    player_uuid: str
    player_username: str


class OrderOut(BaseModel):
    id: int
    server_id: int
    player_id: int
    item_id: int
    status: str
    payment_provider: str
    created_at: datetime

    class Config:
        from_attributes = True


class LeaderboardEntry(BaseModel):
    username: str
    value: float
