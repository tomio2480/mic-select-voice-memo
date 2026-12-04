#!/usr/bin/env bash
# apksigner verify --print-certs の出力を標準入力で受け取り，署名証明書を検証する．
# 出力形式は build-tools の版で異なる．
#   36 まで: "Signer #1 certificate SHA-256 digest: ..."
#   37 から: "V3.0 Signer: certificate SHA-256 digest: ..."
# 形式によらず，SHA-256 の値がすべて期待値と一致するときだけ成功とする．
set -euo pipefail

if [ "$#" -ne 1 ]; then
  echo "使い方: $0 <期待する証明書の SHA-256>" >&2
  exit 2
fi
expected="$1"

digests="$(sed -nE 's/.*certificate SHA-256 digest: ([0-9a-f]{64}).*/\1/p' | sort -u)"
if [ -z "${digests}" ]; then
  echo "署名証明書の SHA-256 が見つかりません" >&2
  exit 1
fi
if [ "${digests}" != "${expected}" ]; then
  echo "署名証明書が想定と異なります: $(tr '\n' ' ' <<< "${digests}")" >&2
  exit 1
fi
echo "署名証明書を確認しました: ${expected}"
