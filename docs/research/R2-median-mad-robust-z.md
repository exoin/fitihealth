# R2 Research Report: Median/MAD Robust Z-Scores and Daily Feature Completeness

**Milestone:** R2 (Research Gate before Milestone M3 — no app code, no test code, no Gradle changes)
**Date:** 2026-11-30
**Project Context:** FiTi Health will implement a pure-Kotlin personal baseline engine in Milestone M3 (JVM unit tests only, zero Android dependencies). For each daily passive-sensing feature, the engine compares today's value (`x_t`) against a rolling 14-day personal baseline using median/MAD robust Z-scores and computes `data_completeness`. Missing days (airplane mode, paused collection, technical silence) and repeated identical values (e.g., zero-count days causing `MAD = 0`) are routine in passive sensing.

**Clinical & Product Boundary (`docs/plan.md` Sections 0 and 4.6):**
FiTi Health is a feasibility prototype of a privacy architecture and is **not** clinically validated to detect distress. Robust Z-scores quantify statistical deviation from a person's recent 14-day history only; any downstream mismatch threshold (such as `z >= 0.70` paired with `EMA >= 4`) is an **`UNVERIFIED` hypothesis** and must never be presented as clinically validated (`docs/plan.md`, 2026-11-30) [`SOURCE-VERIFIED`].

**Verification Tag Legend (permitted tags for R2):**
- `SOURCE-VERIFIED` — Directly confirmed in peer-reviewed statistical literature, authoritative statistical handbooks, or official software documentation.
- `DERIVED-MATH` — Derived analytically or verified by exact IEEE-754 floating-point arithmetic from verified definitions.
- `UNVERIFIED` — Design choice or empirical hypothesis not established as clinically or universally optimal by primary sources.

---

## 1. Exact Definitions: Sample Median and MAD

### 1.1 Sample Median (`median`)

Given a finite non-empty sequence of $n \ge 1$ finite real observations $x_1, x_2, \dots, x_n \in \mathbb{R}$, let $x_{(1)} \le x_{(2)} \le \dots \le x_{(n)}$ denote the sorted order statistics (0-indexed in Kotlin as `s[0] <= s[1] <= ... <= s[n - 1]`).

**Recommended M3 specification (ONE rule):**
$$\text{median}(x) = \begin{cases} x_{((n + 1)/2)} & \text{if } n \text{ is odd} \quad (\text{0-indexed: } s[\lfloor n/2 \rfloor]) \\ \dfrac{x_{(n/2)} + x_{(n/2 + 1)}}{2} & \text{if } n \text{ is even} \quad (\text{0-indexed: } (s[n/2 - 1] + s[n/2]) / 2.0) \end{cases}$$

- This is the standard textbook sample median used in robust statistics (Huber, 1981, *Robust Statistics*, John Wiley & Sons; NIST/SEMATECH e-Handbook of Statistical Methods, Section 1.3.5.17, https://www.itl.nist.gov/div898/handbook/eda/section3/eda35h.htm) and R's default `stats::mad(..., low = FALSE, high = FALSE)` (R Core Team, https://stat.ethz.ch/R-manual/R-devel/library/stats/html/mad.html) [`SOURCE-VERIFIED`].
- **Rejected alternative (`low`-median / `high`-median for even $n$):** Taking only the lower or upper middle order statistic (`low = TRUE` or `high = TRUE` in R's `stats::mad`) introduces directional asymmetry on small even windows ($n \in \{8, 10, 12, 14\}$) and disagrees with standard textbook and R default behavior (R Core Team, https://stat.ethz.ch/R-manual/R-devel/library/stats/html/mad.html) [`SOURCE-VERIFIED`].
- **Overflow-safe midpoint form:** In IEEE-754 `Double` arithmetic, compute `s[mid - 1] + (s[mid] - s[mid - 1]) / 2.0` (algebraically identical to `(s[mid - 1] + s[mid]) / 2.0` on normal magnitudes, while avoiding overflow if inputs approach `Double.MAX_VALUE / 2`) [`DERIVED-MATH`].

### 1.2 Median Absolute Deviation (`MAD`)

**Recommended M3 specification (ONE rule):**
$$\text{MAD}(x) = \text{median}_{1 \le i \le n}\!\left(\left|x_i - \text{median}(x)\right|\right)$$

- First compute $\tilde{x} = \text{median}(x)$ using Section 1.1; next form the $n$ absolute deviations $d_i = |x_i - \tilde{x}|$; finally compute $\text{median}(d)$ using the exact same odd/even rule from Section 1.1 (Huber, 1981; Rousseeuw & Croux, 1993, *JASA*, 88(424), 1273–1283, https://doi.org/10.1080/01621459.1993.10476408; Leys et al., 2013, *J. Exp. Soc. Psychol.*, 49(4), 764–766, https://doi.org/10.1016/j.jesp.2013.03.013) [`SOURCE-VERIFIED`].
- **Breakdown point:** Both the sample median and the MAD achieve a **50% breakdown point** — up to nearly half of the baseline values can be arbitrarily corrupted without driving the location or scale estimate to infinity (Huber, 1981; Rousseeuw & Croux, 1993, https://doi.org/10.1080/01621459.1993.10476408; Leys et al., 2013, https://doi.org/10.1016/j.jesp.2013.03.013) [`SOURCE-VERIFIED`]. By contrast, the sample mean and sample standard deviation have a **0% breakdown point** (a single extreme day can corrupt both arbitrarily) [`SOURCE-VERIFIED`].

---

## 2. The `1.4826` Consistency Constant

### 2.1 Exact Mathematical Origin

Let $X \sim \mathcal{N}(\mu, \sigma^2)$ with standard normal cumulative distribution function $\Phi$. Because the normal distribution is symmetric around $\mu$, the population median is $\mu$, and the population MAD satisfies:
$$P(|X - \mu| \le \text{MAD}) = \frac{1}{2}$$
Standardizing via $Z = (X - \mu)/\sigma \sim \mathcal{N}(0, 1)$:
$$P\!\left(|Z| \le \frac{\text{MAD}}{\sigma}\right) = 2\,\Phi\!\left(\frac{\text{MAD}}{\sigma}\right) - 1 = \frac{1}{2} \implies \Phi\!\left(\frac{\text{MAD}}{\sigma}\right) = \frac{3}{4} = 0.75$$
Therefore:
$$\frac{\text{MAD}}{\sigma} = \Phi^{-1}(0.75) \approx 0.6744897501960817$$
and the asymptotic consistency factor $k$ such that $E[k \cdot \text{MAD}] \to \sigma$ under normality is:
$$k = \frac{1}{\Phi^{-1}(0.75)} \approx 1.482602218505602$$
(Rousseeuw & Croux, 1993, https://doi.org/10.1080/01621459.1993.10476408; Leys et al., 2013, https://doi.org/10.1016/j.jesp.2013.03.013; NIST/SEMATECH e-Handbook Section 1.3.5.17, https://www.itl.nist.gov/div898/handbook/eda/section3/eda35h.htm; exact IEEE-754 double values verified via `statistics.NormalDist().inv_cdf(0.75)`) [`SOURCE-VERIFIED` / `DERIVED-MATH`].

Equivalently, Iglewicz & Hoaglin (1993) and NIST Section 1.3.5.17 write the modified Z-score with the numerator factor $0.6745 \approx \Phi^{-1}(0.75)$:
$$M_i = \frac{0.6745\,(x_i - \tilde{x})}{\text{MAD}} = \frac{x_i - \tilde{x}}{(1 / 0.6745)\,\text{MAD}}$$
(Iglewicz & Hoaglin, 1993, *How to Detect and Handle Outliers*, ASQ Quality Press, Vol. 16; NIST Section 1.3.5.17, https://www.itl.nist.gov/div898/handbook/eda/section3/eda35h.htm) [`SOURCE-VERIFIED`].

### 2.2 Normal-Distribution Assumption and Passive-Sensing Caveat

- Scaling MAD by $1.4826$ makes $\hat{\sigma}_{\text{MAD}} = 1.4826 \cdot \text{MAD}$ a consistent estimator of $\sigma$ **only when the underlying population is normal** (Rousseeuw & Croux, 1993, https://doi.org/10.1080/01621459.1993.10476408; Leys et al., 2013, https://doi.org/10.1016/j.jesp.2013.03.013) [`SOURCE-VERIFIED`].
- Passive-sensing daily counts and durations (e.g., unlock counts, stationary/moving ratios, late-night screen events, mobility entropy) are frequently **right-skewed, bounded below at zero, discrete, or zero-inflated** [`UNVERIFIED` as a population claim before M5–M8 field data; standard behavioral sensing caveat].
- Consequently, on FiTi Health features, a robust Z-score of e.g. `+2.0` must **not** be interpreted as a Gaussian tail probability ($p \approx 0.023$), nor as a validated clinical cutoff; it is strictly a dimensionless, outlier-resistant standardized deviation relative to the individual's 14-day median and MAD [`DERIVED-MATH` / `UNVERIFIED` for any clinical probability interpretation].

### 2.3 ONE Recommended Floating-Point Constant for M3

| Candidate Constant | Exact Value Used | Relative Deviation from Exact $1/\Phi^{-1}(0.75)$ | Decision |
| --- | --- | --- | --- |
| **`1.4826`** | `1.4826` | `1.496 ppm` (`0.00015%`) | **RECOMMENDED for M3** |
| Full IEEE-754 double `1 / Phi^-1(0.75)` | `1.482602218505602` | `0.000 ppm` | Rejected for M3 |
| Reciprocal of `0.6745` (NIST / Iglewicz & Hoaglin 4-digit rounding) | `1.4825796886582654` (`1 / 0.6745`) | `15.196 ppm` (`0.00152%`) | Rejected for M3 |

**Recommendation:** Define `const val MAD_CONSISTENCY_CONSTANT: Double = 1.4826` and compute:
$$z_t = \frac{x_t - \tilde{x}}{1.4826 \cdot \text{MAD}}$$

**Justification:**
1. **Standard cross-ecosystem parity:** `1.4826` is the exact default in R's `stats::mad(x, constant = 1.4826)` (https://stat.ethz.ch/R-manual/R-devel/library/stats/html/mad.html), Leys et al. (2013, https://doi.org/10.1016/j.jesp.2013.03.013), Rousseeuw & Croux (1993, https://doi.org/10.1080/01621459.1993.10476408), and `docs/plan.md` Gate R2 [`SOURCE-VERIFIED`].
2. **Negligible numerical gap vs exact `1 / Phi^-1(0.75)`:** The difference between `1.4826` and `1.482602218505602` is `0.000002218505602` (`1.496` parts per million). On Example 1 (`z = 2.585547911` vs `2.585544042`), the two agree to 5 decimal places — many orders of magnitude smaller than finite-sample MAD sampling noise at $n \in [7, 14]$ [`DERIVED-MATH`].
3. **Why reject `1.482602218505602`:** Offers zero statistical improvement on 7–14 day non-Gaussian behavioral windows while causing unnecessary ~`1.5e-6` mismatches against R `stats::mad` outputs and hand-checked test vectors [`DERIVED-MATH`].
4. **Why reject `0.6745` (`1 / 0.6745`):** `0.6745` is a 4-significant-digit rounding of `0.67448975...` whose reciprocal (`1.4825797`) has a 10× larger rounding offset (`15.2 ppm`) than `1.4826` (`1.5 ppm`) and does not match R's `stats::mad` default [`DERIVED-MATH`].

---

## 3. Handling `MAD = 0` (Zero Dispersion / Implosion)

### 3.1 Why `MAD = 0` Happens in Passive Sensing

Because MAD is the median of $|x_i - \tilde{x}|$, $\text{MAD} = 0$ whenever strictly more than half of the baseline values are identical (or, for even $n$, when at least $n/2 + 1$ values are identical; if exactly $n/2$ values are identical on one side, the midpoint median shifts off the tied value so MAD remains non-zero). Rousseeuw & Croux (1993, https://doi.org/10.1080/01621459.1993.10476408) term this property **implosion** [`SOURCE-VERIFIED` / `DERIVED-MATH`].

In FiTi Health passive sensing, implosion is routine on discrete or sparse daily features — for example, a participant who has `0` late-night phone unlocks on 5 out of 8 baseline days (`[0, 0, 0, 0, 0, 1, 2, 3]`) has $\tilde{x} = 0$ and $\text{MAD} = 0$ [`DERIVED-MATH`].

### 3.2 Comparison of Published Approaches

| Approach | Primary Source(s) | Behavior at `MAD = 0` | Decision for FiTi Health & Sourced Reason |
| --- | --- | --- | --- |
| **Naive division** `(x_t - median) / (1.4826 * MAD)` | Iglewicz & Hoaglin (1993); NIST Section 1.3.5.17 (https://www.itl.nist.gov/div898/handbook/eda/section3/eda35h.htm) — leaves `MAD = 0` undefined | `0.0 / 0.0 = NaN` if `x_t == median`; `±Infinity` if `x_t != median` | **REJECTED.** Violates non-finite safety; `NaN`/`Infinity` breaks sorting, aggregation, and strict JSON schemas in M12/M13 [`SOURCE-VERIFIED` / `DERIVED-MATH`]. |
| **MeanAD fallback** `(x_t - median) / (1.253314 * MeanAD)` | IBM Documentation — Cognos Analytics, *Modified z-score* (https://www.ibm.com/docs/en/cognos-analytics); scale factor $\sqrt{\pi/2} \approx 1.25331414$ for normal MeanAD | Switches denominator from `1.4826 * MAD` to `1.253314 * MeanAD` when `MAD = 0` | **REJECTED for three reasons:** (1) **0% breakdown point** — $\text{MeanAD} = \frac{1}{n}\sum|x_i - \tilde{x}|$ is unboundedly corrupted by a single outlier (Huber, 1981; Rousseeuw & Croux, 1993, https://doi.org/10.1080/01621459.1993.10476408). On Example 4 (`[0,0,0,0,0,1,2,3]`, `x_t=4`), clean `MeanAD = 0.75` yields `z = 4.255`; replacing the single `3` with `300` inflates `MeanAD` to `37.875` and collapses `z` to `0.084`, completely masking the deviation [`DERIVED-MATH`]. (2) **Discontinuous estimator jump** between `MAD > 0` and `MAD = 0` days. (3) **Still divides by zero** when all baseline values are identical (`MeanAD = 0`). |
| **Additive denominator floor** `MAD + eps` (e.g., `1e-6`) | Ad-hoc engineering heuristic (no authoritative statistical citation) | Divides `delta` by `1.4826 * eps` | **REJECTED.** Produces arbitrary giant finite Z-scores (e.g., `1e6` or `1e12`) whose value depends entirely on the arbitrary floor and feature units (hours vs counts), distorting any downstream ranking [`DERIVED-MATH`]. |
| **Alternative high-breakdown scale estimators ($S_n$, $Q_n$)** | Rousseeuw & Croux (1993, https://doi.org/10.1080/01621459.1993.10476408) | Pairwise median scale ($S_n$) or 25th-percentile pairwise difference ($Q_n$); higher Gaussian efficiency (`58%` / `82%` vs MAD's `37%`) | **REJECTED for M3.** First, $Q_n$ and $S_n$ **also** have a 50% implosion breakdown point and still collapse to `0.0` whenever $>50\%$ of values are identical (e.g., on Example 3/4 with 5 of 8 zeros, $Q_n = 0.0$) [`SOURCE-VERIFIED` / `DERIVED-MATH`]. Second, `docs/plan.md` explicitly scopes M3 to median/MAD. May be reconsidered in a future version only if field data shows frequent near-50% tie regimes [`UNVERIFIED`]. |
| **Explicit Zero-Dispersion State (sealed result)** | Type-safe engineering contract grounded in Rousseeuw & Croux (1993) implosion analysis | Separates `x_t == median` (`robustZ = 0.0`) from `x_t != median` (`robustZ = null`, preserves `delta = x_t - median`) | **RECOMMENDED for M3.** Deterministic, mathematically honest, zero-`NaN`/zero-`Infinity`, preserves 50% breakdown point without fabricating scale [`DERIVED-MATH`]. |

### 3.3 ONE Recommended Deterministic Rule for FiTi Health

Let `scaledMad = 1.4826 * mad`, `delta = x_t - median`, and `ZERO_EPSILON = 1e-12` (see Section 6.1). Whenever `scaledMad <= ZERO_EPSILON`:

1. **Case A (`x_t == median`, i.e., `abs(delta) <= ZERO_EPSILON`):**
   Return **`ZeroDispersionAtMedian(median, observed = x_t, validSampleCount = n)`** with **`robustZ = 0.0`**.
   *Rationale:* Both the baseline spread and today's deviation from the baseline median are zero; today matches the user's constant baseline exactly, so standardized deviation is unambiguously `0.0` [`DERIVED-MATH`].

2. **Case B (`x_t != median`, i.e., `abs(delta) > ZERO_EPSILON`):**
   Return **`ZeroDispersionDeviation(median, observed = x_t, delta = delta, validSampleCount = n)`** with **`robustZ = null`** (explicitly absent, **never** `NaN`, **never** `±Infinity`, **never** a MeanAD-fabricated score).
   *Rationale:* A constant/zero-MAD baseline carries no non-zero scale unit by which to express `delta` in standard-deviation multiples. Returning a distinct sealed state preserves the exact signed `delta` (`x_t - median`) so downstream layers (M11–M14) know a departure from a flat baseline occurred without inventing a distorted Z-score [`DERIVED-MATH`].

---

## 4. Short Windows (`n < 7`), Self-Exclusion, and Missing Days

### 4.1 Minimum Valid Sample Threshold (`n >= 7`)

**Recommended M3 specification (ONE rule):** Require at least **`minValidSamples = 7`** finite historical observations inside the 14-day baseline window before computing a median/MAD robust Z-score. When `validSampleCount < 7`, return **`InsufficientBaseline(validSampleCount = n, requiredSampleCount = 7)`** with `robustZ = null`.

**Justification:**
1. **Statistical instability at very small $n$:** MAD has low asymptotic Gaussian efficiency (`37%`) and high finite-sample variance when $n$ is tiny; finite-sample consistency factors fluctuate strongly for $n < 7$ (Rousseeuw & Croux, 1993, https://doi.org/10.1080/01621459.1993.10476408; Leys et al., 2013, https://doi.org/10.1016/j.jesp.2013.03.013) [`SOURCE-VERIFIED`]. For $n \le 5$, just 3 tied days trigger `MAD = 0`, and for $n \le 2$, MAD has essentially zero degrees of freedom [`DERIVED-MATH`].
2. **Weekly behavioral cycle coverage:** Seven valid days is the shortest span capable of covering one full 7-day weekly rhythm (weekdays plus weekend), preventing a weekend day from being scored solely against 2–3 weekdays [`UNVERIFIED` — domain rationale, not clinically validated].
3. **Milestone alignment:** Matches `docs/plan.md` Milestone M3 ("including MAD=0 and fewer than 7 samples", `docs/plan.md`, 2026-11-30) [`SOURCE-VERIFIED`]. Note: `n >= 7` is an architectural threshold, not a clinically validated optimum [`UNVERIFIED`].

### 4.2 Strict Self-Exclusion of Day `t` (`[t - 14 .. t - 1]`)

**Recommended M3 specification (ONE rule):** When scoring target day `t`, the rolling personal baseline window consists **strictly** of the preceding 14 calendar days **`[t - 14, t - 13, ..., t - 1]`**. Day `t` **MUST NOT** be included in its own baseline sample list.

**Justification:**
- Including `x_t` in the baseline introduces **masking / self-contamination** (Iglewicz & Hoaglin, 1993; Leys et al., 2013, https://doi.org/10.1016/j.jesp.2013.03.013): if `x_t` is an abrupt large shift, inserting `x_t` into a small window ($n = 7..14$) shifts the sample median toward `x_t` and expands MAD, artificially attenuating $|z_t|$ on the first day of change [`SOURCE-VERIFIED` / `DERIVED-MATH`].
- Self-exclusion also guarantees strict causal separation (past history `[t - 14 .. t - 1]` predicts today's expected range; today `x_t` is evaluated out-of-sample against that history) [`DERIVED-MATH`].

### 4.3 Exclusion of Missing / Null Days Without Zero-Imputation

**Recommended M3 specification (ONE rule):** Days in `[t - 14 .. t - 1]` where a feature is missing (`null` — due to airplane mode, phone powered off, paused collection, technical silence, or channel unavailability) are **omitted** from the baseline sample list. They are **never zero-imputed**.

**Justification:**
- Replacing missing days with `0.0` conflates *absence of measurement* with *zero behavioral activity* (e.g., `0.0` hours of sleep or `0` unlocks), pulling the personal median downward and artificially inducing `MAD = 0` when several days are missing [`DERIVED-MATH`].
- Omitting missing days reduces `validSampleCount` honestly; if too many days are missing so that `validSampleCount < 7`, the engine safely returns `InsufficientBaseline` instead of emitting a fabricated score [`DERIVED-MATH`].

---

## 5. `data_completeness` Specification and Technical-Silence Interaction

### 5.1 ONE Deterministic Formula for Daily `data_completeness`

For a given day `t`, let:
- $E \in \mathbb{Z}$ (`expectedChannels`): the number of active, opted-in sensing channels expected to produce a daily feature value on day `t` (e.g., up to 4 channels in FiTi Health: Screen/sleep, Location, Activity, Interaction; or fewer if the participant opted out of or paused specific channels).
- $O \in \mathbb{Z}$ (`observedChannels`): the number of those expected channels that produced a valid, finite daily feature value on day `t`.

**Recommended M3 specification (ONE rule):**
$$\text{data\_completeness}(O, E) = \begin{cases} 0.0 & \text{if } E \le 0 \\ \dfrac{\min(\max(O, 0), E)}{E} & \text{if } E > 0 \end{cases}$$

In Kotlin:
```kotlin
fun computeDataCompleteness(observedChannels: Int, expectedChannels: Int): Double {
    if (expectedChannels <= 0) return 0.0
    val clampedObserved = observedChannels.coerceIn(0, expectedChannels)
    return clampedObserved.toDouble() / expectedChannels.toDouble()
}
```

**Guaranteed mathematical invariants (`DERIVED-MATH`):**
1. **Closed unit interval:** Always in `[0.0, 1.0]`.
2. **Zero-expected-channel guard:** When `expectedChannels == 0` (e.g., all collection paused or all toggles off) or `expectedChannels < 0` (defensive guard), returns `0.0` — **never** `0.0 / 0.0 = NaN` and **never** `±Infinity`.
3. **Out-of-bounds clamping:** `observedChannels < 0` clamps to `0.0`; `observedChannels > expectedChannels` clamps to `1.0`.
4. **Pure determinism:** No randomness, no wall-clock dependency, no external state.

### 5.2 Optional Companion Metric: Baseline Window Completeness

To avoid overloading `data_completeness` (which is a per-day channel coverage ratio in `[0.0, 1.0]`) with 14-day historical coverage, M3 may expose a separately named helper `computeWindowCompleteness(validDays: Int, windowDays: Int = 14): Double` using the exact same guarded ratio:
$$\text{window\_completeness}(n_{\text{valid}}, W) = \begin{cases} 0.0 & \text{if } W \le 0 \\ \dfrac{\min(\max(n_{\text{valid}}, 0), W)}{W} & \text{if } W > 0 \end{cases}$$
For example, 6 valid days in a 14-day span gives `window_completeness = 6 / 14 = 0.428571429` [`DERIVED-MATH`].

### 5.3 Interaction Between Missing / Technical-Silence Days and the 14-Day Baseline Window

1. **Full technical-silence or paused day (M9):** When a day is flagged `technical_silence` (e.g., 20h of airplane mode, device powered off, or collection paused per `docs/plan.md` M9), no feature channel is zero-imputed. The day's `data_completeness` reflects actual observed channels (typically `0.0`), and the absent feature values are omitted (`null`) from each feature's `[t - 14 .. t - 1]` baseline window [`DERIVED-MATH`].
2. **Partial-channel day:** If 3 of 4 expected channels produce valid finite values and 1 channel fails (`data_completeness = 0.75`), the 3 valid channels contribute normally to their respective per-feature 14-day baselines while the 1 missing channel is omitted from its own feature baseline only [`UNVERIFIED` — per-feature independence design rule; avoids discarding valid signals when an unrelated sensor fails, e.g., GPS unavailable indoors while screen unlocks remain valid].
3. **Degraded window safety:** Because missing/technical-silence days reduce `validSampleCount` without adding synthetic zeros, extended outages automatically trip the `n < 7` guard (`InsufficientBaseline`), preventing misleading Z-scores after prolonged phone-off periods [`DERIVED-MATH`].

---

## 6. Floating-Point Safety and Pure-Kotlin API Contract for M3

### 6.1 IEEE-754 Epsilon Rule for `MAD == 0`

Binary IEEE-754 `Double` cannot represent many simple decimals exactly (e.g., `0.1 + 0.2 = 0.30000000000000004 ≠ 0.3`). Consider an 8-day constant baseline whose entries are four `0.3` values and four `0.1 + 0.2` values:
- Mathematically all 8 entries are identical (`0.3`), so true `MAD = 0`.
- In IEEE-754 `Double`, `median = 0.30000000000000004`, `MAD = 2.7755575615628914e-17`, and `1.4826 * MAD = 4.1150416407731425e-17`.
- Without an epsilon guard, evaluating `x_t = 0.5` would pass `scaledMad == 0.0` and silently return `robustZ = 4.860218132869818e15` (`~4.86 × 10^15`) [`DERIVED-MATH`].

**Recommended M3.1 magnitude-scaled tolerance rule (`DERIVED-MATH`):**
- Keep `const val ZERO_EPSILON: Double = 1e-12` as the base tolerance factor.
- Compute the magnitude-scaled tolerance:
  $$\text{tolerance} = \text{zeroEpsilon} \times \max(1.0, |\text{median}|)$$
- Treat `scaledMad <= tolerance` as zero dispersion (`MAD == 0`).
- Inside zero-dispersion handling, treat `abs(delta) <= tolerance` as `x_t == median` (`ZeroDispersionAtMedian`), and `abs(delta) > tolerance` as `ZeroDispersionDeviation`.
- **Rationale (`DERIVED-MATH`):** An unscaled absolute `1e-12` fails well before `1e9`: in IEEE-754 `Double`, one unit in the last place (`ulp`) near `1e4` is already `1.8189894035458565e-12 > 1e-12`, and near `3.0e5` is `5.820766091346741e-11`, so an 8-day constant baseline whose entries differ only by `1 ulp` (`4` copies of `3.0e5` and `4` copies of `3.0e5.nextUp()`) yields `scaledMad = 4.314933903515339e-11 > 1e-12` and would falsely emit a spurious `robustZ ≈ 2.32 × 10^11` under an absolute `1e-12` cutoff. Scaling by `max(1.0, abs(median))` keeps the `1e-12` floor for `|median| <= 1.0` while scaling proportionally to `|median|` (~4.5 orders of magnitude above `ulp(median)`) for arbitrarily large finite magnitudes, without masking genuine real-unit spread (e.g., `±1.0` at `3.0e5` has `scaledMad = 5.1891 >> 3.0e-7`) [`DERIVED-MATH`].

### 6.2 Handling Non-Finite Inputs (`NaN`, `+Infinity`, `-Infinity`) and Overflow

1. **Target observation `x_t`:** If `x_t` is `null` or `!x_t.isFinite()` (`Double.isNaN(x_t)` or `Double.isInfinite(x_t)`), immediately return `RobustZResult.InvalidInput(InvalidInputReason.OBSERVED_NON_FINITE)` [`DERIVED-MATH`].
2. **Baseline history `[t - 14 .. t - 1]`:** Filter out `null` and non-finite (`!isFinite()`) entries **before** checking `validSampleCount < minValidSamples` and before sorting. Treating non-finite historical entries as missing guarantees `NaN` or `±Infinity` can never enter the median or MAD calculation [`DERIVED-MATH`].
3. **Post-condition overflow guard:** Even with finite inputs, extreme values near `Double.MAX_VALUE` can overflow `delta = x_t - median`, `scaledMad = 1.4826 * mad`, or `delta / scaledMad` to `±Infinity` or `NaN`. Before returning `Computed`, verify `median.isFinite() && mad.isFinite() && scaledMad.isFinite() && delta.isFinite() && robustZ.isFinite()`; if any check fails, return `RobustZResult.InvalidInput(InvalidInputReason.NUMERIC_OVERFLOW)` [`DERIVED-MATH`].
4. **Global invariant:** No field of any returned `RobustZResult` or `computeDataCompleteness(...)` ever contains `NaN` or `±Infinity` [`DERIVED-MATH`].

### 6.3 Signed vs Absolute Robust Z Output

**Recommendation:** Return **signed** `robustZ = (x_t - median) / (1.4826 * MAD)` (not `abs(z)`).

**Rationale:**
- Direction carries essential meaning for behavioral passive sensing: a `-3.85` sleep duration deviation (sharp sleep drop) is qualitatively different from `+3.85` (unusually long sleep), and `+2.59` screen unlocks differs from `-2.59` [`DERIVED-MATH`].
- Any downstream step that needs unsigned magnitude (such as exploratory threshold comparisons in later milestones) can trivially compute `abs(robustZ)`, whereas discarding sign in M3 irreversibly destroys directional information [`DERIVED-MATH`].

### 6.4 Proposed Pure-Kotlin API Contract for Milestone M3

Pure Kotlin (`kotlin.*` only; **zero** `android.*` imports, runnable directly under JVM unit tests):

```kotlin
package com.fiti.health.sensing.baseline

data class BaselineConfig(
    val windowDays: Int = 14,
    val minValidSamples: Int = 7,
    val consistencyConstant: Double = 1.4826,
    val zeroEpsilon: Double = 1e-12,
) {
    init {
        require(windowDays > 0) { "windowDays must be > 0" }
        require(minValidSamples in 1..windowDays) { "minValidSamples must be in 1..windowDays" }
        require(consistencyConstant.isFinite() && consistencyConstant > 0.0) {
            "consistencyConstant must be finite and > 0"
        }
        require(zeroEpsilon.isFinite() && zeroEpsilon >= 0.0) {
            "zeroEpsilon must be finite and >= 0"
        }
    }
}

enum class InvalidInputReason {
    OBSERVED_NULL,
    OBSERVED_NON_FINITE,
    NUMERIC_OVERFLOW,
}

sealed interface RobustZResult {
    data class Computed(
        val median: Double,
        val mad: Double,
        val scaledMad: Double,
        val delta: Double,
        val robustZ: Double,
        val validSampleCount: Int,
    ) : RobustZResult

    data class ZeroDispersionAtMedian(
        val median: Double,
        val observed: Double,
        val validSampleCount: Int,
    ) : RobustZResult {
        val robustZ: Double get() = 0.0
    }

    data class ZeroDispersionDeviation(
        val median: Double,
        val observed: Double,
        val delta: Double,
        val validSampleCount: Int,
    ) : RobustZResult

    data class InsufficientBaseline(
        val validSampleCount: Int,
        val requiredSampleCount: Int,
    ) : RobustZResult

    data class InvalidInput(
        val reason: InvalidInputReason,
    ) : RobustZResult
}

/** Convenience accessor: finite Double for Computed and ZeroDispersionAtMedian, null otherwise. */
fun RobustZResult.robustZOrNull(): Double? = when (this) {
    is RobustZResult.Computed -> robustZ
    is RobustZResult.ZeroDispersionAtMedian -> robustZ
    is RobustZResult.ZeroDispersionDeviation -> null
    is RobustZResult.InsufficientBaseline -> null
    is RobustZResult.InvalidInput -> null
}
```

**Window-slicing helper contract (enforcing self-exclusion `[t - 14 .. t - 1]`):**
In addition to `evaluateRobustZ(baselineHistory: List<Double?>, observed: Double?, config: BaselineConfig = BaselineConfig())`, M3 should expose a day-indexed overload `evaluateForDay(dailyValuesByEpochDay: Map<Long, Double?>, targetEpochDay: Long, config: BaselineConfig = BaselineConfig()): RobustZResult` that deterministically extracts `(targetEpochDay - config.windowDays until targetEpochDay).map { dailyValuesByEpochDay[it] }` — structurally guaranteeing that `targetEpochDay` (`day t`) is **never** included in its own baseline window [`DERIVED-MATH`].

---

## 7. Five Worked Numeric Examples (Verified to ≥ 6 Decimal Places)

All arithmetic below was computed by hand from Sections 1–6 using `consistencyConstant = 1.4826`, `minValidSamples = 7`, `windowDays = 14`, and `zeroEpsilon = 1e-12`, and independently cross-checked in Python IEEE-754 double precision (`DERIVED-MATH`). M3 JVM unit tests must reproduce these exact values within `1e-9` (or `1e-6` where rounded to 6 decimal places).

---

### Example 1: Odd `n >= 7` Baseline with Normal Spread (Positive Deviation)

- **Scenario:** Daily phone unlock counts over 9 valid prior days (`[t - 14 .. t - 1]` with 5 missing days omitted), today `x_t = 75.0`.
- **Baseline input (`n = 9`, odd):** `[42.0, 45.0, 48.0, 50.0, 52.0, 55.0, 58.0, 60.0, 64.0]`
- **Step 1 — Check sample count:** $n = 9 \ge 7$ (pass).
- **Step 2 — Sample median (odd $n = 9$, index $\lfloor 9/2 \rfloor = 4$):**
  $$\tilde{x} = s[4] = 52.000000$$
- **Step 3 — Absolute deviations $|x_i - 52.0|$:**
  - Unsorted: `[10.0, 7.0, 4.0, 2.0, 0.0, 3.0, 6.0, 8.0, 12.0]`
  - Sorted: `[0.0, 2.0, 3.0, 4.0, 6.0, 7.0, 8.0, 10.0, 12.0]`
- **Step 4 — MAD (odd $n = 9$, index $4$):**
  $$\text{MAD} = 6.000000$$
- **Step 5 — Scaled MAD:**
  $$\text{scaledMad} = 1.4826 \times 6.0 = 8.895600$$
  Since $8.895600 > 10^{-12}$, dispersion is non-zero.
- **Step 6 — Signed deviation and robust Z:**
  $$\delta = 75.0 - 52.0 = +23.000000$$
  $$z_t = \frac{+23.0}{8.8956} = +2.585547911327\ldots \approx \mathbf{+2.585548}$$
- **Expected M3 result:**
  - Variant: `RobustZResult.Computed`
  - `median = 52.0`, `mad = 6.0`, `scaledMad = 8.8956`, `delta = 23.0`, `robustZ = 2.585547911327` (`±1e-9`), `validSampleCount = 9`.
  - *(Precision check: using exact $1/\Phi^{-1}(0.75)$ gives `+2.585544042`, differing by `3.87e-6`.)*

---

### Example 2: Even `n >= 7` Baseline with Extreme Historical Outlier (Negative Deviation; Robustness vs Mean/SD)

- **Scenario:** Estimated daily sleep duration (hours) over 10 valid prior days containing one severe sensor/logging outlier (`22.0` hours, e.g., phone left stationary on a table all day); today `x_t = 5.4` hours.
- **Baseline input (`n = 10`, even):** `[6.8, 7.0, 7.1, 7.2, 7.3, 7.5, 7.6, 7.8, 8.0, 22.0]`
- **Step 1 — Check sample count:** $n = 10 \ge 7$ (pass).
- **Step 2 — Sample median (even $n = 10$, average of indices $4$ and $5$):**
  $$\tilde{x} = \frac{s[4] + s[5]}{2} = \frac{7.3 + 7.5}{2} = 7.400000$$
- **Step 3 — Absolute deviations $|x_i - 7.4|$:**
  - Unsorted: `[0.6, 0.4, 0.3, 0.2, 0.1, 0.1, 0.2, 0.4, 0.6, 14.6]`
  - Sorted: `[0.1, 0.1, 0.2, 0.2, 0.3, 0.4, 0.4, 0.6, 0.6, 14.6]`
- **Step 4 — MAD (even $n = 10$, average of indices $4$ and $5$):**
  $$\text{MAD} = \frac{0.3 + 0.4}{2} = 0.350000$$
- **Step 5 — Scaled MAD:**
  $$\text{scaledMad} = 1.4826 \times 0.35 = 0.518910$$
  Since $0.518910 > 10^{-12}$, dispersion is non-zero.
- **Step 6 — Signed deviation and robust Z:**
  $$\delta = 5.4 - 7.4 = -2.000000$$
  $$z_t = \frac{-2.0}{0.51891} = -3.854232911295\ldots \approx \mathbf{-3.854233}$$
- **Robustness comparison against classic mean/SD (why MAD is used):**
  - Sample mean $\bar{x} = 88.3 / 10 = 8.830000$ hours; sample SD $s = 4.642090$ hours (inflated ~9× by the single `22.0` outlier).
  - Classic Z-score $= (5.4 - 8.83) / 4.642090 = \mathbf{-0.738891}$ — the single historical outlier masks a sharp 2-hour sleep drop into a minor sub-1-SD fluctuation, whereas median/MAD preserves `-3.854233` [`DERIVED-MATH`].
- **Expected M3 result:**
  - Variant: `RobustZResult.Computed`
  - `median = 7.4`, `mad = 0.35`, `scaledMad = 0.51891`, `delta = -2.0`, `robustZ = -3.854232911295` (`±1e-9`), `validSampleCount = 10`.

---

### Example 3: `MAD = 0` with `x_t == median`

- **Scenario:** Late-night unlock count over 8 valid prior days where 5 of 8 days had `0` unlocks (`62.5%` ties); today `x_t = 0.0`.
- **Baseline input (`n = 8`, even):** `[0.0, 0.0, 0.0, 0.0, 0.0, 1.0, 2.0, 3.0]`
- **Step 1 — Check sample count:** $n = 8 \ge 7$ (pass).
- **Step 2 — Sample median (even $n = 8$, indices $3$ and $4$):**
  $$\tilde{x} = \frac{0.0 + 0.0}{2} = 0.000000$$
- **Step 3 — Absolute deviations $|x_i - 0.0|$ (sorted):** `[0.0, 0.0, 0.0, 0.0, 0.0, 1.0, 2.0, 3.0]`
- **Step 4 — MAD (indices $3$ and $4$):**
  $$\text{MAD} = \frac{0.0 + 0.0}{2} = 0.000000 \implies \text{scaledMad} = 0.000000 \le 10^{-12}$$
- **Step 5 — Zero-dispersion branch:**
  $$\delta = 0.0 - 0.0 = 0.000000, \quad |\delta| \le 10^{-12}$$
- **Expected M3 result:**
  - Variant: `RobustZResult.ZeroDispersionAtMedian`
  - `median = 0.0`, `observed = 0.0`, `robustZ = 0.0`, `validSampleCount = 8`.
  - No `NaN`, no `Infinity`.

---

### Example 4: `MAD = 0` with `x_t != median`

- **Scenario:** Same 8-day zero-inflated baseline as Example 3, but today `x_t = 4.0` late-night unlocks.
- **Baseline input (`n = 8`, even):** `[0.0, 0.0, 0.0, 0.0, 0.0, 1.0, 2.0, 3.0]`
- **Step 1–4:** Identical to Example 3: $n = 8 \ge 7$, $\tilde{x} = 0.000000$, $\text{MAD} = 0.000000$, $\text{scaledMad} = 0.000000 \le 10^{-12}$.
- **Step 5 — Zero-dispersion branch:**
  $$\delta = 4.0 - 0.0 = +4.000000, \quad |\delta| = 4.0 > 10^{-12}$$
- **Expected M3 result:**
  - Variant: `RobustZResult.ZeroDispersionDeviation`
  - `median = 0.0`, `observed = 4.0`, `delta = 4.0`, `validSampleCount = 8`, `robustZOrNull() == null`.
  - Strictly **never** `NaN` and **never** `+Infinity`.

---

### Example 5: Short Window (`n = 6 < 7` Valid Days in a 14-Day Span with Missing Days) + `data_completeness`

- **Scenario:** A 14-day rolling window `[t - 14 .. t - 1]` containing 8 missing days (`null` due to airplane mode / technical silence) and 6 valid days; today `x_t = 65.0`. On day `t`, 3 of 4 expected sensing channels succeeded.
- **Raw 14-day window:** `[null, 40.0, null, 44.0, null, null, 46.0, 48.0, null, 50.0, null, null, 52.0, null]`
- **Step 1 — Filter missing days without zero-imputation:**
  - Valid finite samples: `[40.0, 44.0, 46.0, 48.0, 50.0, 52.0]` ($n = 6$).
  - Missing days are **not** replaced with `0.0`.
- **Step 2 — Check sample count:** $n = 6 < 7$ (fails minimum baseline requirement).
- **Step 3 — Completeness calculations:**
  - Daily channel `data_completeness(observed = 3, expected = 4)` $= 3.0 / 4.0 = \mathbf{0.750000}$.
  - Companion `window_completeness(validDays = 6, windowDays = 14)` $= 6.0 / 14.0 = \mathbf{0.428571429}$ (`0.428571` to 6 d.p.).
  - Zero-expected guard: `data_completeness(observed = 0, expected = 0)` $= \mathbf{0.000000}$ (not `NaN`).
- **Expected M3 result:**
  - Variant: `RobustZResult.InsufficientBaseline`
  - `validSampleCount = 6`, `requiredSampleCount = 7`, `robustZOrNull() == null`.
  - `data_completeness = 0.75`, `window_completeness = 0.428571429` (`±1e-9`).

---

## 8. Proposed M3 JVM Unit Test List

All tests below run purely on the JVM (`./gradlew :app:testDebugUnitTest`), with zero Android framework imports:

1. **`workedExample1_oddBaselineNormalSpread_matchesHandCalculatedPositiveZ`**: Reproduces Example 1 (`median = 52.0`, `mad = 6.0`, `scaledMad = 8.8956`, `delta = 23.0`, `robustZ = 2.585547911327 ± 1e-9`).
2. **`workedExample2_evenBaselineWithExtremeOutlier_resistsOutlierAndMatchesNegativeZ`**: Reproduces Example 2 (`median = 7.4`, `mad = 0.35`, `scaledMad = 0.51891`, `delta = -2.0`, `robustZ = -3.854232911295 ± 1e-9`).
3. **`workedExample3_madZeroAtMedian_returnsZeroDispersionAtMedianWithZeroZ`**: Reproduces Example 3 (`ZeroDispersionAtMedian`, `robustZ = 0.0`, `robustZOrNull() == 0.0`).
4. **`workedExample4_madZeroAwayFromMedian_returnsZeroDispersionDeviationWithoutInfinityOrNaN`**: Reproduces Example 4 (`ZeroDispersionDeviation`, `delta = 4.0`, `robustZOrNull() == null`).
5. **`workedExample5_shortWindowSixValidOutOfFourteen_returnsInsufficientBaselineWithoutZeroImputation`**: Reproduces Example 5 (`InsufficientBaseline(validSampleCount = 6, requiredSampleCount = 7)`, `robustZOrNull() == null`, verifying `null` days are never zero-imputed).
6. **`boundary_emptyBaseline_n0_returnsInsufficientBaseline`**: `baseline = emptyList()`, `n = 0` -> `InsufficientBaseline(0, 7)`.
7. **`boundary_singleSample_n1_returnsInsufficientBaseline`**: `baseline = listOf(10.0)`, `n = 1` -> `InsufficientBaseline(1, 7)`.
8. **`boundary_sixVsSevenSamples_exactMinimumThreshold`**: Same series at `n = 6` returns `InsufficientBaseline(6, 7)`, while adding a 7th valid finite sample (`n = 7`) returns `Computed` (or zero-dispersion variant).
9. **`baselineOrderInvariance_shuffledInputProducesIdenticalResult`**: Permuting Example 1 and Example 2 input lists produces bit-identical `median`, `mad`, `scaledMad`, `delta`, and `robustZ`.
10. **`selfExclusion_targetDayExcludedFromRolling14DayWindow`**: Using `evaluateForDay`, placing an extreme value (`10_000.0`) on `targetEpochDay` (`day t`) does not alter `median`, `mad`, or `validSampleCount` computed from `[t - 14 .. t - 1]`; values older than `t - 14` or newer than `t - 1` are also excluded.
11. **`signedSymmetry_positiveAndNegativeEquidistantObservationsHaveOppositeSigns`**: `median + d` and `median - d` yield `+z` and `-z` with equal magnitude.
12. **`nonFiniteObserved_nullNaNPosInfNegInf_returnsInvalidInput`**: `observed` in `{null, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}` returns `InvalidInput` with never any `NaN`/`Infinity`.
13. **`nonFiniteBaselineEntries_filteredOutBeforeCountingAndSorting`**: Baseline containing `Double.NaN` and `±Infinity` filters them out cleanly; if remaining finite count $\ge 7$, computes normally; if filtering drops count to `< 7`, returns `InsufficientBaseline`.
14. **`ieee754FloatingPointDust_constantBaselineWithRoundingError_treatedAsZeroDispersion`**: Baseline `[0.3, 0.3, 0.3, 0.3, 0.1 + 0.2, 0.1 + 0.2, 0.1 + 0.2, 0.1 + 0.2]` with `x_t = 0.5` yields `ZeroDispersionDeviation` (`robustZOrNull() == null`) rather than `~4.86e15`, and with `x_t = 0.3` yields `ZeroDispersionAtMedian` (`robustZ = 0.0`).
15. **`numericOverflowGuard_extremeFiniteInputsReturnInvalidInputInsteadOfInfinity`**: Finite extreme inputs causing `delta / scaledMad` to overflow IEEE-754 `Double` return `InvalidInput(NUMERIC_OVERFLOW)` rather than `±Infinity`.
16. **`dataCompleteness_nominalZeroExpectedAndOutOfBoundsClamping`**: Verifies `(3, 4) -> 0.75`, `(4, 4) -> 1.0`, `(0, 4) -> 0.0`, `(0, 0) -> 0.0` (no `NaN`), `(2, 0) -> 0.0`, `(2, -1) -> 0.0`, `(-1, 4) -> 0.0`, `(6, 4) -> 1.0`, plus `windowCompleteness(6, 14) -> 0.428571429 ± 1e-9` and `windowCompleteness(0, 0) -> 0.0`.

---

## 9. Primary Sources Index

1. **NIST/SEMATECH e-Handbook of Statistical Methods, Section 1.3.5.17 (*Detection of Outliers*):** National Institute of Standards and Technology, https://www.itl.nist.gov/div898/handbook/eda/section3/eda35h.htm (DOI: `10.18434/M32189`). Documents Iglewicz & Hoaglin's modified Z-score $M_i = 0.6745(x_i - \tilde{x})/\text{MAD}$ and $|M_i| > 3.5$ exploratory flag [`SOURCE-VERIFIED`].
2. **Iglewicz, B., & Hoaglin, D. C. (1993):** *How to Detect and Handle Outliers*. ASQC Basic References in Quality Control: Statistical Techniques, Vol. 16, ASQ Quality Press, Milwaukee, WI. Primary source for the modified Z-score formula and $0.6745 \approx \Phi^{-1}(0.75)$ scaling [`SOURCE-VERIFIED`].
3. **Leys, C., Ley, C., Klein, O., Bernard, P., & Licata, L. (2013):** *"Detecting outliers: Do not use standard deviation around the mean, use absolute deviation around the median"*, *Journal of Experimental Social Psychology*, 49(4), 764–766, https://doi.org/10.1016/j.jesp.2013.03.013. Primary source for `b = 1.4826` normal consistency factor, MAD's 50% breakdown point, and masking failure of mean/SD [`SOURCE-VERIFIED`].
4. **Rousseeuw, P. J., & Croux, C. (1993):** *"Alternatives to the Median Absolute Deviation"*, *Journal of the American Statistical Association*, 88(424), 1273–1283, https://doi.org/10.1080/01621459.1993.10476408. Primary source for $1/\Phi^{-1}(0.75) \approx 1.4826$, MAD's 50% breakdown point, `37%` Gaussian efficiency, implosion at `MAD = 0`, and comparison with $S_n$ / $Q_n$ [`SOURCE-VERIFIED`].
5. **Huber, P. J. (1981):** *Robust Statistics*. John Wiley & Sons, New York (2nd ed. with E. M. Ronchetti, 2009, https://doi.org/10.1002/9780470434697). Foundational treatment of breakdown points (`0%` for mean/SD/MeanAD vs `50%` for median/MAD) and robust scale estimation [`SOURCE-VERIFIED`].
6. **R Core Team, `stats::mad` Manual:** https://stat.ethz.ch/R-manual/R-devel/library/stats/html/mad.html. Official reference confirming `constant = 1.4826`, default arithmetic-midpoint even median (`low = FALSE, high = FALSE`), and `na.rm` omission behavior [`SOURCE-VERIFIED`].
7. **IBM Documentation — Cognos Analytics (*Modified z-score*):** https://www.ibm.com/docs/en/cognos-analytics. Reference documenting the rejected `1.253314 * MeanAD` fallback when `MAD = 0` [`SOURCE-VERIFIED`].

---

## 10. Change Log

- **2026-11-30 (M3.1):** Corrected Section 6.1 to replace the erroneous absolute-`1e-12` claim ("covers magnitudes up to `1e9`"; `ulp(1e4) ≈ 1.82e-12 > 1e-12`) with the magnitude-scaled tolerance rule `tolerance = zeroEpsilon * max(1.0, abs(median))`, tagged `DERIVED-MATH`.
