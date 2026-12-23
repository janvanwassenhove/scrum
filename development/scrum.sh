#!/bin/sh
# Runs a SCRUM program. Installed as bin/scrum; also works from the development folder.
self=$0
while [ -L "$self" ]; do # follow symbolic links, such as ~/.local/bin/scrum
    target=$(readlink "$self")
    case $target in
        /*) self=$target ;;
        *) self=$(dirname "$self")/$target ;;
    esac
done
bin=$(cd "$(dirname "$self")" && pwd)

if [ -f "$bin/scrum.jar" ]; then
    SCRUM_HOME=$bin
    jar=$bin/scrum.jar
else
    SCRUM_HOME=$(dirname "$bin")
    jar=$SCRUM_HOME/lib/scrum.jar
fi
export SCRUM_HOME
if [ ! -f "$jar" ]; then
    echo "SCRUM is incomplete: $jar is missing. Install it again, or run 'mvn package' in a source checkout." >&2
    exit 1
fi

# Prefer the Java that ships with SCRUM, then java on the PATH, then JAVA_HOME.
if [ -x "$SCRUM_HOME/runtime/bin/java" ]; then
    java=$SCRUM_HOME/runtime/bin/java
elif command -v java >/dev/null 2>&1; then
    java=java
elif [ -x "${JAVA_HOME:-}/bin/java" ]; then
    java=$JAVA_HOME/bin/java
else
    echo "SCRUM needs Java 25 or newer: https://adoptium.net" >&2
    exit 1
fi
exec "$java" -jar "$jar" "$@"
