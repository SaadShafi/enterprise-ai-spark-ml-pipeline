"""ASGI entry point: `uvicorn sparkml.main:app`."""

from sparkml.adapters.api.app import create_app

app = create_app()
