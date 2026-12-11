#!/usr/bin/env sh
set -e

MAVEN_VERSION="3.9.9"
MAVEN_URL="https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/${MAVEN_VERSION}/apache-maven-${MAVEN_VERSION}-bin.zip"
WRAPPER_DIR="${HOME}/.m2/wrapper/dists/apache-maven-${MAVEN_VERSION}"
MAVEN_HOME="${WRAPPER_DIR}/apache-maven-${MAVEN_VERSION}"

if command -v mvn >/dev/null 2>&1; then
  exec mvn "$@"
fi

if [ ! -x "${MAVEN_HOME}/bin/mvn" ]; then
  echo "Downloading Apache Maven ${MAVEN_VERSION}..."
  mkdir -p "${WRAPPER_DIR}"
  ZIP_PATH="${WRAPPER_DIR}/apache-maven-${MAVEN_VERSION}-bin.zip"
  curl -fsSL "${MAVEN_URL}" -o "${ZIP_PATH}"
  unzip -q -o "${ZIP_PATH}" -d "${WRAPPER_DIR}"
  rm -f "${ZIP_PATH}"
fi

exec "${MAVEN_HOME}/bin/mvn" "$@"
