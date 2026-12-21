#!/bin/sh
set -eu
env -u ANTHROPIC_API_KEY \
  ANTHROPIC_BASE_URL=http://127.0.0.1:18185 \
  ANTHROPIC_AUTH_TOKEN=local-demo \
  CLAUDE_CODE_DISABLE_NONESSENTIAL_TRAFFIC=1 \
  claude --bare --model fizzbuzz --tools "" "$@"
