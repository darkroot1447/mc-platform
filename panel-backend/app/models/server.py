from datetime import datetime

from sqlalchemy import DateTime, ForeignKey, Integer, String
from sqlalchemy.orm import Mapped, mapped_column, relationship

from app.core.database import Base


class Server(Base):
    __tablename__ = "servers"

    id: Mapped[int] = mapped_column(primary_key=True, autoincrement=True)
    owner_id: Mapped[int] = mapped_column(ForeignKey("users.id", ondelete="CASCADE"))
    name: Mapped[str] = mapped_column(String(100), nullable=False)
    subdomain: Mapped[str] = mapped_column(String(100), unique=True, nullable=False)

    docker_container_id: Mapped[str | None] = mapped_column(String(128), nullable=True)
    status: Mapped[str] = mapped_column(String(32), nullable=False, default="creating")
    # creating | running | stopped | error

    mc_version: Mapped[str] = mapped_column(String(32), nullable=False, default="1.20.4")
    ram_mb: Mapped[int] = mapped_column(Integer, nullable=False, default=2048)
    port: Mapped[int] = mapped_column(Integer, nullable=False)
    rcon_port: Mapped[int] = mapped_column(Integer, nullable=False, default=25575)
    rcon_password: Mapped[str] = mapped_column(String(128), nullable=False)

    created_at: Mapped[datetime] = mapped_column(DateTime, default=datetime.utcnow)

    owner = relationship("User", back_populates="servers")
    backups = relationship("Backup", back_populates="server", cascade="all, delete-orphan")
    players = relationship("Player", back_populates="server", cascade="all, delete-orphan")
    store_items = relationship("StoreItem", back_populates="server", cascade="all, delete-orphan")
    logs = relationship("ServerLog", back_populates="server", cascade="all, delete-orphan")
