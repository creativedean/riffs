#!/usr/bin/env python3
"""Check that every public document has a language switch to its pair."""

import os
from pathlib import Path

PAIRS = [
    ("README.md", "README.pt.md"),
    ("CONTEXT.md", "CONTEXT.pt.md"),
    ("PRODUCT.md", "PRODUCT.pt.md"),
    ("PRIVACY.md", "PRIVACY.pt.md"),
    ("docs/README.md", "docs/pt/README.md"),
    ("docs/prd.md", "docs/pt/prd.md"),
    ("docs/ocd.md", "docs/pt/ocd.md"),
    ("docs/ux-specification.md", "docs/pt/ux-specification.md"),
    ("docs/ARCHITECTURE.md", "docs/pt/ARCHITECTURE.md"),
    ("docs/data-model.md", "docs/pt/data-model.md"),
    ("docs/api.md", "docs/pt/api.md"),
    ("docs/security.md", "docs/pt/security.md"),
    ("docs/testing.md", "docs/pt/testing.md"),
    ("docs/conventions.md", "docs/pt/conventions.md"),
    ("docs/process.md", "docs/pt/process.md"),
    ("docs/development.md", "docs/pt/development.md"),
    ("docs/configuration.md", "docs/pt/configuration.md"),
    ("docs/design-brief.md", "docs/pt/design-brief.md"),
    ("docs/ui-copy.md", "docs/pt/ui-copy.md"),
    ("docs/traceability.md", "docs/pt/traceability.md"),
    ("docs/spec.md", "docs/pt/spec.md"),
    ("docs/screens-and-lifecycle.md", "docs/pt/screens-and-lifecycle.md"),
    ("docs/extending.md", "docs/pt/extending.md"),
    ("docs/adr/README.md", "docs/pt/adr/README.md"),
    ("docs/adr/0000-template.md", "docs/pt/adr/0000-template.md"),
    ("docs/adr/0001-prd-is-the-specification.md", "docs/pt/adr/0001-prd-is-the-specification.md"),
    ("docs/adr/0002-derived-occurrences.md", "docs/pt/adr/0002-derived-occurrences.md"),
    ("docs/adr/0003-wall-clock-recurrence.md", "docs/pt/adr/0003-wall-clock-recurrence.md"),
    ("docs/adr/0004-approximate-notification-delivery.md", "docs/pt/adr/0004-approximate-notification-delivery.md"),
    ("docs/adr/0005-native-kotlin-stack.md", "docs/pt/adr/0005-native-kotlin-stack.md"),
    ("docs/adr/0006-inexact-alarm-scheduling.md", "docs/pt/adr/0006-inexact-alarm-scheduling.md"),
    ("docs/adr/0007-calculation-zone.md", "docs/pt/adr/0007-calculation-zone.md"),
    ("docs/adr/0008-agpl-licence.md", "docs/pt/adr/0008-agpl-licence.md"),
    ("docs/adr/0009-visual-direction.md", "docs/pt/adr/0009-visual-direction.md"),
    ("docs/adr/0010-module-layout.md", "docs/pt/adr/0010-module-layout.md"),
    ("docs/adr/0011-additive-backup-fields.md", "docs/pt/adr/0011-additive-backup-fields.md"),
    ("docs/adr/0012-schedule-error-without-retry.md", "docs/pt/adr/0012-schedule-error-without-retry.md"),
]

fail = False
for english, portuguese in PAIRS:
    en = Path(english)
    pt = Path(portuguese)
    if not en.exists():
        print(f"missing English document: {english}")
        fail = True
        continue
    if not pt.exists():
        print(f"missing Portuguese document: {portuguese}")
        fail = True
        continue
    en_to_pt = os.path.relpath(pt, en.parent)
    pt_to_en = os.path.relpath(en, pt.parent)
    if f"]({en_to_pt})" not in en.read_text():
        print(f"{english}: missing language link to {en_to_pt}")
        fail = True
    if f"]({pt_to_en})" not in pt.read_text():
        print(f"{portuguese}: missing language link to {pt_to_en}")
        fail = True

raise SystemExit(1 if fail else 0)
