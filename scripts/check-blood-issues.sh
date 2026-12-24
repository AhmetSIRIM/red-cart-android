#!/bin/bash
#
# Fails when a Blood issue linked in this repository is closed, and lists the
# lines that link to it.

set -euo pipefail

readonly ISSUE_URL='https://github\.com/anomalyco/blood/issues/[0-9]+'

# git grep exits with 1 when nothing matches; any other failure stops the script.
links="$({ git grep -hoE "${ISSUE_URL}" || [[ $? -eq 1 ]]; } | sort -u)"
closed=0

for link in ${links}; do
  state="$(gh issue view "${link}" --json state --jq '.state')"
  echo "${link} ${state}"
  if [[ "${state}" == 'CLOSED' ]]; then
    closed=1
    echo "::error::Blood issue is closed: ${link}"
    git grep -nwF "${link}"
  fi
done

exit "${closed}"
