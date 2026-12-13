#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/../.." && pwd)"
BACKEND_DIR="$ROOT_DIR/backend"
TOMCAT_DIR="${TOMCAT_HOME:-$HOME/.local/share/skillbridge-tools/apache-tomcat-10.1}"
DB_PATH="${SKILLBRIDGE_DB_PATH:-$ROOT_DIR/Database/skillbridge.db}"

export JAVA_HOME="${JAVA_HOME:-$(/usr/libexec/java_home -v 21)}"
export PATH="$HOME/.local/share/skillbridge-tools/apache-maven/bin:$JAVA_HOME/bin:$PATH"

if [ ! -d "$TOMCAT_DIR" ]; then
  echo "ERROR: Apache Tomcat 10.1 directory not found at $TOMCAT_DIR"
  exit 1
fi

echo "Building SkillBridge WAR..."
cd "$BACKEND_DIR"
mvn -q clean package -DskipTests

echo "Deploying WAR to Apache Tomcat ($TOMCAT_DIR)..."
# Deploy as ROOT.war so endpoints live at http://localhost:8080/api/*
# and also deploy skillbridge.war so http://localhost:8080/skillbridge/api/* works too if needed
rm -rf "$TOMCAT_DIR/webapps/ROOT" "$TOMCAT_DIR/webapps/ROOT.war"
cp "$BACKEND_DIR/target/skillbridge.war" "$TOMCAT_DIR/webapps/ROOT.war"

export CATALINA_OPTS="-Dskillbridge.db.path=$DB_PATH"
"$TOMCAT_DIR/bin/shutdown.sh" >/dev/null 2>&1 || true
sleep 1
"$TOMCAT_DIR/bin/startup.sh"

echo "SkillBridge Backend starting on http://localhost:8080/api/health"
echo "Database path: $DB_PATH"
echo "Logs: $TOMCAT_DIR/logs/catalina.out"
