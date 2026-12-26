"""initial schema

Revision ID: 0001_initial
Revises:
Create Date: 2026-01-01 00:00:00

"""
from alembic import op
import sqlalchemy as sa

revision = "0001_initial"
down_revision = None
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.create_table(
        "users",
        sa.Column("id", sa.Integer, primary_key=True, autoincrement=True),
        sa.Column("email", sa.String(255), unique=True, nullable=False, index=True),
        sa.Column("password_hash", sa.String(255), nullable=False),
        sa.Column("role", sa.String(32), nullable=False, server_default="user"),
        sa.Column("created_at", sa.DateTime, server_default=sa.func.now()),
    )

    op.create_table(
        "servers",
        sa.Column("id", sa.Integer, primary_key=True, autoincrement=True),
        sa.Column("owner_id", sa.Integer, sa.ForeignKey("users.id", ondelete="CASCADE")),
        sa.Column("name", sa.String(100), nullable=False),
        sa.Column("subdomain", sa.String(100), unique=True, nullable=False),
        sa.Column("docker_container_id", sa.String(128), nullable=True),
        sa.Column("status", sa.String(32), nullable=False, server_default="creating"),
        sa.Column("mc_version", sa.String(32), nullable=False, server_default="1.20.4"),
        sa.Column("ram_mb", sa.Integer, nullable=False, server_default="2048"),
        sa.Column("port", sa.Integer, nullable=False),
        sa.Column("rcon_port", sa.Integer, nullable=False, server_default="25575"),
        sa.Column("rcon_password", sa.String(128), nullable=False),
        sa.Column("created_at", sa.DateTime, server_default=sa.func.now()),
    )

    op.create_table(
        "backups",
        sa.Column("id", sa.Integer, primary_key=True, autoincrement=True),
        sa.Column("server_id", sa.Integer, sa.ForeignKey("servers.id", ondelete="CASCADE")),
        sa.Column("path", sa.String(512), nullable=False),
        sa.Column("size_mb", sa.Float, nullable=False, server_default="0"),
        sa.Column("created_at", sa.DateTime, server_default=sa.func.now()),
    )

    op.create_table(
        "players",
        sa.Column("id", sa.Integer, primary_key=True, autoincrement=True),
        sa.Column("server_id", sa.Integer, sa.ForeignKey("servers.id", ondelete="CASCADE")),
        sa.Column("uuid", sa.String(36), nullable=False, index=True),
        sa.Column("username", sa.String(32), nullable=False),
        sa.Column("balance", sa.Float, nullable=False, server_default="0"),
        sa.Column("playtime_minutes", sa.Integer, nullable=False, server_default="0"),
        sa.Column("last_seen", sa.DateTime, server_default=sa.func.now()),
    )

    op.create_table(
        "permissions",
        sa.Column("id", sa.Integer, primary_key=True, autoincrement=True),
        sa.Column("server_id", sa.Integer, sa.ForeignKey("servers.id", ondelete="CASCADE")),
        sa.Column("player_id", sa.Integer, sa.ForeignKey("players.id", ondelete="CASCADE")),
        sa.Column("permission_node", sa.String(128), nullable=False),
    )

    op.create_table(
        "store_items",
        sa.Column("id", sa.Integer, primary_key=True, autoincrement=True),
        sa.Column("server_id", sa.Integer, sa.ForeignKey("servers.id", ondelete="CASCADE")),
        sa.Column("name", sa.String(100), nullable=False),
        sa.Column("price", sa.Float, nullable=False),
        sa.Column("command_on_purchase", sa.String(255), nullable=False),
    )

    op.create_table(
        "orders",
        sa.Column("id", sa.Integer, primary_key=True, autoincrement=True),
        sa.Column("server_id", sa.Integer, sa.ForeignKey("servers.id", ondelete="CASCADE")),
        sa.Column("player_id", sa.Integer, sa.ForeignKey("players.id", ondelete="CASCADE")),
        sa.Column("item_id", sa.Integer, sa.ForeignKey("store_items.id", ondelete="CASCADE")),
        sa.Column("status", sa.String(32), nullable=False, server_default="pending"),
        sa.Column("payment_provider", sa.String(32), nullable=False, server_default="mock"),
        sa.Column("created_at", sa.DateTime, server_default=sa.func.now()),
    )

    op.create_table(
        "server_logs",
        sa.Column("id", sa.Integer, primary_key=True, autoincrement=True),
        sa.Column("server_id", sa.Integer, sa.ForeignKey("servers.id", ondelete="CASCADE")),
        sa.Column("log_type", sa.String(32), nullable=False),
        sa.Column("content", sa.Text, nullable=False),
        sa.Column("created_at", sa.DateTime, server_default=sa.func.now()),
    )


def downgrade() -> None:
    op.drop_table("server_logs")
    op.drop_table("orders")
    op.drop_table("store_items")
    op.drop_table("permissions")
    op.drop_table("players")
    op.drop_table("backups")
    op.drop_table("servers")
    op.drop_table("users")
