#!/usr/bin/env python3
"""
Dead code detection script for Java/Maven projects.
Uses PMD static analysis to find unused code.

Usage:
    python detect_dead_code.py [options]

Options:
    --module MODULE       Specific Maven module to scan (default: all)
    --output FORMAT       Output format: text, json, xml (default: text)
    --ruleset PATH        Custom PMD ruleset path (default: bundled ruleset)
    --skip-imports        Skip unused import warnings
    --min-priority N      Minimum priority to report (1=high, 5=low, default: 3)
    --pmd-version VERSION PMD version to use (default: 7.0.0)
"""

import argparse
import json
import os
import re
import subprocess
import sys
import tempfile
import xml.etree.ElementTree as ET
from dataclasses import dataclass, asdict
from pathlib import Path
from typing import List, Optional


@dataclass
class Violation:
    """Represents a PMD violation."""
    file: str
    line: int
    rule: str
    priority: int
    message: str
    package: str = ""
    clazz: str = ""
    method: str = ""

    def to_dict(self):
        return asdict(self)


@dataclass
class DeadCodeReport:
    """Aggregated dead code report."""
    violations: List[Violation]
    total_files_scanned: int = 0
    total_lines_scanned: int = 0
    pmd_version: str = ""

    def summary(self) -> dict:
        """Generate summary statistics."""
        by_rule = {}
        by_priority = {1: 0, 2: 0, 3: 0, 4: 0, 5: 0}
        by_file = {}

        for v in self.violations:
            by_rule[v.rule] = by_rule.get(v.rule, 0) + 1
            by_priority[v.priority] = by_priority.get(v.priority, 0) + 1
            by_file[v.file] = by_file.get(v.file, 0) + 1

        return {
            "total_violations": len(self.violations),
            "by_rule": by_rule,
            "by_priority": by_priority,
            "affected_files": len(by_file),
            "top_files": sorted(by_file.items(), key=lambda x: -x[1])[:10]
        }


def find_project_root() -> Path:
    """Find the Maven project root (where pom.xml is)."""
    current = Path.cwd()
    while current != current.parent:
        if (current / "pom.xml").exists():
            return current
        current = current.parent
    raise RuntimeError("Could not find Maven project root (no pom.xml found)")


def download_pmd(version: str, target_dir: Path) -> Path:
    """Download PMD if not present."""
    pmd_dir = target_dir / f"pmd-bin-{version}"
    if pmd_dir.exists():
        return pmd_dir

    pmd_dir.mkdir(parents=True, exist_ok=True)
    url = f"https://github.com/pmd/pmd/releases/download/pmd_releases%2F{version}/pmd-dist-{version}-bin.zip"
    zip_path = target_dir / f"pmd-{version}.zip"

    print(f"Downloading PMD {version}...", file=sys.stderr)
    subprocess.run(
        ["curl", "-sL", "-o", str(zip_path), url],
        check=True
    )

    print("Extracting...", file=sys.stderr)
    subprocess.run(
        ["unzip", "-q", "-o", str(zip_path), "-d", str(target_dir)],
        check=True
    )

    zip_path.unlink()
    return pmd_dir


def run_pmd(
    source_dir: Path,
    ruleset: Path,
    pmd_path: Path,
    output_file: Path
) -> bool:
    """Run PMD analysis and return success status."""
    pmd_cmd = pmd_path / "bin" / ("pmd.bat" if os.name == "nt" else "pmd")

    cmd = [
        str(pmd_cmd),
        "check",
        "-d", str(source_dir),
        "-R", str(ruleset),
        "-f", "xml",
        "-r", str(output_file),
        "--no-progress",
        "--no-cache"
    ]

    result = subprocess.run(
        cmd,
        capture_output=True,
        text=True
    )

    # PMD returns 4 if violations found, 0 if clean
    return result.returncode in (0, 4)


def parse_pmd_xml(xml_path: Path, skip_imports: bool = False, min_priority: int = 3) -> List[Violation]:
    """Parse PMD XML output into violations."""
    violations = []

    try:
        tree = ET.parse(xml_path)
        root = tree.getroot()
    except ET.ParseError as e:
        print(f"Error parsing PMD output: {e}", file=sys.stderr)
        return violations

    for file_elem in root.findall(".//file"):
        filepath = file_elem.get("name", "")

        for violation in file_elem.findall("violation"):
            priority = int(violation.get("priority", 3))
            if priority > min_priority:
                continue

            rule = violation.get("rule", "Unknown")
            line = int(violation.get("beginline", 0))
            package = violation.get("package", "")
            clazz = violation.get("class", "")
            method = violation.get("method", "")
            message = violation.text.strip() if violation.text else ""

            if skip_imports and "import" in rule.lower():
                continue

            violations.append(Violation(
                file=filepath,
                line=line,
                rule=rule,
                priority=priority,
                message=message,
                package=package,
                clazz=clazz,
                method=method
            ))

    return violations


def format_text_report(report: DeadCodeReport) -> str:
    """Format report as human-readable text."""
    lines = []
    summary = report.summary()

    lines.append("=" * 60)
    lines.append("DEAD CODE ANALYSIS REPORT")
    lines.append("=" * 60)
    lines.append("")
    lines.append(f"Total violations: {summary['total_violations']}")
    lines.append(f"Affected files: {summary['affected_files']}")
    lines.append("")

    if summary['by_rule']:
        lines.append("By category:")
        for rule, count in sorted(summary['by_rule'].items(), key=lambda x: -x[1]):
            lines.append(f"  {rule}: {count}")
        lines.append("")

    if summary['by_priority']:
        lines.append("By priority:")
        priority_names = {1: "High", 2: "Medium-High", 3: "Medium", 4: "Medium-Low", 5: "Low"}
        for p, count in sorted(summary['by_priority'].items()):
            if count > 0:
                lines.append(f"  P{p} ({priority_names.get(p, 'Unknown')}): {count}")
        lines.append("")

    if summary['top_files']:
        lines.append("Top affected files:")
        for filepath, count in summary['top_files'][:5]:
            lines.append(f"  {filepath}: {count} violations")
        lines.append("")

    lines.append("-" * 60)
    lines.append("VIOLATIONS")
    lines.append("-" * 60)

    # Group by file
    by_file = {}
    for v in report.violations:
        by_file.setdefault(v.file, []).append(v)

    for filepath in sorted(by_file.keys()):
        lines.append(f"\n{filepath}:")
        for v in sorted(by_file[filepath], key=lambda x: x.line):
            priority_marker = "!" * v.priority
            lines.append(f"  L{v.line} [{v.rule}] {priority_marker}")
            if v.message:
                lines.append(f"       {v.message}")

    return "\n".join(lines)


def format_json_report(report: DeadCodeReport) -> str:
    """Format report as JSON."""
    return json.dumps({
        "summary": report.summary(),
        "violations": [v.to_dict() for v in report.violations]
    }, indent=2, ensure_ascii=False)


def main():
    parser = argparse.ArgumentParser(description="Dead code detection for Java/Maven projects")
    parser.add_argument("--module", help="Specific Maven module to scan")
    parser.add_argument("--output", choices=["text", "json", "xml"], default="text")
    parser.add_argument("--ruleset", help="Custom PMD ruleset path")
    parser.add_argument("--skip-imports", action="store_true", help="Skip unused import warnings")
    parser.add_argument("--min-priority", type=int, default=3, help="Minimum priority to report (1-5)")
    parser.add_argument("--pmd-version", default="7.0.0", help="PMD version to use")
    parser.add_argument("--pmd-home", help="Existing PMD installation directory")
    parser.add_argument("--source-dir", help="Source directory to scan (default: auto-detect)")

    args = parser.parse_args()

    # Find project root
    try:
        project_root = find_project_root()
    except RuntimeError as e:
        print(f"Error: {e}", file=sys.stderr)
        sys.exit(1)

    # Determine source directory
    if args.source_dir:
        source_dir = Path(args.source_dir)
    elif args.module:
        source_dir = project_root / args.module / "src" / "main" / "java"
    else:
        # Scan all modules
        source_dir = project_root

    if not source_dir.exists():
        print(f"Error: Source directory not found: {source_dir}", file=sys.stderr)
        sys.exit(1)

    # Determine ruleset
    if args.ruleset:
        ruleset = Path(args.ruleset)
    else:
        ruleset = Path(__file__).parent / "pmd-dead-code-ruleset.xml"

    if not ruleset.exists():
        print(f"Error: Ruleset not found: {ruleset}", file=sys.stderr)
        sys.exit(1)

    # Setup PMD
    cache_dir = Path.home() / ".cache" / "dead-code-skill"
    cache_dir.mkdir(parents=True, exist_ok=True)

    if args.pmd_home:
        pmd_path = Path(args.pmd_home)
    else:
        pmd_path = download_pmd(args.pmd_version, cache_dir)

    # Run PMD
    with tempfile.NamedTemporaryFile(suffix=".xml", delete=False) as f:
        output_file = Path(f.name)

    try:
        print(f"Scanning {source_dir}...", file=sys.stderr)
        success = run_pmd(source_dir, ruleset, pmd_path, output_file)

        if not success:
            print("Warning: PMD encountered errors during analysis", file=sys.stderr)

        # Parse results
        violations = parse_pmd_xml(output_file, args.skip_imports, args.min_priority)

        report = DeadCodeReport(
            violations=violations,
            pmd_version=args.pmd_version
        )

        # Output
        if args.output == "json":
            print(format_json_report(report))
        elif args.output == "xml":
            print(output_file.read_text())
        else:
            print(format_text_report(report))

        # Exit code based on violations
        sys.exit(1 if violations else 0)

    finally:
        if output_file.exists():
            output_file.unlink()


if __name__ == "__main__":
    main()
