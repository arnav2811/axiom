#!/usr/bin/env python3
"""Descriptive analysis for the submitted Footprint Lens D3 protocol."""

from __future__ import annotations

import argparse
import csv
import json
import math
from collections.abc import Callable, Iterator
from pathlib import Path
from statistics import mean, median
from typing import Any

PARTICIPANTS = ("P01", "P02", "P03")
PRIMARY_TASKS = ("T1", "T2", "T3", "T4", "T5")
TASK_CAPS = dict(zip((*PRIMARY_TASKS, "T6", "T7"), (240, 180, 240, 180, 180, 240, 300)))
ATTEMPTED = ("S", "P", "F")
NA_REASONS = ("SKIPPED", "FEATURE_UNAVAILABLE", "PREREQUISITE_UNAVAILABLE")
SUS_STATUSES = ("COMPLETE", "PARTIAL", "DECLINED", "NOT_ADMINISTERED")
TASK_FIELDS = (
    "participant_code", "task_id", "outcome", "not_attempted_reason", "seconds", "seq",
    "help_count", "help_requests", "comprehension", "critical_application_failure",
    "critical_misconception", "preset_actions", "offline_confirmed", "locale_outcome",
)
SUS_ITEMS = tuple(f"sus_{index}" for index in range(1, 11))
SUS_FIELDS = ("participant_code", "sus_status", *SUS_ITEMS)
Row = dict[str, Any]


def choice(value: str, field: str, allowed: tuple[str, ...], *, optional: bool = False) -> str | None:
    if optional and value in ("", "NA"):
        return None
    if value not in allowed:
        raise ValueError(f"{field} must be one of {', '.join(allowed)}" + (" or NA" if optional else ""))
    return value


def number(value: str, field: str, minimum: int, maximum: int | None = None,
           *, parse: Callable[[str], int | float] = int) -> int | float | None:
    if value in ("", "NA"):
        return None
    try:
        parsed = parse(value)
    except ValueError as error:
        raise ValueError(f"{field} must be {'a whole number' if parse is int else 'numeric'} or NA") from error
    if parsed < minimum or (maximum is not None and parsed > maximum) or (parse is float and not math.isfinite(parsed)):
        interval = f"{minimum}–{maximum}" if maximum is not None else f"at least {minimum}"
        raise ValueError(f"{field} must be {interval} or NA")
    return parsed


def read_rows(path: Path, fields: tuple[str, ...], kind: str) -> Iterator[tuple[int, dict[str, str]]]:
    with path.open(newline="", encoding="utf-8-sig") as handle:
        reader = csv.DictReader(handle, strict=True)
        if reader.fieldnames != list(fields):
            raise ValueError(f"{kind} CSV header must be exactly {','.join(fields)}")
        for row in reader:
            if None in row or any(value is None for value in row.values()):
                raise ValueError(f"{kind} CSV line {reader.line_num}: wrong number of fields")
            yield reader.line_num, {field: value.strip() for field, value in row.items()}


def parse_task(row: dict[str, str]) -> Row:
    participant = choice(row["participant_code"], "participant_code", PARTICIPANTS)
    task = choice(row["task_id"], "task_id", tuple(TASK_CAPS))
    outcome = choice(row["outcome"], "outcome", (*ATTEMPTED, "NA"))
    reason = choice(row["not_attempted_reason"], "not_attempted_reason", NA_REASONS, optional=True)
    if (outcome == "NA") != (reason is not None):
        raise ValueError("not_attempted_reason is required only when outcome is NA")

    row_values = {
        "seconds": number(row["seconds"], "seconds", 0, TASK_CAPS[task], parse=float),
        "seq": number(row["seq"], "seq", 1, 7),
        "help_count": number(row["help_count"], "help_count", 0),
        "help_requests": number(row["help_requests"], "help_requests", 0),
        "comprehension": choice(row["comprehension"], "comprehension", ("CORRECT", "PARTIAL", "INCORRECT"), optional=True),
        "critical_application_failure": choice(row["critical_application_failure"], "critical_application_failure", ("Y", "N"), optional=True),
        "critical_misconception": choice(row["critical_misconception"], "critical_misconception", ("Y", "N"), optional=True),
        "preset_actions": number(row["preset_actions"], "preset_actions", 0),
        "offline_confirmed": choice(row["offline_confirmed"], "offline_confirmed", ("Y", "N"), optional=True),
    }
    locale = choice(row["locale_outcome"], "locale_outcome", ("PASS", "FAIL"), optional=True)
    if outcome == "NA" and any(value is not None for value in row_values.values()):
        raise ValueError("a task marked NA cannot carry trial observations")
    if task != "T6" and (locale is not None or row_values["preset_actions"] is not None or row_values["offline_confirmed"] is not None):
        raise ValueError("preset_actions, offline_confirmed and locale_outcome are T6 fields")
    if outcome == "S" and row_values["help_count"] != 0:
        raise ValueError("S requires zero instructional helps")
    if outcome == "S" and task != "T6" and row_values["comprehension"] != "CORRECT":
        raise ValueError("S requires a correct explain-back for this task")
    return {
        "evidence_key": f"{participant}:{task}", "participant_code": participant, "task_id": task,
        "outcome": outcome, "not_attempted_reason": reason, **row_values, "locale_outcome": locale,
    }


def parse_questionnaire(row: dict[str, str]) -> Row:
    participant = choice(row["participant_code"], "participant_code", PARTICIPANTS)
    status = choice(row["sus_status"], "sus_status", SUS_STATUSES)
    answers = [number(row[item], item, 1, 5) for item in SUS_ITEMS]
    missing_items = [index for index, value in enumerate(answers, 1) if value is None]
    missing_count = len(missing_items)
    if status == "COMPLETE" and missing_count:
        raise ValueError("COMPLETE SUS requires all ten items")
    if status == "PARTIAL" and not 0 < missing_count < 10:
        raise ValueError("PARTIAL SUS requires one to nine answered items")
    if status in ("DECLINED", "NOT_ADMINISTERED") and missing_count != 10:
        raise ValueError("DECLINED or NOT_ADMINISTERED SUS cannot carry responses")

    score = None
    if status == "COMPLETE":
        contributions = (value - 1 if index % 2 else 5 - value for index, value in enumerate(answers, 1))
        score = sum(contributions) * 2.5
    return {"participant_code": participant, "status": status, "score": score, "missing_items": missing_items}


def read_unique(path: Path, fields: tuple[str, ...], kind: str, parse: Callable[[dict[str, str]], Row],
                key: str) -> dict[str, Row]:
    parsed = {}
    for line, row in read_rows(path, fields, kind):
        try:
            result = parse(row)
            if result[key] in parsed:
                raise ValueError("duplicate participant/task row" if kind == "Task" else "duplicate participant row")
        except ValueError as error:
            raise ValueError(f"{kind} CSV line {line}: {error}") from error
        parsed[result[key]] = result
    return parsed


def percentile(ordered: list[float], fraction: float) -> float:
    """Hyndman–Fan type 7, with interpolation at index (n−1) × fraction."""
    location = (len(ordered) - 1) * fraction
    low = math.floor(location)
    high = math.ceil(location)
    return ordered[low] + (location - low) * (ordered[high] - ordered[low])


def distribution(values: list[float], eligible: int) -> Row:
    ordered = sorted(values)
    q1 = percentile(ordered, 0.25) if ordered else None
    q3 = percentile(ordered, 0.75) if ordered else None
    return {
        "n": len(ordered), "eligible": eligible, "missing": eligible - len(ordered),
        "mean": mean(ordered) if ordered else None, "median": median(ordered) if ordered else None,
        "q1": q1, "q3": q3, "iqr": q3 - q1 if ordered else None,
        "min": ordered[0] if ordered else None, "max": ordered[-1] if ordered else None,
    }


def rate(numerator: int, denominator: int) -> Row:
    return {"n": numerator, "N": denominator, "proportion": numerator / denominator if denominator else None}


def select_values(rows: list[Row], field: str) -> list[Any]:
    return [row[field] for row in rows if row[field] is not None]


def critical_counts(attempts: list[Row], field: str) -> Row:
    assessed = select_values(attempts, field)
    return {"yes": assessed.count("Y"), "no": assessed.count("N"),
            "missing_attempts": len(attempts) - len(assessed), "target": 0}


def trial_summary(rows: list[Row], applicable: int) -> Row:
    attempts = [row for row in rows if row["outcome"] in ATTEMPTED]
    independent = [row for row in attempts if row["outcome"] == "S"]
    kind_counts = {code: sum(row["outcome"] == code for row in rows) for code in (*ATTEMPTED, "NA")}
    intervention_count = sum(row["help_count"] is not None and row["help_count"] > 0 for row in attempts)
    skip_counts = {reason: sum(row["not_attempted_reason"] == reason for row in rows) for reason in NA_REASONS}
    correct = [row for row in attempts if row["comprehension"] == "CORRECT"]
    measured_comprehension = select_values(attempts, "comprehension")
    return {
        "eligible_slots": applicable, "recorded_rows": len(rows), "missing_rows": applicable - len(rows),
        "attempted": len(attempts), "independent": kind_counts["S"], "partial": kind_counts["P"],
        "failed": kind_counts["F"], "not_attempted": kind_counts["NA"], "skipped": skip_counts["SKIPPED"],
        "not_attempted_reasons": skip_counts,
        "assisted_attempts": intervention_count,
        "assisted_partial": sum(row["outcome"] == "P" and bool(row["help_count"]) for row in attempts),
        "help_count_recorded": len(select_values(attempts, "help_count")),
        "help_requests_recorded": len(select_values(attempts, "help_requests")),
        "help_requests_total": sum(select_values(attempts, "help_requests")),
        "independent_per_attempt": rate(len(independent), len(attempts)),
        "independent_per_eligible_slot": rate(len(independent), applicable),
        "correct_comprehension": rate(len(correct), len(measured_comprehension)),
        "correct_comprehension_without_help": sum(row["help_count"] == 0 for row in correct),
        "comprehension_missing_attempts": len(attempts) - len(measured_comprehension),
        "critical_application_failure": critical_counts(attempts, "critical_application_failure"),
        "critical_misconception": critical_counts(attempts, "critical_misconception"),
        "independent_time_seconds": distribution(select_values(independent, "seconds"), len(independent)),
        "seq": distribution(select_values(attempts, "seq"), len(attempts)),
    }


def preset_verdict(row: Row) -> str:
    if row["outcome"] == "NA":
        return "NOT_ATTEMPTED"
    if (row["outcome"] != "S" or row["offline_confirmed"] == "N"
            or (row["preset_actions"] is not None and not 1 <= row["preset_actions"] <= 2)
            or (row["seconds"] is not None and row["seconds"] > 60)):
        return "TARGET_MISSED"
    if any(row[field] is None for field in ("offline_confirmed", "preset_actions", "seconds")):
        return "INSUFFICIENT_EVIDENCE"
    return "TARGET_MET"


def diagnostics(by_task: dict[str, list[Row]], participants: list[str]) -> Row:
    t6_rows = by_task["T6"]
    preset = {row["evidence_key"]: preset_verdict(row) for row in t6_rows}
    preset_counts = {item: sum(result == item for result in preset.values()) for item in
                     ("TARGET_MET", "TARGET_MISSED", "INSUFFICIENT_EVIDENCE", "NOT_ATTEMPTED")}
    locale = {status: sum(row["locale_outcome"] == status for row in t6_rows) for status in ("PASS", "FAIL", None)}
    return {
        "T6": {
            "observations": trial_summary(t6_rows, len(participants)),
            "preset": {"maximum_actions": 2, "maximum_seconds": 60, "offline_required": True,
                       "counts": preset_counts, "missing_rows": len(participants) - len(t6_rows),
                       "pass_per_scored_trial": rate(preset_counts["TARGET_MET"],
                                                    preset_counts["TARGET_MET"] + preset_counts["TARGET_MISSED"]),
                       "by_evidence_key": preset},
            "locale": {"pass": locale["PASS"], "fail": locale["FAIL"], "not_scored": locale[None],
                       "missing_rows": len(participants) - len(t6_rows),
                       "pass_per_scored_trial": rate(locale["PASS"], locale["PASS"] + locale["FAIL"])},
        },
        "T7": trial_summary(by_task["T7"], len(participants)),
    }


def score_band(observed: float | None, aspiration: float, minimum: float) -> Row:
    if observed is None:
        status = "NO_SCORE"
    elif observed >= aspiration:
        status = "ASPIRATION_MET"
    elif observed >= minimum:
        status = "MINIMUM_MET"
    else:
        status = "BELOW_MINIMUM"
    return {"observed": observed, "aspiration": aspiration, "minimum": minimum, "status": status}


def analyse(tasks_path: Path, questionnaire_path: Path) -> Row:
    tasks = read_unique(tasks_path, TASK_FIELDS, "Task", parse_task, "evidence_key")
    questionnaires = read_unique(questionnaire_path, SUS_FIELDS, "Questionnaire", parse_questionnaire, "participant_code")
    participants = sorted(set(questionnaires) | {row["participant_code"] for row in tasks.values()})
    trial_rows = sorted(tasks.values(), key=lambda row: row["evidence_key"])
    by_task = {task: [row for row in trial_rows if row["task_id"] == task] for task in TASK_CAPS}
    per_task = {task: trial_summary(by_task[task], len(participants)) for task in PRIMARY_TASKS}
    primary_rows = [row for row in trial_rows if row["task_id"] in PRIMARY_TASKS]
    planned_slots = len(PARTICIPANTS) * len(PRIMARY_TASKS)
    primary = trial_summary(primary_rows, len(participants) * len(PRIMARY_TASKS))

    questionnaire_rows = [questionnaires.get(code, {"participant_code": code, "status": "MISSING_ROW",
                         "score": None, "missing_items": list(range(1, 11))}) for code in participants]
    sus = distribution(select_values(questionnaire_rows, "score"), len(participants))
    attempts = [row for row in trial_rows if row["outcome"] in ATTEMPTED]
    critical = {field: critical_counts(attempts, field)
                for field in ("critical_application_failure", "critical_misconception")}

    meets_coverage = primary["attempted"] == planned_slots
    completion = score_band(primary["independent_per_attempt"]["proportion"], 0.9, 0.8)
    completion.update({"planned_total": planned_slots, "planned_aspiration_count": 14, "planned_minimum_count": 12,
                       "planned_target_status": completion["status"] if meets_coverage else "INSUFFICIENT_COVERAGE"})
    comprehension = {}
    for task in ("T2", "T3"):
        record = per_task[task]
        correct = record["correct_comprehension_without_help"]
        if record["correct_comprehension"]["N"] < len(PARTICIPANTS):
            status = "INSUFFICIENT_COVERAGE"
        else:
            status = "TARGET_MET" if correct == len(PARTICIPANTS) else "TARGET_MISSED"
        comprehension[task] = {"observed_correct": record["correct_comprehension"],
                               "unaided_correct": correct, "required_correct": len(PARTICIPANTS), "status": status}

    feature_unavailable = sum(row["not_attempted_reason"] == "FEATURE_UNAVAILABLE" for row in trial_rows)
    critical_missing = any(result["missing_attempts"] for result in critical.values())
    if any(result["yes"] for result in critical.values()):
        gate = "CRITICAL_STOP"
    elif feature_unavailable:
        gate = "RELEASE_READINESS_FAILURE"
    elif not meets_coverage or critical_missing or any(item["status"] == "INSUFFICIENT_COVERAGE"
                                                      for item in comprehension.values()):
        gate = "INSUFFICIENT_EVIDENCE"
    elif completion["status"] == "ASPIRATION_MET" and all(item["status"] == "TARGET_MET"
                                                         for item in comprehension.values()):
        gate = "PRIMARY_GO_TARGETS_MET"
    else:
        gate = "PRIMARY_GO_TARGETS_NOT_MET"

    return {
        "status": ("NO_RETAINED_DATA" if not participants else
                   "DESCRIPTIVE_DATA_AVAILABLE" if attempts else "NO_TASK_ATTEMPTS"),
        "participants_with_retained_rows": participants,
        "primary": {"planned_slots": planned_slots, "overall": primary, "tasks": per_task},
        "diagnostics": diagnostics(by_task, participants),
        "sus": {"distribution": sus, "by_participant": questionnaire_rows},
        "predeclared_targets": {"unaided_primary_completion": completion,
                                "median_sus": score_band(sus["median"], 80, 70),
                                "mean_primary_seq": score_band(primary["seq"]["mean"], 5.5, 5),
                                "comprehension": comprehension, "critical_flags": critical,
                                "feature_unavailable_rows": feature_unavailable, "primary_go_no_go": gate},
        "trial_rows_for_private_triangulation": trial_rows,
        "quartile_method": "Hyndman–Fan type 7 linear interpolation at zero-based index (n−1) × p",
    }


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("tasks_csv", type=Path)
    parser.add_argument("questionnaire_csv", type=Path)
    parser.add_argument("--output", type=Path, help="create a new private JSON file; default is standard output")
    args = parser.parse_args()
    try:
        result = analyse(args.tasks_csv, args.questionnaire_csv)
        output = json.dumps(result, ensure_ascii=False, indent=2, allow_nan=False) + "\n"
        if args.output is None:
            print(output, end="")
        else:
            with args.output.open("x", encoding="utf-8") as handle:
                handle.write(output)
    except (ValueError, csv.Error, OSError) as error:
        parser.exit(2, f"Analysis could not run: {error}\n")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
