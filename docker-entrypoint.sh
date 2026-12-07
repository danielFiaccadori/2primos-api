#!/bin/sh
set -e

if [ -n "$DATABASE_URL" ] && [ -z "$SPRING_DATASOURCE_URL" ]; then
  proto_stripped="${DATABASE_URL#postgres://}"
  proto_stripped="${proto_stripped#postgresql://}"

  creds="${proto_stripped%%@*}"
  host_and_db="${proto_stripped#*@}"

  if [ "$creds" != "$proto_stripped" ]; then
    export SPRING_DATASOURCE_USERNAME="${SPRING_DATASOURCE_USERNAME:-${creds%%:*}}"
    export SPRING_DATASOURCE_PASSWORD="${SPRING_DATASOURCE_PASSWORD:-${creds#*:}}"
  fi

  host_port="${host_and_db%%/*}"
  db_part="${host_and_db#*/}"

  case "$host_port" in
    *:*)
      jdbc_host_port="$host_port"
      ;;
    *)
      jdbc_host_port="${host_port}:5432"
      ;;
  esac

  export SPRING_DATASOURCE_URL="jdbc:postgresql://${jdbc_host_port}/${db_part}"
fi

if [ -z "$SPRING_PROFILES_ACTIVE" ] && { [ -n "$DATABASE_URL" ] || [ -n "$DB_HOST" ] || [ -n "$SPRING_DATASOURCE_URL" ]; }; then
  export SPRING_PROFILES_ACTIVE="prod"
fi

exec java ${JAVA_OPTS:-"-XX:MaxRAMPercentage=75.0 -XX:+UseContainerSupport"} -jar /app/app.jar
