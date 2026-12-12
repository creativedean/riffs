#!/usr/bin/env python3
"""Validate the backup JSON Schema and the example document."""

import json
import sys
from pathlib import Path

from jsonschema import Draft202012Validator

ROOT = Path(__file__).resolve().parent.parent
SCHEMA = ROOT / "api" / "backup.schema.json"
EXAMPLE = ROOT / "api" / "backup.example.json"


def fail(message: str) -> None:
    print(message, file=sys.stderr)
    raise SystemExit(1)


schema = json.loads(SCHEMA.read_text(encoding="utf-8"))
try:
    Draft202012Validator.check_schema(schema)
except Exception as error:  # noqa: BLE001 - report the schema error as-is
    fail(f"invalid schema: {error}")

document = json.loads(EXAMPLE.read_text(encoding="utf-8"))
errors = sorted(Draft202012Validator(schema).iter_errors(document), key=str)
if errors:
    for error in errors:
        fail(f"example does not match schema: {error.message}")

print("backup schema: ok")
