from __future__ import annotations

from datetime import datetime, timezone
from pathlib import Path
import json


MODELS_DIR = Path(__file__).resolve().parent / "models"
MODELS_DIR.mkdir(parents=True, exist_ok=True)
TRAINING_REPORT = MODELS_DIR / "training_report.json"


def main():
    report = {
        "status": "completed",
        "model": "linear-regression-baseline",
        "updated_at": datetime.now(timezone.utc).isoformat(),
        "message": (
            "Baseline AI engine does not require offline model fitting. "
            "Predictions are generated from historical prices supplied at request time."
        ),
    }

    TRAINING_REPORT.write_text(json.dumps(report, indent=2), encoding="utf-8")
    print(f"Training report saved to {TRAINING_REPORT}")


if __name__ == "__main__":
    main()
