#!/bin/sh
# Fails while the public documentation is unfinished, inconsistent or untranslated.
# Checks: required public files, FILL markers, broken relative links, public->local
# links, and the English/Portuguese translation pairs.
set -u
cd "$(dirname "$0")/.."
fail=0

public_required="README.md LICENSE CONTEXT.md PRODUCT.md CONTRIBUTING.md SECURITY.md PRIVACY.md GOVERNANCE.md CHANGELOG.md \
  docs/README.md docs/prd.md docs/ocd.md docs/ux-specification.md docs/ARCHITECTURE.md \
  docs/data-model.md docs/api.md docs/security.md docs/testing.md docs/conventions.md \
  docs/process.md docs/development.md docs/configuration.md docs/design-brief.md \
  docs/ui-copy.md docs/traceability.md docs/spec.md docs/screens-and-lifecycle.md \
  docs/extending.md docs/adr/README.md"

for f in $public_required; do
  [ -f "$f" ] || { echo "missing required public document: $f"; fail=1; }
done

# Files that explain the markers rather than use them.
docs=$(find . -name '*.md' -not -path './.git/*' -not -path './temp/*' -not -path './node_modules/*' \
  -not -path './docs/prompts/*' -not -path './docs/00-playbook.md' -not -path './docs/readiness.md' \
  -not -path './docs/issue-template.md' -not -path './docs/adr/0000-template.md' \
  -not -path './docs/pt/adr/0000-template.md' -not -path './docs/adr/README.md')

for f in $docs; do
  grep -nE '\{\{[A-Z_]+\}\}|FILL:' "$f" | sed "s|^|$f:|" | { grep . && exit 1; } || true
done | tee /tmp/docs-check.$$ >/dev/null
[ -s /tmp/docs-check.$$ ] && { cat /tmp/docs-check.$$; fail=1; }
rm -f /tmp/docs-check.$$

# Relative links must resolve.
for f in $docs docs/00-playbook.md docs/readiness.md docs/issue-template.md; do
  [ -f "$f" ] || continue
  dir=$(dirname "$f")
  grep -oE '\]\((\./|\.\./)[^)#]*' "$f" | sed 's/^](//' | while read -r l; do
    [ -e "$dir/$l" ] || echo "$f: broken link $l"
  done
done | tee /tmp/docs-links.$$ >/dev/null
[ -s /tmp/docs-links.$$ ] && { cat /tmp/docs-links.$$; fail=1; }
rm -f /tmp/docs-links.$$

# Public documents must not link to local-only documents.
public_docs="README.md CONTEXT.md PRODUCT.md CONTRIBUTING.md SECURITY.md PRIVACY.md GOVERNANCE.md CHANGELOG.md \
  docs/README.md docs/prd.md docs/ocd.md docs/ux-specification.md docs/ARCHITECTURE.md \
  docs/data-model.md docs/api.md docs/security.md docs/testing.md docs/conventions.md \
  docs/process.md docs/development.md docs/configuration.md docs/design-brief.md \
  docs/ui-copy.md docs/traceability.md docs/spec.md docs/screens-and-lifecycle.md \
  docs/extending.md docs/adr/*.md"

for f in $public_docs; do
  [ -f "$f" ] || continue
  grep -oE '\]\((\./|\.\./)[^)#]*' "$f" | sed 's/^](//' | while read -r l; do
    case "$l" in
      *AGENTS.md|*CLAUDE.md|*00-playbook.md|*readiness.md|*issue-template.md|*backlog.md|*docs/prompts/*|*docs/agents/*|*temp/*)
        echo "$f: public document links to local-only $l"
        exit 1
        ;;
    esac
  done || fail=1
done

# Every public document has a Portuguese pair, except the English-only ones.
pairs="README.md:README.pt.md
CONTEXT.md:CONTEXT.pt.md
PRODUCT.md:PRODUCT.pt.md
PRIVACY.md:PRIVACY.pt.md
docs/README.md:docs/pt/README.md
docs/prd.md:docs/pt/prd.md
docs/ocd.md:docs/pt/ocd.md
docs/ux-specification.md:docs/pt/ux-specification.md
docs/ARCHITECTURE.md:docs/pt/ARCHITECTURE.md
docs/data-model.md:docs/pt/data-model.md
docs/api.md:docs/pt/api.md
docs/security.md:docs/pt/security.md
docs/testing.md:docs/pt/testing.md
docs/conventions.md:docs/pt/conventions.md
docs/process.md:docs/pt/process.md
docs/development.md:docs/pt/development.md
docs/configuration.md:docs/pt/configuration.md
docs/design-brief.md:docs/pt/design-brief.md
docs/ui-copy.md:docs/pt/ui-copy.md
docs/traceability.md:docs/pt/traceability.md
docs/spec.md:docs/pt/spec.md
docs/screens-and-lifecycle.md:docs/pt/screens-and-lifecycle.md
docs/extending.md:docs/pt/extending.md
docs/adr/README.md:docs/pt/adr/README.md
docs/adr/0000-template.md:docs/pt/adr/0000-template.md
docs/adr/0001-prd-is-the-specification.md:docs/pt/adr/0001-prd-is-the-specification.md
docs/adr/0002-derived-occurrences.md:docs/pt/adr/0002-derived-occurrences.md
docs/adr/0003-wall-clock-recurrence.md:docs/pt/adr/0003-wall-clock-recurrence.md
docs/adr/0004-approximate-notification-delivery.md:docs/pt/adr/0004-approximate-notification-delivery.md
docs/adr/0005-native-kotlin-stack.md:docs/pt/adr/0005-native-kotlin-stack.md
docs/adr/0006-inexact-alarm-scheduling.md:docs/pt/adr/0006-inexact-alarm-scheduling.md
docs/adr/0007-calculation-zone.md:docs/pt/adr/0007-calculation-zone.md
docs/adr/0008-agpl-licence.md:docs/pt/adr/0008-agpl-licence.md
docs/adr/0009-visual-direction.md:docs/pt/adr/0009-visual-direction.md
docs/adr/0010-module-layout.md:docs/pt/adr/0010-module-layout.md
docs/adr/0011-additive-backup-fields.md:docs/pt/adr/0011-additive-backup-fields.md
docs/adr/0012-schedule-error-without-retry.md:docs/pt/adr/0012-schedule-error-without-retry.md"

printf '%s\n' "$pairs" | while IFS=: read -r en pt; do
  [ -f "$en" ] || echo "missing English document: $en"
  [ -f "$pt" ] || echo "missing Portuguese document: $pt"
done | tee /tmp/docs-pairs.$$ >/dev/null
[ -s /tmp/docs-pairs.$$ ] && { cat /tmp/docs-pairs.$$; fail=1; }
rm -f /tmp/docs-pairs.$$

for en in docs/adr/*.md; do
  case "$en" in docs/adr/README.md|docs/adr/0000-template.md) continue;; esac
  pt="docs/pt/adr/${en##*/}"
  [ -f "$pt" ] || { echo "missing Portuguese document: $pt"; fail=1; }
done

python3 scripts/check-translations.py || fail=1

[ "$fail" -eq 0 ] && echo "docs-check: ok" || echo "docs-check: FAILED"
exit "$fail"
