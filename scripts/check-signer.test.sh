#!/usr/bin/env bash
# check-signer.sh のテスト．apksigner の出力を模した文字列を標準入力で渡す．
set -euo pipefail

cd "$(dirname "$0")"
EXPECTED=dc4d87c1f95a361c81be3f17789458ec6bd1528429b724291457adc48c5d1a6d
OTHER=0000000000000000000000000000000000000000000000000000000000000000
failures=0

assert_exit() {
  local name="$1" want="$2" input="$3"
  local got=0
  printf '%s\n' "${input}" | bash ./check-signer.sh "${EXPECTED}" > /dev/null 2>&1 || got=$?
  if [ "${got}" -ne "${want}" ]; then
    echo "FAIL: ${name}（終了コード ${got}，期待値 ${want}）"
    failures=$((failures + 1))
  else
    echo "ok: ${name}"
  fi
}

assert_exit "build-tools 36 の形式で一致する" 0 \
  "Signer #1 certificate SHA-256 digest: ${EXPECTED}"
assert_exit "build-tools 37 の形式で一致する" 0 \
  "V3.0 Signer: certificate SHA-256 digest: ${EXPECTED}"
assert_exit "証明書が異なる" 1 \
  "V3.0 Signer: certificate SHA-256 digest: ${OTHER}"
assert_exit "証明書の行が無い" 1 \
  "DOES NOT VERIFY"
assert_exit "想定外の署名者が混ざる" 1 \
  "Signer #1 certificate SHA-256 digest: ${EXPECTED}
Signer #2 certificate SHA-256 digest: ${OTHER}"

if [ "${failures}" -ne 0 ]; then
  echo "${failures} 件失敗"
  exit 1
fi
echo "すべて成功"
