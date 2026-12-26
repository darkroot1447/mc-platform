from sqlalchemy import Float, ForeignKey, String
from sqlalchemy.orm import Mapped, mapped_column, relationship

from app.core.database import Base


class StoreItem(Base):
    __tablename__ = "store_items"

    id: Mapped[int] = mapped_column(primary_key=True, autoincrement=True)
    server_id: Mapped[int] = mapped_column(ForeignKey("servers.id", ondelete="CASCADE"))
    name: Mapped[str] = mapped_column(String(100), nullable=False)
    price: Mapped[float] = mapped_column(Float, nullable=False)
    command_on_purchase: Mapped[str] = mapped_column(String(255), nullable=False)
    # e.g. "lp user {player} parent add vip" or "give {player} diamond 1"

    server = relationship("Server", back_populates="store_items")
    orders = relationship("Order", back_populates="item", cascade="all, delete-orphan")
