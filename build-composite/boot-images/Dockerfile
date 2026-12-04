# The images of the fixers Spring Boot image convention (BootImageConvention.kt), pinned by tag and digest.
# Not built: build-composite/build.gradle.kts reads the FROM lines into FixersBootImages, and Dependabot
# (docker ecosystem) keeps them current. The run image must be the one the builder names: bump them together.
FROM paketobuildpacks/builder-noble-java-tiny:0.0.227@sha256:0f0f579dc8d5aacdb93694e95eb9bb11f7b8441c0ff6e36137a82d3e104ed909 AS builder
FROM paketobuildpacks/ubuntu-noble-run-tiny:0.0.167@sha256:dd19110a6253ca14d86f2dbc6f92b1acd1af85421809854f9997734bf2c50329 AS run-image
FROM paketobuildpacks/health-checker:2.14.5@sha256:2d0a695649aab94fef550069cd5e17105af65a3c4b3fed4a9c574e9276be38d2 AS health-checker
