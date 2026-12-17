---
id: B-87
title: "Release plakat-core 0.2.0 on Maven Central"
status: done
priority: P2
size: XS
stage: stage-4-product
---

# B-87 — Release plakat-core 0.2.0 on Maven Central

0.1.0 has been on Central since 2026-12-03 ([B-86](B-86-release-0-1-0-on-central.md)). Since then the move to sborka
0.5.0.142 ([#43](https://github.com/youndie/plakat-ui/pull/43): Kotlin 2.5.0, Compose Multiplatform 1.13.0) replaced
`PlakatTextField`'s `visualTransformation: VisualTransformation` with `outputTransformation: OutputTransformation?`.
Every call to it is binary-incompatible with 0.1.0, so the next release is 0.2.0, not 0.1.1. The owner said yes to
0.2.0 on 2026-12-17.

- **The release pull request** moves the head in `gradle.properties` to 0.2.0 and opens [CHANGELOG.md](../../CHANGELOG.md)
  with the 0.2.0 entry: the break with the call before and after, and the new requirements (Compose 1.13.0, Kotlin
  stdlib 2.5.0, Android API 37.1). The snapshot built from its merge commit is the tree that is tagged.
- **The release, in order**, as for 0.1.0, at the merge commit once its `check` and `publish` runs are green:
  1. `git tag -a v0.2.0 -m "0.2.0" <sha> && git push origin v0.2.0`
  2. `gh workflow run central.yaml -R youndie/sborka -f repository=youndie/plakat-ui -f ref=v0.2.0 -f version=0.2.0 -f runner=macos-15 -f konan-cache=true -f gate=false`
     (`gate=false` and `macos-15` for the reasons B-86 gives).
  3. On the Central portal, read the staged deployment's files (six coordinates, each with its `.asc`), and press Publish.
  4. After `repo1.maven.org` lists 0.2.0 for every coordinate: one pull request that moves `version` to `0.2.1`, the
     README's installation to `io.github.youndie:plakat-core:0.2.0` and this item to done, and a GitHub release whose
     body is the changelog's 0.2.0 entry, naming the tag and the sborka run.
- **The consumer.** pyatiletka is on the snapshot `0.1.1.32`, which already carries the break; a snapshot pin is not
  offered the release by Renovate, so it moves by hand, or stays.

- AC: every coordinate answers on `repo1.maven.org`; a consumer with only `mavenCentral()` and `google()` resolves
  `io.github.youndie:plakat-core:0.2.0` and builds the README's snippet; the head is 0.2.1.

## Released (2026-12-17)

The owner said yes on 2026-12-17 and pressed Publish on the portal.

- **Tag** `v0.2.0` on `dcc39c6`, the merge of #45, whose `check`, `publish` and `pages` runs were green.
- **Upload**: [sborka's `central.yaml` run](https://github.com/youndie/sborka/actions/runs/50122076105) on `macos-15`,
  `gate=false`; the run said the sources are identical to the tag. Its first attempt never got a runner and was rerun.
- **What was read before Publish**: the snapshot `0.2.0.33` built from the same commit — proba's consumer job on it with
  no defect, and a scratch desktop consumer on Java 21 that compiled the README's snippet and the changelog's
  `OutputTransformation` example and loaded the classes.
- **After**: every coordinate answers on `repo1.maven.org`; the README installs 0.2.0; the head is 0.2.1.
