---
id: B-86
title: "Release plakat-core 0.1.0 on Maven Central"
status: done
priority: P2
size: XS
stage: stage-4-product
blocked_by: [B-82, B-83, B-85]
---

# B-86 — Release plakat-core 0.1.0 on Maven Central

The tree can publish to Central ([B-85](B-85-central-release-preflight.md)). A version on Central can never be replaced
or withdrawn, so the release is the owner's to start, after the verdict of pyatiletka's trial of the kits on its board (its B-20).

- **The release, in order**, once the owner says yes to 0.1.0 at a named commit of `main` whose `check` and `publish`
  runs are green:
  1. `git tag -a v0.1.0 -m "0.1.0" <sha> && git push origin v0.1.0`
  2. `gh workflow run central.yaml -R youndie/sborka -f repository=youndie/plakat-ui -f ref=v0.1.0 -f version=0.1.0 -f runner=macos-15 -f konan-cache=true -f gate=false`
  3. On the Central portal, read the staged deployment's files (six coordinates, each with its `.asc`), and press Publish.
  4. After `repo1.maven.org` lists 0.1.0 for every coordinate: one pull request that moves `version` to `0.1.1` and the
     README's installation to `mavenCentral()` with `io.github.youndie:plakat-core:0.1.0`, and a GitHub release naming the
     tag and the sborka run.
- **Why `gate=false` on `macos-15`.** The gate is this repository's `check`, whose goldens are a claim about the
  rasteriser of `macos-latest`, macOS 26 now (research D12); `central.yaml` offers `macos-15` or Linux. The gate
  is the green `check.yaml` and `publish.yaml` on the tagged commit, read before the dispatch. A Mac host, because the
  snapshots are published from one; Linux would be the first publication of this tree from Linux, unrehearsed.
- **What it waited for.** pyatiletka's B-20 verdict (2026-11-25): plakat-ui is ready once #34 and #35 are out and the
  board has taken them, as both widen a public API. They are [B-82](B-82-table-selected-row-and-pointer-density.md) and
  [B-83](B-83-dialog-wide-window.md). [B-84](B-84-progress-on-concrete.md), a progress bar's track on concrete, changes no
  signature and does not hold the release.
- **The question.** Release 0.1.0 once the board runs on the snapshot carrying B-82 and B-83? Who decides: the owner,
  answering B-20's question in pyatiletka too.

- AC: every coordinate answers on `repo1.maven.org`; a consumer with only `mavenCentral()` and `google()` resolves
  `io.github.youndie:plakat-core:0.1.0` and builds the README's snippet; the head is 0.1.1.

## Released (2026-12-03)

The owner said yes on 2026-12-03 and pressed Publish on the portal after the staged deployment was read.

- **Tag** `v0.1.0` on `2372f62`, a `main` commit whose `check` and `publish` runs were green.
- **Upload**: [sborka's `central.yaml` run](https://github.com/youndie/sborka/actions/runs/47147836734) on `macos-15`, `gate=false`; the run said the sources are identical
  to the tag, signed and uploaded six publications, and left deployment `0abebc91-31fe-40e3-8090-c4a4c50c6196` staged as `USER_MANAGED`.
- **What was read before Publish**: the snapshot built from the same commit — six coordinates, each with sources and
  javadoc jars; POM with MIT, scm and developer; desktop classes 65; Compose `compile` scope; every dependency on
  Central — and a scratch consumer on Java 21 that compiled the README's snippet and loaded the theme classes.
- **After**: every coordinate answers on `repo1.maven.org`; the README installs from `mavenCentral()`; the head is 0.1.1.
