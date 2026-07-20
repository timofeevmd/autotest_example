# Runs the suite headless against a remote env. Chrome + Java 17 + Maven in one image.
FROM maven:3.9-eclipse-temurin-17

# Google Chrome (Selenide drives it headless; driver is auto-managed by Selenium Manager)
RUN apt-get update && apt-get install -y --no-install-recommends \
        gnupg ca-certificates wget \
    && wget -q -O - https://dl.google.com/linux/linux_signing_key.pub | gpg --dearmor -o /usr/share/keyrings/google.gpg \
    && echo "deb [arch=amd64 signed-by=/usr/share/keyrings/google.gpg] https://dl.google.com/linux/chrome/deb/ stable main" \
        > /etc/apt/sources.list.d/google-chrome.list \
    && apt-get update && apt-get install -y --no-install-recommends google-chrome-stable \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app
# Warm the dependency cache first for faster rebuilds
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY . .

# Override target env / mode at run time: docker run ... -e BASE_URL=... or -Dheadless=false
CMD ["mvn", "-B", "test", "-Dheadless=true"]
