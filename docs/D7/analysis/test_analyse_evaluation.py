"""Synthetic self-tests for scoring, validation and missing-data handling."""

import csv
import tempfile
import unittest
from pathlib import Path

from analyse_evaluation import PARTICIPANTS, PRIMARY_TASKS, SUS_FIELDS, TASK_FIELDS, analyse


class EvaluationAnalysisTest(unittest.TestCase):
    def setUp(self):
        self.directory = tempfile.TemporaryDirectory()
        self.addCleanup(self.directory.cleanup)
        self.tasks = Path(self.directory.name, "tasks.csv")
        self.sus = Path(self.directory.name, "questionnaire.csv")

    @staticmethod
    def write(path, fields, rows):
        with path.open("w", encoding="utf-8", newline="") as handle:
            writer = csv.DictWriter(handle, fields)
            writer.writeheader()
            writer.writerows(rows)

    @staticmethod
    def task(participant="P01", task="T1", **fields):
        return {"participant_code": participant, "task_id": task, "outcome": "S", "seconds": 30,
                "seq": 6, "help_count": 0, "help_requests": 0, "comprehension": "CORRECT",
                "critical_application_failure": "N", "critical_misconception": "N", **fields}

    @staticmethod
    def skipped(participant, task, reason="SKIPPED", **fields):
        return {"participant_code": participant, "task_id": task, "outcome": "NA",
                "not_attempted_reason": reason, **fields}

    @staticmethod
    def questionnaire(participant="P01", values=(), status="COMPLETE"):
        return {"participant_code": participant, "sus_status": status,
                **{f"sus_{item}": value for item, value in enumerate(values, 1)}}

    def run_analysis(self, task_rows=(), questionnaire_rows=()):
        self.write(self.tasks, TASK_FIELDS, task_rows)
        self.write(self.sus, SUS_FIELDS, questionnaire_rows)
        return analyse(self.tasks, self.sus)

    def test_header_only_has_no_evidence_or_scores(self):
        result = self.run_analysis()
        self.assertEqual(result["status"], "NO_RETAINED_DATA")
        self.assertEqual(result["primary"]["planned_slots"], 15)
        self.assertEqual(result["primary"]["overall"]["attempted"], 0)
        self.assertIsNone(result["primary"]["overall"]["independent_per_attempt"]["proportion"])
        self.assertIsNone(result["sus"]["distribution"]["median"])
        self.assertEqual(result["predeclared_targets"]["primary_go_no_go"], "INSUFFICIENT_EVIDENCE")

    def test_full_primary_aspiration_and_distinct_help_counts(self):
        rows = [self.task(participant, task) for participant in PARTICIPANTS for task in PRIMARY_TASKS]
        rows[0].update(outcome="P", help_count=1, help_requests=2)
        result = self.run_analysis(rows)
        primary = result["primary"]["overall"]
        self.assertEqual(primary["independent_per_attempt"], {"n": 14, "N": 15, "proportion": 14 / 15})
        self.assertEqual((primary["partial"], primary["assisted_partial"], primary["help_requests_total"]), (1, 1, 2))
        self.assertEqual(result["predeclared_targets"]["primary_go_no_go"], "PRIMARY_GO_TARGETS_MET")
        rows[1].update(outcome="P", help_count=1)
        result = self.run_analysis(rows)
        self.assertEqual(result["predeclared_targets"]["unaided_primary_completion"]["status"], "MINIMUM_MET")
        self.assertEqual(result["predeclared_targets"]["comprehension"]["T2"]["status"], "TARGET_MISSED")

    def test_time_and_seq_quartiles_exclude_different_rows(self):
        result = self.run_analysis([
            self.task(task="T1", seconds=10, seq=3), self.task(task="T2", seconds=20, seq=4),
            self.task(task="T3", seconds=90, seq=7), self.task(task="T4", seconds="NA", seq="NA"),
            self.task(task="T5", outcome="P", seconds=100, seq="NA", help_count=1, comprehension="PARTIAL"),
        ])
        primary = result["primary"]["overall"]
        time = primary["independent_time_seconds"]
        self.assertEqual((time["n"], time["eligible"], time["missing"], time["median"], time["iqr"]), (3, 4, 1, 20, 40))
        seq = primary["seq"]
        self.assertEqual((seq["n"], seq["eligible"], seq["missing"], seq["median"], seq["iqr"]), (3, 5, 2, 4, 2))
        self.assertEqual(result["predeclared_targets"]["unaided_primary_completion"]["planned_target_status"],
                         "INSUFFICIENT_COVERAGE")

    def test_scores_use_complete_alternating_sus_items_only(self):
        result = self.run_analysis(questionnaire_rows=[
            self.questionnaire("P01", [5, 1] * 5), self.questionnaire("P02", [1, 5] * 5),
            self.questionnaire("P03", [3] * 9, status="PARTIAL"),
        ])
        sus = result["sus"]
        self.assertEqual((sus["distribution"]["n"], sus["distribution"]["missing"]), (2, 1))
        self.assertEqual((sus["distribution"]["median"], sus["distribution"]["min"], sus["distribution"]["max"]), (50, 0, 100))
        self.assertIsNone(sus["by_participant"][2]["score"])
        self.assertEqual(sus["by_participant"][2]["missing_items"], [10])

    def test_skips_and_absent_questionnaire_rows_are_explicit(self):
        result = self.run_analysis([self.skipped("P01", "T1")], [self.questionnaire("P02", status="DECLINED")])
        first = result["primary"]["tasks"]["T1"]
        self.assertEqual((first["skipped"], first["missing_rows"], first["attempted"], first["eligible_slots"]), (1, 1, 0, 2))
        self.assertEqual([row["status"] for row in result["sus"]["by_participant"]], ["MISSING_ROW", "DECLINED"])

    def test_t6_boundaries_and_locale_have_separate_denominators(self):
        result = self.run_analysis([
            self.task("P01", "T6", preset_actions=2, seconds=60, offline_confirmed="Y", locale_outcome="FAIL"),
            self.task("P02", "T6", preset_actions=2, seconds=60.1, offline_confirmed="Y", locale_outcome="PASS"),
            self.skipped("P03", "T6", "FEATURE_UNAVAILABLE", locale_outcome="PASS"),
            self.task("P01", "T7"),
        ])
        self.assertEqual(result["primary"]["overall"]["attempted"], 0)
        diagnostic = result["diagnostics"]["T6"]
        self.assertEqual(diagnostic["preset"]["pass_per_scored_trial"], {"n": 1, "N": 2, "proportion": 0.5})
        self.assertEqual(diagnostic["locale"]["pass_per_scored_trial"], {"n": 2, "N": 3, "proportion": 2 / 3})
        self.assertEqual(result["diagnostics"]["T7"]["attempted"], 1)
        self.assertEqual(result["predeclared_targets"]["primary_go_no_go"], "RELEASE_READINESS_FAILURE")

    def test_t6_does_not_assume_missing_offline_evidence(self):
        result = self.run_analysis([self.task(task="T6", preset_actions=2, locale_outcome="PASS")])
        verdict = result["diagnostics"]["T6"]["preset"]["by_evidence_key"]["P01:T6"]
        self.assertEqual(verdict, "INSUFFICIENT_EVIDENCE")

    def test_critical_flags_override_high_sus(self):
        trial = self.task(critical_application_failure="Y")
        result = self.run_analysis([trial], [self.questionnaire(values=[5, 1] * 5)])
        targets = result["predeclared_targets"]
        self.assertEqual(targets["median_sus"]["observed"], 100)
        self.assertEqual(targets["primary_go_no_go"], "CRITICAL_STOP")

    def test_invalid_task_rows_are_rejected(self):
        invalid = (
            (self.task(participant="P04"), "participant_code"), (self.task(task="T8"), "task_id"),
            (self.task(seq=8), "seq"), (self.task(critical_misconception="MAYBE"), "critical_misconception"),
            (self.task(seconds="nan"), "seconds"), (self.task(seconds=241), "seconds"),
            (self.task(help_count=1), "zero instructional helps"), (self.task(comprehension="NA"), "explain-back"),
            (self.task(locale_outcome="PASS"), "T6 fields"),
            (self.skipped("P01", "T1", seconds=10), "cannot carry trial observations"),
        )
        for row, message in invalid:
            with self.subTest(message=message), self.assertRaisesRegex(ValueError, message):
                self.run_analysis([row])
        with self.assertRaisesRegex(ValueError, "duplicate participant/task"):
            self.run_analysis([self.task(), self.task()])

    def test_invalid_questions_or_duplicate_sus_rows_are_rejected(self):
        invalid = (
            (self.questionnaire(values=[3] * 9), "requires all ten"),
            (self.questionnaire(values=[6] + [3] * 9), "sus_1"),
            (self.questionnaire(values=[3], status="DECLINED"), "cannot carry responses"),
        )
        for row, message in invalid:
            with self.subTest(message=message), self.assertRaisesRegex(ValueError, message):
                self.run_analysis(questionnaire_rows=[row])
        duplicate = self.questionnaire(values=[3] * 10)
        with self.assertRaisesRegex(ValueError, "duplicate participant row"):
            self.run_analysis(questionnaire_rows=[duplicate, duplicate])

    def test_input_rejects_additional_columns(self):
        self.write(self.tasks, (*TASK_FIELDS, "name"), [])
        self.write(self.sus, SUS_FIELDS, [])
        with self.assertRaisesRegex(ValueError, "header must be exactly"):
            analyse(self.tasks, self.sus)


if __name__ == "__main__":
    unittest.main()
