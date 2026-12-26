"""Centralized application settings, loaded from environment variables / .env."""
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_file=".env", extra="ignore")

    database_url: str = "postgresql+psycopg2://mcplatform:mcplatform@postgres:5432/mcplatform"
    redis_url: str = "redis://redis:6379/0"

    jwt_secret_key: str = "change-this-to-a-long-random-string"
    jwt_algorithm: str = "HS256"
    access_token_expire_minutes: int = 60

    docker_host: str = "unix:///var/run/docker.sock"
    minecraft_docker_image: str = "itzg/minecraft-server"
    servers_data_dir: str = "./data/servers"

    mc_port_range_start: int = 25565
    mc_port_range_end: int = 25600

    cors_origins: list[str] = ["http://localhost:5173", "http://localhost:3000"]


settings = Settings()
