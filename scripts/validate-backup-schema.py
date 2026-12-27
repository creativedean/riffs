#!/usr/bin/env python3
"""Validate the backup JSON Schema and the example document."""

import json
import sys
from pathlib import Path

from jsonschema import Draft202012Validator

ROOT = Path(__file__).resolve().parent.parent
SCHEMA = ROOT / "api" / "backup.schema.json"
EXAMPLE = ROOT / "api" / "backup.example.json"
GOLDEN_DIR = ROOT / "app" / "src" / "test" / "resources" / "golden"


def fail(message: str) -> None:
    print(message, file=sys.stderr)
    raise SystemExit(1)


def validate(validator: Draft202012Validator, document: Path) -> None:
    errors = sorted(validator.iter_errors(json.loads(document.read_text(encoding="utf-8"))), key=str)
    if errors:
        for error in errors:
            fail(f"{document.relative_to(ROOT)} does not match schema: {error.message}")


schema = json.loads(SCHEMA.read_text(encoding="utf-8"))
try:
    Draft202012Validator.check_schema(schema)
except Exception as error:  # noqa: BLE001 - report the schema error as-is
    fail(f"invalid schema: {error}")

validator = Draft202012Validator(schema)
validate(validator, EXAMPLE)
for golden in sorted(GOLDEN_DIR.glob("*.json")):
    validate(validator, golden)

print("backup schema: ok")

