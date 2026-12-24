#!/bin/bash
#
# Fails when a Blood issue this project links to is closed, and lists the lines
# that link to it. A workaround stays only while its issue is open.

set -euo pipefail

readonly ISSUE_URL='https://github\.com/anomalyco/blood/issues/[0-9]+'

# git grep exits with 1 when nothing matches; any other failure stops the script.
links="$({ git grep -hoE "${ISSUE_URL}" || [[ $? -eq 1 ]]; } | sort -u)"
closed=0

for link in ${links}; do
  number="${link##*/}"
  state="$(gh api "repos/anomalyco/blood/issues/${number}" --jq '.state')"
  echo "#${number}: ${state}"
  if [[ "${state}" == 'closed' ]]; then
    closed=1
    echo "::error::Blood issue #${number} is closed: ${link}"
    git grep -nE "${link}([^0-9]|$)"
  fi
done

exit "${closed}"
