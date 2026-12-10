.PHONY: all build test package docs-package clean verify reuse

# Java environment configuration
# Default to existing JAVA_HOME or auto-detect installed JDK 21
export JAVA_HOME ?= $(shell if [ -d "/opt/homebrew/opt/openjdk@21" ]; then echo "/opt/homebrew/opt/openjdk@21"; elif /usr/libexec/java_home -v 21 >/dev/null 2>&1; then /usr/libexec/java_home -v 21; fi)
ifneq ($(JAVA_HOME),)
export PATH := $(JAVA_HOME)/bin:$(PATH)
endif

MVN := ./mvnw

all: build

# Full build (compile + package)
build:
	$(MVN) clean install

# Build with tests / run all tests
test:
	$(MVN) clean verify

# Verify target
verify:
	$(MVN) clean verify

# Build p2 update site package
package:
	$(MVN) clean package -DskipTests

# Build the versioned ImpEx content-assist documentation archive and manifest.
docs-package:
	python3 docs/dev/impex/package-content-assist.py

# Clean target
clean:
	$(MVN) clean

# REUSE license check. If missing, install using `pipx install reuse`
reuse:
	reuse lint