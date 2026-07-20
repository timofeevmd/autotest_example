#!/bin/sh
# =============================================================================
#  notify_slack.sh — post a run summary to Slack and, for a red run, open a
#  THREAD under it with one short summary per bug (test name · reason · defect link).
# -----------------------------------------------------------------------------
#  Threads need the Slack Web API (chat.postMessage) — incoming webhooks cannot
#  thread. So the preferred destination is a BOT TOKEN + CHANNEL:
#    SLACK_BOT_TOKEN  (xoxb-…, scope chat:write)   +   SLACK_CHANNEL  (channel id, e.g. C0123)
#  Fallback (no threads): SLACK_WEBHOOK_URL — posts the parent only and appends
#  the per-defect links inline.
#
#  Reads (env): ENV SUITES CI_COMMIT_* CI_PIPELINE_* GITLAB_USER_NAME
#               ALLURE_LAUNCH_URL  DEFECT_COUNT (optional)
#  Reads file:  DEFECTS_JSONL (default defects.jsonl) — {name,reason,url} per line
#  Counts come from autotests/target/surefire-reports/junitreports/*.xml. Never fails the pipeline.
# =============================================================================
set -u
JUNIT_GLOB="autotests/target/surefire-reports/junitreports"
DEFECTS_JSONL="${DEFECTS_JSONL:-defects.jsonl}"

HAVE_BOT=0; [ -n "${SLACK_BOT_TOKEN:-}" ] && [ -n "${SLACK_CHANNEL:-}" ] && HAVE_BOT=1
HAVE_HOOK=0; [ -n "${SLACK_WEBHOOK_URL:-}" ] && HAVE_HOOK=1
if [ "$HAVE_BOT" = 0 ] && [ "$HAVE_HOOK" = 0 ]; then
  echo "[slack] no SLACK_BOT_TOKEN+SLACK_CHANNEL nor SLACK_WEBHOOK_URL — skip"; exit 0
fi
# jq needed for response parsing + thread payloads. The curl image runs as a
# NON-root user, so /usr/local/bin is read-only — fetch into the (writable) job
# workspace and put it on PATH instead.
if ! command -v jq >/dev/null 2>&1; then
  JQ_DIR="${CI_PROJECT_DIR:-$PWD}/.bin"; mkdir -p "$JQ_DIR"
  if curl -fsSL "https://github.com/jqlang/jq/releases/download/jq-1.7.1/jq-linux-amd64" -o "$JQ_DIR/jq" \
       && chmod +x "$JQ_DIR/jq"; then
    PATH="$JQ_DIR:$PATH"
  else
    echo "[slack] cannot fetch jq — skip"; exit 0
  fi
fi

# --- 1) roll up pass/fail/skip from JUnit reports ---------------------------
SUITES_XML=$(grep -h '<testsuite ' "$JUNIT_GLOB"/*.xml 2>/dev/null || true)
sum() { printf '%s\n' "$SUITES_XML" | grep -o "$1=\"[0-9]*\"" | grep -o '[0-9]*' | awk '{s+=$1} END{print s+0}'; }
TOTAL=$(sum tests); FAILURES=$(sum failures); ERRORS=$(sum errors); SKIPPED=$(sum skipped)
FAILED=$((FAILURES + ERRORS))
PASSED=$((TOTAL - FAILED - SKIPPED)); [ "$PASSED" -lt 0 ] && PASSED=0

# --- 2) SCOPE: features/classes/tests that actually executed ----------------
CLASS_COUNT=$(ls "$JUNIT_GLOB"/TEST-*.xml 2>/dev/null | wc -l | tr -d ' ')
FEATURES=$(ls "$JUNIT_GLOB"/TEST-*.xml 2>/dev/null \
  | sed -e 's#.*/TEST-##' -e 's#\.xml$##' \
  | sed -n 's#^io\.example\.qa\.ui\.\([A-Za-z0-9_]*\)\..*#\1#p' \
  | sort -u | tr '\n' ' ' | sed 's/ $//')
[ -z "$FEATURES" ] && FEATURES="${SUITES:-?}"

# --- 3) status / rate / bar -------------------------------------------------
if [ "$TOTAL" -eq 0 ]; then
  EMOJI=":warning:"; STATUS="no test results"; RATE=0
else
  RATE=$(awk "BEGIN{printf \"%.0f\", ${PASSED}*100/${TOTAL}}")
  STATUS="${RATE}% passed"
  if [ "$FAILED" -gt 0 ]; then EMOJI=":x:"; else EMOJI=":white_check_mark:"; fi
fi
FILLED=$(awk "BEGIN{f=int(${RATE}/10+0.5); if(f>10)f=10; if(f<0)f=0; print f}")
BAR=$(awk -v f="$FILLED" 'BEGIN{s="";for(i=0;i<10;i++)s=s (i<f?"\xe2\x96\x88":"\xe2\x96\x91"); print s}')

esc() { printf '%s' "$1" | sed 's/\\/\\\\/g; s/"/\\"/g' | tr -d '\n\r\t'; }
TITLE=$(esc "${CI_COMMIT_TITLE:-}")
FEATURES_J=$(esc "$FEATURES")
SHORT_SHA=$(printf '%s' "${CI_COMMIT_SHA:-}" | cut -c1-8)

# --- 4) optional blocks: Allure button + defect-count line ------------------
ALLURE_BTN=""
[ -n "${ALLURE_LAUNCH_URL:-}" ] && ALLURE_BTN=",{\"type\":\"button\",\"text\":{\"type\":\"plain_text\",\"text\":\"Allure report\",\"emoji\":true},\"url\":\"${ALLURE_LAUNCH_URL}\"}"
DEFECT_BLOCK=""
if [ "${DEFECT_COUNT:-0}" -gt 0 ] 2>/dev/null; then
  if [ "$HAVE_BOT" = 1 ]; then HINT="see the thread :thread: for per-bug details"; else HINT="links below"; fi
  DEFECT_BLOCK="{ \"type\": \"section\", \"text\": { \"type\": \"mrkdwn\", \"text\": \":beetle: *Defects filed:* ${DEFECT_COUNT} — one per failed test, each attached to its test case in the Allure launch (${HINT})\" } },"
fi

# --- 5) parent Block Kit payload --------------------------------------------
cat > payload.json <<JSON
{
  "text": "${EMOJI} UI autotests — ${STATUS} (ENV=${ENV:-?}, pipeline #${CI_PIPELINE_ID:-?})",
  "blocks": [
    { "type": "header", "text": { "type": "plain_text", "text": "${EMOJI} UI autotests — ${STATUS}", "emoji": true } },
    { "type": "section", "fields": [
        { "type": "mrkdwn", "text": "*Environment:*\n\`${ENV:-?}\`" },
        { "type": "mrkdwn", "text": "*Suites (requested):*\n${SUITES:-?}" },
        { "type": "mrkdwn", "text": "*Branch:*\n\`${CI_COMMIT_REF_NAME:-?}\`" },
        { "type": "mrkdwn", "text": "*Commit:*\n\`${SHORT_SHA}\` ${TITLE}" }
    ] },
    { "type": "section", "text": { "type": "mrkdwn", "text": "*:dart: Scope:*\n\`${ENV:-?}\` · ${CLASS_COUNT} classes · ${TOTAL} tests\nfeatures: ${FEATURES_J}" } },
    { "type": "divider" },
    { "type": "section", "text": { "type": "mrkdwn", "text": "*:bar_chart: Results — ${TOTAL} tests*" } },
    { "type": "section", "fields": [
        { "type": "mrkdwn", "text": ":white_check_mark: *Passed*\n${PASSED}" },
        { "type": "mrkdwn", "text": ":x: *Failed*\n${FAILED}" },
        { "type": "mrkdwn", "text": ":fast_forward: *Skipped*\n${SKIPPED}" },
        { "type": "mrkdwn", "text": ":heavy_minus_sign: *Total*\n${TOTAL}" }
    ] },
    { "type": "section", "text": { "type": "mrkdwn", "text": ":chart_with_upwards_trend: *Pass rate: ${RATE}%*\n\`${BAR}\`  ${PASSED}/${TOTAL}" } },
    ${DEFECT_BLOCK}
    { "type": "divider" },
    { "type": "actions", "elements": [
        { "type": "button", "text": { "type": "plain_text", "text": "GitLab pipeline", "emoji": true }, "url": "${CI_PIPELINE_URL:-}" }${ALLURE_BTN}
    ] },
    { "type": "context", "elements": [
        { "type": "mrkdwn", "text": "Triggered by ${GITLAB_USER_NAME:-CI} · $(date -u '+%Y-%m-%d %H:%M UTC')" }
    ] }
  ]
}
JSON

# --- 6a) preferred: Web API (parent + thread replies per bug) ---------------
if [ "$HAVE_BOT" = 1 ]; then
  BODY=$(jq -c --arg ch "$SLACK_CHANNEL" '{channel:$ch, text:.text, blocks:.blocks}' payload.json)
  RESP=$(curl -sS -H "Authorization: Bearer $SLACK_BOT_TOKEN" \
              -H 'Content-type: application/json; charset=utf-8' \
              --data "$BODY" "https://slack.com/api/chat.postMessage")
  OK=$(printf '%s' "$RESP" | jq -r '.ok'); TS=$(printf '%s' "$RESP" | jq -r '.ts // empty')
  echo "[slack] parent ok=$OK ts=${TS:-none} $(printf '%s' "$RESP" | jq -r '.error // ""')"
  if [ "$OK" = "true" ] && [ -n "$TS" ] && [ -s "$DEFECTS_JSONL" ]; then
    n=0
    while IFS= read -r line; do
      [ -z "$line" ] && continue
      REPLY=$(printf '%s' "$line" | jq -c --arg ch "$SLACK_CHANNEL" --arg ts "$TS" '
        def e: gsub("&";"&amp;")|gsub("<";"&lt;")|gsub(">";"&gt;");
        { channel:$ch, thread_ts:$ts,
          text: ("🐞 " + .name),
          blocks: [ { type:"section", text:{ type:"mrkdwn",
            text: ("*:test_tube: " + (.name|e) + "*\n*Reason:* " + ((.reason|e) // "(no message)")
                   + "\n*Defect:* <" + .url + "|open in Allure>") } } ] }')
      R=$(curl -sS -H "Authorization: Bearer $SLACK_BOT_TOKEN" \
               -H 'Content-type: application/json; charset=utf-8' \
               --data "$REPLY" "https://slack.com/api/chat.postMessage")
      if [ "$(printf '%s' "$R" | jq -r '.ok')" = "true" ]; then n=$((n+1));
      else echo "[slack] thread reply error: $(printf '%s' "$R" | jq -r '.error')"; fi
    done < "$DEFECTS_JSONL"
    echo "[slack] posted $n bug summaries in the thread"
  fi
  exit 0
fi

# --- 6b) fallback: incoming webhook (no thread → append defect links inline) -
if [ -s "$DEFECTS_JSONL" ]; then
  LINKS=$(jq -r 'def e: gsub("&";"&amp;")|gsub("<";"&lt;")|gsub(">";"&gt;");
                 "• <" + .url + "|" + (.name|e) + "> — " + ((.reason|e) // "")' "$DEFECTS_JSONL" | head -50)
  jq --arg t "$LINKS" '.blocks += [ {type:"section", text:{type:"mrkdwn",
      text:(":beetle: *Defects (one per failed test):*\n" + $t)}} ]' payload.json > payload2.json \
    && mv payload2.json payload.json
fi
echo "[slack] posting via webhook (no threads — set SLACK_BOT_TOKEN+SLACK_CHANNEL for per-bug threads)"
HTTP=$(curl -s -o /tmp/slack_resp.txt -w '%{http_code}' -X POST \
        -H 'Content-Type: application/json' --data @payload.json "$SLACK_WEBHOOK_URL")
echo "[slack] webhook HTTP $HTTP — $(cat /tmp/slack_resp.txt 2>/dev/null)"
[ "$HTTP" = "200" ] || echo "[slack] WARNING: Slack did not return 200"
exit 0
