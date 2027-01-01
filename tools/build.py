#!/usr/bin/env python3
"""Puts the app's screens and content together. Gradle runs this for every build; to look at the pages in a browser, use tools/screenshots.cjs.
Usage: build.py <output folder>"""
import json, pathlib, sys

root, out = pathlib.Path(__file__).resolve().parent.parent, pathlib.Path(sys.argv[1])
web, content = root / "web", root / "content"
out.mkdir(parents=True, exist_ok=True)

shared = (web / "shared.css").read_text(encoding="utf8")
for page in ("news", "map", "models", "market"):
    html = (web / f"{page}.html").read_text(encoding="utf8")
    if html.count("/*SHARED*/") != 1:
        sys.exit(f"{page}.html needs exactly one /*SHARED*/ marker")
    (out / f"{page}.html").write_text(html.replace("/*SHARED*/", shared), encoding="utf8")
for name in ("shim.js", "app.js", "daily.js", "market-data.js", "inter.woff2"):
    (out / name).write_bytes((web / name).read_bytes())
(out / "inter-licence.txt").write_bytes((root / "licenses/Inter-OFL.txt").read_bytes())  # the font licence has to travel with the font
(out / "path-plan.json").write_bytes((content / "path-plan.json").read_bytes())

# One document per concept, question set and edition, as the pages expect them
load = lambda p: json.loads(p.read_text(encoding="utf8"))
concepts, questions = load(content / "concepts.json"), load(content / "questions.json")
docs = {f"concepts/{k}": v for k, v in concepts.items()} | {f"questions/{k}": v for k, v in questions.items()}
for f in sorted((content / "editions").glob("*.json")):
    edition = load(f)
    if edition.get("date") != f.stem or not edition.get("headline"):
        sys.exit(f"{f.name} needs a headline and the date in its name")
    # A half-written edition must not reach a phone: the connected app announces it as soon as it is published
    story, idea = (edition.get("top") or [{}])[0], edition.get("concept") or {}
    gaps = [n for n, ok in {
        "summary": edition.get("summary"), "main story with title, what and why": all(story.get(k) for k in ("title", "what", "why")),
        "a source for every story": all(i.get("sources") for k in ("top", "brief", "research") for i in edition.get(k) or []),
        "concept with id, name, plain and why": all(idea.get(k) for k in ("id", "name", "plain", "why"))}.items() if not ok]
    if gaps:
        sys.exit(f"{f.name} is missing: " + "; ".join(gaps))
    if (p := edition.get("practice")) and not (p.get("title") and p.get("text") and p.get("sources")):
        sys.exit(f"{f.name}: the best practice needs a title, a text and a source")
    docs[f"editions/{f.stem}"] = edition

# Broken references would only show up as a missing line on the map or a dead button, so stop here instead
daily = load(content / "daily.json")  # prepared concepts that the demo brings out one a day; the connected app gets its own from the repository
(out / "daily.json").write_text(json.dumps(daily, ensure_ascii=False, separators=(",", ":")), encoding="utf8")
steps = [s["id"] for g in load(content / "path-plan.json")["stages"] for s in g["steps"]]
used = steps + list(questions) + [l["to"] for c in [*concepts.values(), *(d["concept"] for d in daily)] for l in c["links"]] + [d["concept"]["id"] for k, d in docs.items() if k.startswith("editions/") and d.get("concept")] + [i for k, d in docs.items() if k.startswith("editions/") for i in d.get("practice", {}).get("uses", [])]
missing = sorted(set(used) - set(concepts))
if missing:
    sys.exit("Not in concepts.json: " + ", ".join(missing))
(out / "content.json").write_text(json.dumps(docs, ensure_ascii=False, separators=(",", ":")), encoding="utf8")
