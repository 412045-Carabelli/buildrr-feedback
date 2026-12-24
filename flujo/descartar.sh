#!/usr/bin/env bash
# Descarta un desarrollo que no se aprobó: cierra el PR y saca el cambio de develop.
# Se corre dentro del checkout del SGO (con historia completa). Usa RAMA y MERGE_DEVELOP.
set -euo pipefail
git config user.name flujo-buildr; git config user.email flujo@users.noreply.github.com
if [ -n "${MERGE_DEVELOP:-}" ]; then
  git fetch -q origin develop
  if git merge-base --is-ancestor "$MERGE_DEVELOP" origin/develop \
     && [ -z "$(git log origin/develop --grep "This reverts commit $MERGE_DEVELOP" --format=%h)" ]; then
    git checkout -q -B develop origin/develop
    git revert --no-edit -m 1 "$MERGE_DEVELOP"
    git push -q origin develop
    git checkout -q -
  fi
fi
if [ -n "${RAMA:-}" ] && [ "$(gh pr view "$RAMA" --json state --jq .state 2>/dev/null || true)" = "OPEN" ]; then
  gh pr close "$RAMA" --delete-branch
fi
