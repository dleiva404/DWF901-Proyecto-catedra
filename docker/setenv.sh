#!/bin/sh
export CATALINA_OPTS="$CATALINA_OPTS -Duser.timezone=America/El_Salvador"
export CATALINA_OPTS="$CATALINA_OPTS -Dapi.token.minutos=${TOKEN_MINUTOS:-30}"
