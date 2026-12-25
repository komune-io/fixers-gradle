# The images of the fixers Spring Boot image convention (BootImageConvention.kt), pinned by tag and digest.
# Not built: build-composite/build.gradle.kts reads the FROM lines into FixersBootImages, and Dependabot
# (docker ecosystem) keeps them current. The run image must be the one the builder names: bump them together.
FROM paketobuildpacks/builder-noble-java-tiny:0.0.246@sha256:db750b466bfe53bdf93c5288310c1aeff6cf67c10ee596171dc6db4acf917977 AS builder
FROM paketobuildpacks/ubuntu-noble-run-tiny:0.0.179@sha256:aac76dcf1e03412b77c200a98d8b7702186caeb687d09c682b2f228c560eb67c AS run-image
FROM paketobuildpacks/health-checker:2.14.6@sha256:556692578e02d62067485904f66505baf76869d0ea23f1e819936d46d0f37459 AS health-checker
