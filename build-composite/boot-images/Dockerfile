# The images of the fixers Spring Boot image convention (BootImageConvention.kt), pinned by tag and digest.
# Not built: build-composite/build.gradle.kts reads the FROM lines into FixersBootImages, and Dependabot
# (docker ecosystem) keeps them current. The run image must be the one the builder names: bump them together.
FROM paketobuildpacks/builder-noble-java-tiny:0.0.240@sha256:8c3a13b1ed02ed8207018327b689adafcb115a2bd88534ba86e944cdc5de33af AS builder
FROM paketobuildpacks/ubuntu-noble-run-tiny:0.0.174@sha256:405f16b1fd888319ee474bc43c6ecb1cd5c050e4d90379d4e96099f33e3ecc5c AS run-image
FROM paketobuildpacks/health-checker:2.14.6@sha256:556692578e02d62067485904f66505baf76869d0ea23f1e819936d46d0f37459 AS health-checker
