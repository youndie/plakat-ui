---
id: B-88
title: "What kaputt's mutants say about four recent fixes"
status: open
priority: P3
size: S
stage: stage-4-product
---

# B-88 — What kaputt's mutants say about four recent fixes

`plakat-core` mutates through sborka's `io.github.youndie.sborka.mutation` convention (kaputt, youndie/kaputt#5). To see
what it finds, the lines of four recent fixes were replayed on `desktop` on 2026-12-21:

```bash
./gradlew --no-configuration-cache :plakat-core:mutationTest -Pmutation.targets=desktop -Pmutation.since=800c7e6~1 \
  "-Pmutation.target=*PlakatDialog.kt,*PlakatPullToRefresh.kt,*PlakatTooltip.kt,*PlakatPoster.kt,*PlakatTopAppBar.kt,*PlakatButton.kt,*PlakatFab.kt,*PlakatIconButton.kt,*PlakatListItem.kt,*PlakatNavigationDrawer.kt,*PlakatPress.kt"
```

106 mutants on lines changed since `800c7e6~1` in those files: 62 killed, 19 timed out, 25 survived (1 never
executed), in 556 s on an M1 (the instrumented baseline: 41 s). Counted on the lines each fix wrote (`git blame`):

| fix | killed | timed out | survived |
|---|---|---|---|
| `46ae2b3` a display title stays on its drawn sheet (B-70) | 46 | 19 | 23 |
| `800c7e6` a word turns over with its ground halfway back | 10 | 0 | 0 |
| `148402a` pull to refresh by mouse drag, the dialog sheet's cut | — | — | — |
| `d491abd` a press goes through a tooltip's plate (B-72) | — | — | — |

`148402a` and `d491abd` changed `@Composable` bodies, which kaputt does not mutate (its README, "Limitations"), and
`d491abd`'s `PlakatPopup` actuals were left out of this run: no mutant says how well their own tests hold them.

## Holes — a behaviour no test pins

All in `PlakatPoster.kt`, all in how much of its size a title keeps. `PlakatFixedSheetsTest` checks that a long title
stays on its sheet; a title set smaller than it needs to be stays on the sheet too, so a fit made too strict passes.

1. **Широкий's title fit** (`wideTitleFit`, 14 mutants): the room's width `size.width / 2 - margin` (`:812`, `2` → `3`,
   `-` → `+`, the origin `0` → `±1`), its height less the body (`:805`, the body's gap, size and line height), and the
   pitch (`:809`, `0.95` → `1.95`). No test asks that a Широкий title which fits its half keeps its size, or that one too
   long reaches the half's edge rather than stopping short of it.
2. **A turned block's corners** (`posterTitleFit`, `:770–773`, each corner's call removed): a title turned by
   `PlakatShape.AXIS` meets the room's edges with different corners, and the one test of the function
   (`a title that fits keeps its size and one that does not stops at the first edge it reaches`) is decided by a corner
   the others cover. A case where only the top-left or the bottom-left corner crosses an edge would kill them.
3. **The stripe's line pitch** (`:964`, `px + 2 * padY + gap * scale`, `+` → `-` twice, `2 * padY` → `2 / padY`): the
   registered stripe layout draws its lines at a pitch no test measures.

## Equivalent — or too small to see

- `:964`, `StripeGap.toPx() * scale` → `/ scale`: every test draws at scale 1.
- `:752`, `PI / 180` → `PI / 181`: the axis turns 0.6 % less; no fit in a test is that close to an edge, and no screen
  would show it.

## Done when

Holes 1–3 each have a test that kills its mutants (rerun the command above, narrowed with `-Pmutation.target`), or the
behaviour is declared as intended here with the reason.
