#!/usr/bin/env python3
"""Print a short summary of JUnit and Android lint XML reports.

Used by .github/workflows/android-ci.yml so that test and lint results are readable
straight from the job log and the job summary, without downloading artifacts.
Standard library only. Exit code is always 0: Gradle already decides pass/fail.
"""

import collections
import glob
import os
import sys
import xml.etree.ElementTree as ET


def summarize_unit_tests(pattern):
    totals = collections.Counter()
    suites = []
    for path in sorted(glob.glob(pattern, recursive=True)):
        try:
            root = ET.parse(path).getroot()
        except ET.ParseError as error:
            print(f"Could not parse {path}: {error}")
            continue
        for suite in root.iter("testsuite"):
            counts = {
                key: int(suite.get(key, "0"))
                for key in ("tests", "failures", "errors", "skipped")
            }
            totals.update(counts)
            suites.append((suite.get("name", "?"), counts))
            for case in suite.iter("testcase"):
                if case.find("failure") is not None or case.find("error") is not None:
                    print(f"FAILED: {case.get('classname')}.{case.get('name')}")

    lines = ["### Unit tests", ""]
    if not suites:
        lines.append("No JUnit XML results found.")
    else:
        lines.append(
            f"**{totals['tests']} tests**, {totals['failures']} failures, "
            f"{totals['errors']} errors, {totals['skipped']} skipped "
            f"in {len(suites)} classes."
        )
        lines.append("")
        lines.append("| Class | Tests | Failures | Errors | Skipped |")
        lines.append("| --- | ---: | ---: | ---: | ---: |")
        for name, counts in suites:
            lines.append(
                f"| `{name}` | {counts['tests']} | {counts['failures']} | "
                f"{counts['errors']} | {counts['skipped']} |"
            )
    return lines


def summarize_lint(path):
    lines = ["", "### Android lint", ""]
    if not os.path.exists(path):
        lines.append(f"No lint XML report at `{path}`.")
        return lines
    try:
        root = ET.parse(path).getroot()
    except ET.ParseError as error:
        lines.append(f"Could not parse `{path}`: {error}")
        return lines

    by_severity = collections.Counter()
    by_issue = collections.Counter()
    first_location = {}
    blocking = []
    for issue in root.iter("issue"):
        severity = issue.get("severity", "?")
        issue_id = issue.get("id", "?")
        by_severity[severity] += 1
        by_issue[(severity, issue_id)] += 1
        location = issue.find("location")
        where = "?"
        if location is not None:
            file_name = location.get("file", "?").split("/app/")[-1]
            where = f"{file_name}:{location.get('line', '?')}"
        first_location.setdefault((severity, issue_id), where)
        if severity in ("Fatal", "Error"):
            blocking.append(f"{severity} [{issue_id}] {where}: {issue.get('message', '')}")

    for line in blocking:
        print(line)

    summary = ", ".join(f"{count} {severity}" for severity, count in sorted(by_severity.items()))
    lines.append(summary or "No issues.")
    if by_issue:
        lines.append("")
        lines.append("| Severity | Issue | Count | First location |")
        lines.append("| --- | --- | ---: | --- |")
        for (severity, issue_id), count in sorted(
            by_issue.items(), key=lambda item: (item[0][0], -item[1], item[0][1])
        ):
            location = first_location.get((severity, issue_id), "")
            lines.append(f"| {severity} | `{issue_id}` | {count} | `{location}` |")
    return lines


def main():
    lines = summarize_unit_tests("app/build/test-results/**/TEST-*.xml")
    lines += summarize_lint("app/build/reports/lint-results-debug.xml")
    text = "\n".join(lines) + "\n"
    print(text)
    summary_path = os.environ.get("GITHUB_STEP_SUMMARY")
    if summary_path:
        with open(summary_path, "a", encoding="utf-8") as summary:
            summary.write(text)
    return 0


if __name__ == "__main__":
    sys.exit(main())
