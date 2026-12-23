import argparse
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]


def css(tokens: dict) -> str:
    blocks = {
        "font": tokens["fonts"],
        "space": {key: f"{value}px" for key, value in tokens["spacing"].items()},
        "radius": {key: f"{value}px" for key, value in tokens["radius"].items()},
        "border": {key: f"{value}px" for key, value in tokens["border"].items()},
        "size": tokens["layout"],
        "shadow": tokens["elevation"],
        "duration": tokens["motion"],
    }
    values = {**tokens["colors"]["light"], "brand": tokens["colors"]["brand"]}
    for prefix, block in blocks.items():
        values.update({f"{prefix}-{key}": value for key, value in block.items()})
    for key, value in tokens["type"].items():
        values.update({
            f"type-{key}": f"{value['size'] / 16:g}rem",
            f"line-{key}": value["line"], f"weight-{key}": value["weight"],
        })
    root = "\n".join(f"  --{key}: {value};" for key, value in values.items())
    dark = "\n".join(
        f"  --{key}: {value};" for key, value in tokens["colors"]["dark"].items()
    )
    return f"""/* Generated from design/tokens.json by scripts/generate_theme.py. */
:root {{
  color-scheme: light;
{root}
}}
[data-theme="dark"] {{
  color-scheme: dark;
{dark}
}}
"""


def kotlin(tokens: dict) -> str:
    roles = {
        "primary": "accent", "onPrimary": "bg", "primaryContainer": "accent-soft",
        "onPrimaryContainer": "accent-ink", "background": "bg", "surface": "bg",
        "surfaceContainer": "surface", "surfaceContainerHigh": "surface-alt",
        "surfaceVariant": "surface-alt", "onBackground": "ink", "onSurface": "ink",
        "onSurfaceVariant": "ink-muted", "outline": "border",
    }
    text = """// Generated from design/tokens.json by scripts/generate_theme.py.
package org.gitakosha.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

"""
    for mode in ("light", "dark"):
        text += f"private val {mode}Scheme = {mode}ColorScheme(\n"
        for target, source in roles.items():
            value = tokens["colors"][mode][source][1:]
            text += f"    {target} = Color(0xFF{value}),\n"
        text += ")\n\n"
    radii = tokens["android"]["radius"]
    text += f"""private val gitaShapes = Shapes(
    small = RoundedCornerShape({radii['control']}.dp),
    medium = RoundedCornerShape({radii['card']}.dp),
    large = RoundedCornerShape({radii['sheet']}.dp),
)

@Composable
fun GitakoshaTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {{
    MaterialTheme(
        colorScheme = if (dark) darkScheme else lightScheme,
        shapes = gitaShapes,
        content = content,
    )
}}
"""
    return text


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    tokens = json.loads((ROOT / "design/tokens.json").read_text(encoding="utf8"))
    outputs = {
        "packages/theme/tokens.css": css(tokens),
        "apps/android/app/src/main/java/org/gitakosha/theme/Theme.kt": kotlin(tokens),
    }
    for path, content in outputs.items():
        target = ROOT / path
        if args.check:
            if not target.is_file() or target.read_text(encoding="utf8") != content:
                raise SystemExit(f"{path} is out of date")
        else:
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_text(content, encoding="utf8", newline="\n")


if __name__ == "__main__":
    main()
