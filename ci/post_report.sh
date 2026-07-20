#!/usr/bin/env sh
# Upload a Markdown report to Slack as the CI app ($SLACK_BOT_TOKEN). Best-effort: never exits non-zero.
# Only the markdown report is ever uploaded (manifest.json stays a machine-only artifact).
set -u
MD="${1:-test-data-report.md}"
TOKEN="${SLACK_BOT_TOKEN:-}"
CH="${GEN_REPORT_CHANNEL:-${SLACK_CHANNEL:-}}"
JOB_URL="${CI_JOB_URL:-}"   # GitLab auto-sets CI_JOB_URL for every job
[ -f "$MD" ]    || { echo "post_report: no $MD — skip"; exit 0; }
[ -n "$TOKEN" ] || { echo "post_report: no SLACK_BOT_TOKEN — skip"; exit 0; }
[ -n "$CH" ]    || { echo "post_report: no channel (GEN_REPORT_CHANNEL/SLACK_CHANNEL) — skip"; exit 0; }

LEN=$(wc -c < "$MD" | tr -d ' ')

# 1) Reserve an upload URL + file id for the .md.
G=$(curl -sS -H "Authorization: Bearer $TOKEN" -G https://slack.com/api/files.getUploadURLExternal \
      --data-urlencode "filename=$(basename "$MD")" --data-urlencode "length=$LEN")

# Robust, anchored parse of the WHOLE response (the old tr/grep/sed pipe was fragile).
URL=$(printf '%s' "$G" | sed -n 's/.*"upload_url":"\([^"]*\)".*/\1/p' | sed 's#\\/#/#g')
FID=$(printf '%s' "$G" | sed -n 's/.*"file_id":"\([^"]*\)".*/\1/p')

if [ -n "$URL" ] && [ -n "$FID" ]; then
  curl -sS -F "file=@$MD" "$URL" >/dev/null
  R=$(curl -sS -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json; charset=utf-8" \
        --data "{\"files\":[{\"id\":\"$FID\",\"title\":\"Test-data report (#${CI_PIPELINE_ID:-local})\"}],\"channel_id\":\"$CH\",\"initial_comment\":\"Test-data generation report — env=${ENV:-?}, pipeline #${CI_PIPELINE_ID:-local}\n${JOB_URL}\"}" \
        https://slack.com/api/files.completeUploadExternal)
  if printf '%s' "$R" | grep -q '"ok":true'; then echo "post_report: ✅ uploaded $MD to $CH"; exit 0; fi
  echo "post_report: completeUploadExternal -> $R"
else
  # Log the FULL getUploadURLExternal response so the job log shows the cause (e.g. "error":"missing_scope").
  echo "post_report: getUploadURLExternal returned no upload_url/file_id — full response below:"
  echo "$G"
  echo "post_report: hint — file upload needs the files:write scope on the Slack app."
fi

# Fallback: short chat message. The full report is the attached/artifact md (test-data-report.md).
curl -sS -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json; charset=utf-8" \
  --data "{\"channel\":\"$CH\",\"text\":\"Test-data generation report (env=${ENV:-?}, pipeline #${CI_PIPELINE_ID:-local}) — file upload failed (needs the files:write scope on the Slack app); the full markdown is the job artifact '$(basename "$MD")'.\n${JOB_URL}\"}" \
  https://slack.com/api/chat.postMessage | grep -q '"ok":true' && echo "post_report: posted summary message" || echo "post_report: chat.postMessage also failed"
exit 0
