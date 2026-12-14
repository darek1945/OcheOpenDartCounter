#!/usr/bin/env bash
set -euo pipefail

KEY_DIR="${HOME}/.keys"
KEYSTORE_PATH="${KEY_DIR}/oche-upload.jks"
KEY_ALIAS="oche-upload"
PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

mkdir -p "${KEY_DIR}"
chmod 700 "${KEY_DIR}"

if [[ -f "${KEYSTORE_PATH}" ]]; then
  echo "Keystore already exists at ${KEYSTORE_PATH}"
  echo "Refusing to overwrite an existing upload key."
  exit 1
fi

read -rsp "Enter keystore password (min 8 chars): " STORE_PASS
echo
read -rsp "Confirm keystore password: " STORE_PASS_CONFIRM
echo
if [[ "${STORE_PASS}" != "${STORE_PASS_CONFIRM}" || ${#STORE_PASS} -lt 8 ]]; then
  echo "Passwords do not match or are shorter than 8 characters."
  exit 1
fi

keytool -genkeypair \
  -v \
  -keystore "${KEYSTORE_PATH}" \
  -storetype PKCS12 \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -alias "${KEY_ALIAS}" \
  -storepass "${STORE_PASS}" \
  -keypass "${STORE_PASS}" \
  -dname "CN=Oche Dart Counter, OU=Mobile, O=Oche Open Source, L=Warsaw, C=PL"

chmod 600 "${KEYSTORE_PATH}"

cat > "${PROJECT_ROOT}/keystore.properties" <<EOF
storeFile=${KEYSTORE_PATH}
storePassword=${STORE_PASS}
keyAlias=${KEY_ALIAS}
keyPassword=${STORE_PASS}
EOF
chmod 600 "${PROJECT_ROOT}/keystore.properties"

echo ""
echo "============================================================"
echo "Upload keystore created: ${KEYSTORE_PATH}"
echo "Local Gradle config written: ${PROJECT_ROOT}/keystore.properties (gitignored)"
echo ""
echo "BACK UP ${KEYSTORE_PATH} AND ITS PASSWORD SECURELY!"
echo ""
echo "Base64 value for GitHub Secret KEYSTORE_BASE64:"
echo "------------------------------------------------------------"
base64 -w 0 "${KEYSTORE_PATH}"
echo ""
echo "------------------------------------------------------------"
echo "Other GitHub Secrets to add:"
echo "  KEY_ALIAS         = ${KEY_ALIAS}"
echo "  KEYSTORE_PASSWORD = <the password you entered>"
echo "  KEY_PASSWORD      = <the password you entered>"
echo "============================================================"
