#!/bin/sh
# Maven Wrapper Script for Unix/Mac/Linux
# This script downloads Maven if not present and runs it
# Usage: ./mvnw spring-boot:run

set -e

MAVEN_WRAPPER_JAR=".mvn/wrapper/maven-wrapper.jar"
MAVEN_WRAPPER_PROPERTIES=".mvn/wrapper/maven-wrapper.properties"

# Read the distribution URL from properties
DISTRIBUTION_URL=$(grep distributionUrl "$MAVEN_WRAPPER_PROPERTIES" | cut -d'=' -f2-)

# Download Maven if not cached
MAVEN_HOME="$HOME/.m2/wrapper/dists/apache-maven-3.9.5"
if [ ! -d "$MAVEN_HOME" ]; then
    echo "Downloading Maven..."
    mkdir -p "$MAVEN_HOME"
    curl -sL "$DISTRIBUTION_URL" | tar xz -C "$MAVEN_HOME" --strip-components=1
fi

"$MAVEN_HOME/bin/mvn" "$@"
