#!/usr/bin/env bash
# =============================================================================
#  allure_defect.sh — for EACH failed/broken test in a launch, file its OWN
#  Allure TestOps defect and attach it to that result (→ its test case in the
#  launch via @AllureId). One defect per failed test.
# -----------------------------------------------------------------------------
#  WHY here (not a separate job): `POST /api/rs/testresult/{id}/defect` is
#  REJECTED on a CLOSED launch ("launch closed", verified live). MUST run AFTER
#  `allurectl upload` and BEFORE `allurectl launch close`. That one call creates
#  the defect AND links it to the result (verified end-to-end).
#
#  Usage:  ci/allure_defect.sh <LAUNCH_ID> [OUT_ENV_FILE] [DEFECTS_JSONL]
#  Reads (env):  ALLURE_ENDPOINT ALLURE_PROJECT_ID ALLURE_TOKEN (required);
#                ENV SCOPE CI_PIPELINE_ID CI_PIPELINE_URL CI_JOB_URL ALLURE_LAUNCH_URL (optional)
#  Writes:
#    OUT_ENV_FILE  (default defect.env)   — DEFECT_COUNT=<n>
#    DEFECTS_JSONL (default defects.jsonl) — one JSON per filed defect:
#                                            {"name","reason","url"}  (for the Slack thread)
#  Never fails the pipeline. The failing result already carries its screenshot +
#  stack + "Reproduction data" (TestReportListener); the defect points back to it.
# =============================================================================
set -u
LID="${1:-}"
OUT="${2:-defect.env}"
JSONL="${3:-defects.jsonl}"
: > "$OUT"; : > "$JSONL"

[ -z "$LID" ]              && { echo "[defect] no launch id — skip"; echo "DEFECT_COUNT=0" > "$OUT"; exit 0; }
[ -z "${ALLURE_TOKEN:-}" ] && { echo "[defect] no ALLURE_TOKEN — skip"; echo "DEFECT_COUNT=0" > "$OUT"; exit 0; }
EP="${ALLURE_ENDPOINT:?}"; PID="${ALLURE_PROJECT_ID:?}"

# --- jq (the maven image has neither jq nor python; fetch to a WRITABLE dir so
#     this also works under a non-root image) ---------------------------------
if ! command -v jq >/dev/null 2>&1; then
  JQ_DIR="${CI_PROJECT_DIR:-$PWD}/.bin"; mkdir -p "$JQ_DIR"
  if curl -fsSL "https://github.com/jqlang/jq/releases/download/jq-1.7.1/jq-linux-amd64" -o "$JQ_DIR/jq" \
       && chmod +x "$JQ_DIR/jq"; then
    PATH="$JQ_DIR:$PATH"
  else
    echo "[defect] cannot fetch jq — skip"; echo "DEFECT_COUNT=0" > "$OUT"; exit 0
  fi
fi

JWT=$(curl -fsS -X POST "$EP/api/uaa/oauth/token" \
        -H "Content-Type: application/x-www-form-urlencoded" \
        --data-urlencode "grant_type=apitoken" --data-urlencode "scope=openid" \
        --data-urlencode "token=$ALLURE_TOKEN" | jq -r '.access_token // empty')
[ -z "$JWT" ] && { echo "[defect] could not obtain JWT — skip"; echo "DEFECT_COUNT=0" > "$OUT"; exit 0; }
AUTH=(-H "Authorization: Bearer $JWT" -H "Content-Type: application/json")

# --- collect failed/broken results of the launch (id<TAB>name, paginated) ----
results=""
page=0
while :; do
  body=$(curl -fsS "${AUTH[@]}" "$EP/api/rs/testresult?launchId=$LID&page=$page&size=200") || break
  chunk=$(printf '%s' "$body" | jq -r '.content[] | select(.status=="failed" or .status=="broken") | "\(.id)\t\(.name)"')
  [ -n "$chunk" ] && results="$results$chunk"$'\n'
  [ "$(printf '%s' "$body" | jq -r '.last // true')" = "true" ] && break
  page=$((page+1)); [ "$page" -gt 50 ] && break
done
results=$(printf '%s' "$results" | sed '/^$/d')

if [ -z "$results" ]; then
  echo "[defect] launch $LID has no failed/broken results — no defects filed."
  echo "DEFECT_COUNT=0" > "$OUT"; exit 0
fi

LAUNCH_URL="${ALLURE_LAUNCH_URL:-$EP/launch/$LID}"
COUNT=0
# --- one defect per failed test, attached to its result (launch OPEN) --------
while IFS=$'\t' read -r rid rname; do
  [ -z "$rid" ] && continue
  # failure reason = first line of the result's message (the deep trace/screenshot stay on the result)
  reason=$(curl -fsS "${AUTH[@]}" "$EP/api/rs/testresult/$rid" | jq -r '.message // ""' | head -1 | cut -c1-300)
  [ -z "$reason" ] && reason="(no failure message)"
  desc=$(printf 'Auto-filed by CI for a failed test.\n\nTest: %s\nReason: %s\nEnvironment: %s\nScope: %s\nGitLab pipeline: %s\nGitLab job (logs/artifacts): %s\nAllure launch: %s\n\nThe linked result carries this test'\''s screenshot, stack trace and "Reproduction data".' \
          "$rname" "$reason" "${ENV:-?}" "${SCOPE:-(full regression)}" "${CI_PIPELINE_URL:-n/a}" "${CI_JOB_URL:-n/a}" "$LAUNCH_URL")
  payload=$(jq -n --arg n "$rname" --arg d "$desc" '{name:$n, description:$d}')
  did=$(curl -fsS "${AUTH[@]}" -X POST "$EP/api/rs/testresult/$rid/defect" -d "$payload" | jq -r '.id // empty')
  if [ -n "$did" ]; then
    COUNT=$((COUNT+1))
    durl="$EP/project/$PID/defects/$did"
    jq -nc --arg name "$rname" --arg reason "$reason" --arg url "$durl" \
       '{name:$name, reason:$reason, url:$url}' >> "$JSONL"
    echo "[defect]   #$did  ←  $rname"
  else
    echo "[defect]   FAILED to file defect for result $rid ($rname)"
  fi
done < <(printf '%s\n' "$results")

echo "[defect] filed $COUNT defect(s), one per failed test, in launch $LID"
echo "DEFECT_COUNT=$COUNT" > "$OUT"
exit 0
