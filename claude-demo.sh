#!/bin/sh
set -eu
export ANTHROPIC_BASE_URL=http://127.0.0.1:18185
export ANTHROPIC_API_KEY=local-demo
export ANTHROPIC_AUTH_TOKEN=local-demo
export CLAUDE_CODE_DISABLE_NONESSENTIAL_TRAFFIC=1
exec claude --bare --model fizzbuzz --tools "" "$@"
