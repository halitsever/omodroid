#!/usr/bin/env bash
# The repo is public, so fail on anything in research/ shaped like a device identifier.
set -uo pipefail
cd "$(dirname "$0")/.."

status=0
check() {
  if grep -rnE "$2" research; then
    echo "error: $1 found in research/" >&2
    status=1
  fi
}

check "MAC address" '([0-9A-Fa-f]{2}[:-]){5}[0-9A-Fa-f]{2}'
check "IMEI" '(^|[^0-9])[0-9]{15}([^0-9]|$)'
check "VIN" '(^|[^A-Za-z0-9])[A-HJ-NPR-Z0-9]{17}([^A-Za-z0-9]|$)'
check "Android ID" '(^|[^0-9A-Fa-f])[0-9a-f]{16}([^0-9A-Fa-f]|$)'
check "IPv4 address" '(^|[^0-9.])([0-9]{1,3}\.){3}[0-9]{1,3}([^0-9.]|$)'
exit $status
