# Taco App devcontainer image.
# Based on the official devcontainers Java 21 image, with Maven baked in so the
# environment works identically in Zed, VS Code and the CLI (devcontainer
# "features" are not applied by every editor, so we do not rely on them).
FROM mcr.microsoft.com/devcontainers/java:21

ARG MAVEN_VERSION=3.9.11
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && curl -fsSL "https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/${MAVEN_VERSION}/apache-maven-${MAVEN_VERSION}-bin.tar.gz" \
        | tar -xz -C /opt \
    && ln -s "/opt/apache-maven-${MAVEN_VERSION}/bin/mvn" /usr/local/bin/mvn \
    && mvn -version \
    && apt-get clean \
    && rm -rf /var/lib/apt/lists/*
