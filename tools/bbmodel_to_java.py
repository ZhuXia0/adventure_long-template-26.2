"""Regenerate DaiGuiModel.java from docs/dai_gui.bbmodel.

Use after editing the model in Blockbench (Java Entity format): save the .bbmodel, then run
    python tools/bbmodel_to_java.py
Only the block between the model-data markers is touched, so the animation code stays intact.
"""
from pathlib import Path

import bbmodel_io
import runpy

ROOT = Path(__file__).resolve().parents[1]
MODEL = ROOT / "src/client/java/com/adventure_long/client/DaiGuiModel.java"
BBMODEL = ROOT / "docs/dai_gui.bbmodel"


def main():
    parts, resolution = bbmodel_io.read_bbmodel(BBMODEL)
    text = MODEL.read_text(encoding="utf-8")
    text = bbmodel_io.replace_model_data(text, bbmodel_io.java_block(parts, resolution))
    MODEL.write_text(text, encoding="utf-8")
    boxes = sum(len(p["boxes"]) for p in parts.values())
    print(f"{len(parts)} bones / {boxes} cuboids -> {MODEL.name} ({resolution[0]}x{resolution[1]})")
    # Keep the legacy Java snapshot, then update the active GeckoLib resources.
    runpy.run_path(str(ROOT / 'tools/build_dai_gui_gecko.py'), run_name='__main__')


if __name__ == "__main__":
    main()
