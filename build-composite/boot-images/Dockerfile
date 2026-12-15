# The images of the fixers Spring Boot image convention (BootImageConvention.kt), pinned by tag and digest.
# Not built: build-composite/build.gradle.kts reads the FROM lines into FixersBootImages, and Dependabot
# (docker ecosystem) keeps them current. The run image must be the one the builder names: bump them together.
FROM paketobuildpacks/builder-noble-java-tiny:0.0.229@sha256:f616c46dd355a489e126a650cb72978e4fe12615f65c6982dea08589df4dabc7 AS builder
FROM paketobuildpacks/ubuntu-noble-run-tiny:0.0.168@sha256:48d704d3531528490263c2d61849af36184fc074e735a08d231dc12b0ac0bec8 AS run-image
FROM paketobuildpacks/health-checker:2.14.6@sha256:556692578e02d62067485904f66505baf76869d0ea23f1e819936d46d0f37459 AS health-checker
