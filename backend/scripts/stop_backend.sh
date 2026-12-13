#!/usr/bin/env bash
set -euo pipefail

TOMCAT_DIR="${TOMCAT_HOME:-$HOME/.local/share/skillbridge-tools/apache-tomcat-10.1}"
export JAVA_HOME="${JAVA_HOME:-$(/usr/libexec/java_home -v 21)}"

if [ -x "$TOMCAT_DIR/bin/shutdown.sh" ]; then
  "$TOMCAT_DIR/bin/shutdown.sh" >/dev/null 2>&1 || true
  echo "SkillBridge Tomcat server stopped."
else
  echo "Tomcat not found at $TOMCAT_DIR"
fi
