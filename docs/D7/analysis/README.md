# Reproduce the D7 quantitative analysis

The script implements the submitted D3 protocol, sections 2.4–2.9 and Appendix C. It uses Python 3.10 or later and only the standard library. The CSVs in this folder are blank templates. Copy them into the restricted study location and transcribe retained, consented data there. Keep participant records, populated CSVs, private JSON and the identity key outside the repository.

From the repository root, check the scoring code and the blank templates:

```sh
PYTHONDONTWRITEBYTECODE=1 python3 -m unittest discover -s docs/D7/analysis -v
python3 docs/D7/analysis/analyse_evaluation.py \
  docs/D7/analysis/tasks-template.csv docs/D7/analysis/questionnaire-template.csv
```

The self-tests create fictional rows in a temporary directory. They verify the calculations and input checks. The blank-template run should return `NO_RETAINED_DATA`, a planned maximum of 15 and null scores. Those checks provide software verification. An empty-input result establishes only that no observations were supplied to this run.

Run the actual analysis only on an approved data snapshot:

```sh
python3 docs/D7/analysis/analyse_evaluation.py \
  /private/study/tasks.csv /private/study/questionnaire.csv \
  --output /private/study/d7-analysis.json
```

The output flag creates a new file. The default output goes to the terminal, so use the flag for participant data. Preserve each approved input snapshot and its analysis together in restricted storage. Reset the inputs and rerun if withdrawal removes data. Report only the approved aggregate figures and deliberately de-identified excerpts. In a three-person group, even pseudonymised task patterns can permit identification.

## Task transcription

One row per retained participant and task. The accepted codes are `P01`–`P03` and `T1`–`T7`. The script joins the task and questionnaire data by code and derives a private evidence key such as `P01:T2` for linking codes to observer records. Assign codes in the restricted session record. Keep timestamps and any de-identified observation text there. Do not add columns or put text, names, dates or identifiers in a data field.

| Field | Entry rule |
| --- | --- |
| `outcome` | `S` independent, `P` partial including helped completion or incomplete comprehension, `F` failed, `NA` not attempted. A location cue or explanation is instructional help. A neutral think-aloud reminder is not. |
| `not_attempted_reason` | Required for `NA`: `SKIPPED`, `FEATURE_UNAVAILABLE` or `PREREQUISITE_UNAVAILABLE`. A missing CSV row remains distinguishable from an explicit skip. |
| `seconds` | Stopwatch elapsed time from first task action to outcome or cap. For T6 use the preset activation-to-submission clock. D3 caps are 240/180/240/180/180/240/300 seconds for T1–T7 respectively. Record missing timing as `NA`. |
| `seq` | Integer 1–7. Capture the response after each attempted task and use `NA` for omitted ratings. |
| `help_count` and `help_requests` | Count instructional interventions separately from requests for help, using whole counts. Enter `0` if observed and none occurred. Enter `NA` when unrecorded. `S` requires zero instructional interventions. |
| `comprehension` | `CORRECT`, `PARTIAL`, `INCORRECT` or `NA` for the linked D3 explain-back. `S` on T1–T5 and T7 requires `CORRECT`. T6 locale is scored in its own field. |
| `critical_application_failure` and `critical_misconception` | `Y`, `N` or `NA`. Record observed app integrity faults and meaning-critical interpretations separately from outcome, ease and timing. |
| `preset_actions`, `offline_confirmed`, `locale_outcome` | T6 only. Enter the count of primary logging actions, `Y`/`N` for confirmed offline setting, and `PASS`/`FAIL` for the independent English–Plain Hindi–English draft-preservation check. Use `NA` for unrecorded measures. The locale field can be scored if preset logging was not attempted. |

Leave other observations as `NA` on a not-attempted row. A blank optional field is equivalent to `NA`. A known absence of the feature is a release-readiness problem. If there is no permitted observation after withdrawal, remove that participant’s task and questionnaire rows under the approved retention procedure. The script cannot infer an enrolment or withdrawal count from omitted rows.

## Questionnaire transcription

One row per retained participant. Use the standard SUS questionnaire in the D7 materials and keep its original item order. Record `COMPLETE` when all ten responses are 1–5, `PARTIAL` with one to nine valid responses, `DECLINED` when the participant declines the whole questionnaire, or `NOT_ADMINISTERED` when it was unavailable or never offered. With the last two statuses leave the responses blank or `NA`. The script marks an absent questionnaire row separately. It outputs complete composite scores and missing-item numbers without copying raw answers to the JSON.

## Denominators and decision rules

- Retained codes are the union of codes present in both inputs. Primary eligible slots equal five per retained code. The observed success ratio is independent attempts divided by actual attempts. A missing row and an explicit non-attempt are accounted for separately. T6 and T7 have separate denominators.
- Show actual n/N. Apply the 14/15 aspiration and 12/15 minimum to the planned full primary denominator only if all slots were attempted. The observed ratio is still available for smaller or interrupted sessions. The primary go/no-go also checks 3/3 unaided correct interpretations for both T2 and T3 and recorded critical flags. A critical flag stops the gate, and a missing feature is marked as a release-readiness failure. These outputs support the study decision and do not substitute for the team’s evidence review.
- Report task times for independently successful attempts with recorded timing and SEQ for all attempted tasks with ratings. Compare the observed primary SEQ mean against 5.5 and 5.0. Show medians and IQRs with actual n and the number of possible observations.
- For both time and SEQ, Q1 and Q3 use Hyndman–Fan type 7, linear interpolation at zero-based index `(n−1) × p`. IQR is Q3 minus Q1. With one observation both quartiles equal that observation and IQR is zero. With no observations summary statistics are null.
- The T6 preset target requires unaided success, confirmed offline operation, one or two observed actions and at most 60 seconds. Locale has its own pass/fail/unknown denominator. T7 uses its D3 full live-assumption oracle, including cancel and preservation of saved data.
- For complete SUS responses, compute the sum of `response − 1` on odd item numbers and `5 − response` on even items, then multiply by 2.5. Show individual scores, median and range with scoreable n. The median is compared with the D3 80 and 70 project thresholds. Missing answers are left missing and no partial composite is computed.

Use the private evidence keys to trace quantitative observations to the qualitative codebook and issue register. No calculated percentage or cut-off establishes a population-level claim from the planned convenience sample.
