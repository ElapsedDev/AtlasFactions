#!/usr/bin/env python3
"""Write a reproducible source snapshot from the public project inputs."""
from pathlib import Path
import os
import tempfile
from zipfile import ZIP_DEFLATED, ZipFile, ZipInfo

ROOT = Path(__file__).resolve().parents[1]
OUTPUT = ROOT / "build/public/AtlasFactions-source.zip"
MODULES = ("commons", "core", "gateway", "platform", "compatibility", "nms", "storage", "integrations", "distribution")
DOCS = ("README", "STYLE", "SUMMARY", "architecture", "build-system", "commands", "compatibility", "configuration",
        "contributing", "core-api", "dependencies", "developers", "failure-policy", "feature-toggles", "features", "gateway",
        "gateway-client", "index", "install", "integrations", "menus", "permissions", "placeholders", "players", "release", "roadmap",
        "showcase", "storage", "tags", "testing", "threading", "troubleshooting")
WIKI_FILES = ("package.json", "package-lock.json", "docs/.vitepress/config.mjs", "docs/.vitepress/theme/Handbook.vue",
              "docs/.vitepress/theme/Showcase.vue",
              "docs/.vitepress/theme/index.js", "docs/.vitepress/theme/style.css", "docs/assets/frontier.svg",
              "docs/assets/install.svg", "docs/assets/documentation.svg", "docs/assets/features.svg", "docs/public/crest.svg",
              "scripts/docs/checks.test.mjs", "scripts/docs/guides.mjs", "scripts/docs/inventory.mjs",
              "scripts/docs/links.mjs", "scripts/docs/reference.mjs")
SHOWCASE_FILES = ("hall.svg", "dashboard.png", "territory.png", "defense.png", "quests.png", "levels.png", "top.png")
FEATURE_PAGES = (
    "faction-dashboard", "faction-profiles", "duties", "recruitment", "faction-roster", "invitations-and-bans", "alternate-accounts",
    "ranks-and-permissions", "diplomacy", "faction-chat-and-rules", "land-claims-and-power",
    "territory-map-and-corners", "homes-and-warps", "flight-and-player-settings",
    "base-regions-and-shields", "defense-checks", "coordination", "raid-claims", "raid-timers-and-grace",
    "tnt-vault", "tnt-fill",
    "faction-chest-and-vaults", "faction-bank", "experience-vault", "faction-points", "faction-shop",
    "faction-upgrades", "faction-progression", "faction-missions", "faction-top", "faction-logs-and-inspection",
    "faction-strikes", "staff-commands", "faction-payout-contact", "faction-disguise",
)
GAMEPLAY_CAPTURES = (
    "achievements", "alternate-accounts", "base-regions-and-shields", "contributions", "coordination", "diplomacy",
    "experience-vault", "faction-bank", "faction-chat-and-rules", "faction-chest-and-vaults", "faction-dashboard",
    "faction-disguise", "faction-logs-and-inspection", "faction-missions", "faction-payout-contact", "faction-points",
    "faction-profiles", "faction-roster", "faction-shop", "faction-strikes", "faction-upgrades", "flight-and-player-settings",
    "homes-and-warps", "invitations-and-bans", "land-claims-and-power", "perk-raid-lock", "perks", "pvp", "raid",
    "raid-claims", "raid-timers-and-grace", "ranks-and-permissions", "staff-commands", "tnt-fill", "tnt-vault", "west-wall",
)
ROOT_FILES = (".gitbook.yaml", ".github/workflows/verify.yml", ".gitattributes", ".gitignore", "README.md", "CHANGELOG.md", "LICENSE", "build.gradle",
              "settings.gradle", "gradlew", "gradlew.bat", "gradle/libs.versions.toml",
              "gateway/deploy/compose.yaml", "gateway/deploy/egg-atlasgateway.json",
              "gradle/local-dependencies.lock", "gradle/wrapper/gradle-wrapper.jar",
              "gradle/wrapper/gradle-wrapper.properties", "scripts/package-source.py", "scripts/test_source_package.py")
CONFIG_FILES = ("config.yml", "messages.yml", "factions.yml", "menus.yml", "plugin.yml")
STORES = ("board", "faction_actions", "factions", "manifest", "misc_data", "players")


def public_files():
    files = {ROOT / name for name in ROOT_FILES}
    files.update(ROOT / name for name in WIKI_FILES)
    files.update(ROOT / "docs" / (name + ".md") for name in DOCS)
    files.update(ROOT / "docs/assets/showcase" / name for name in SHOWCASE_FILES)
    files.update(ROOT / "docs/assets/gameplay" / (slug + ".png") for slug in GAMEPLAY_CAPTURES)
    files.update(ROOT / "docs/features" / (slug + ".md") for slug in FEATURE_PAGES)
    files.update(ROOT / "docs/features/menus" / name for name in ("shop-layout.png", "tnt-fill-layout.png"))
    files.add(ROOT / "docs/AtlasFactions-Feature-Guide.pdf")
    files.add(ROOT / "docs/decisions/README.md")
    files.update((ROOT / "docs/decisions").glob("[0-9][0-9][0-9][0-9]-*.md"))
    files.add(ROOT / "notices/README.md")
    files.update((ROOT / "notices").glob("*.txt"))
    files.update((ROOT / "notices/upstream").glob("*.txt"))
    for module in MODULES:
        parent = ROOT / module
        for build in [parent / "build.gradle", *parent.glob("*/build.gradle")]:
            if not build.is_file():
                continue
            files.add(build)
            for source_set in ("main", "test", "mockTest", "serverTest"):
                files.update((build.parent / "src" / source_set / "java").rglob("*.java"))
            services = build.parent / "src/main/resources/META-INF/services"
            files.update(services.glob("com.massivecraft.factions.*Provider"))
    files.update(ROOT / "core/src/main/resources" / name for name in CONFIG_FILES)
    files.add(ROOT / "core/src/mockTest/resources/commands.txt")
    files.add(ROOT / "core/src/test/resources/api/manager-signature.txt")
    files.update(ROOT / "storage/json/src/test/resources/fixtures/storage/current" / (name + ".json") for name in STORES)
    files.update(ROOT / "distribution" / variant / "src/main/resources/atlas-distribution.properties"
                 for variant in ("legacy", "modern"))
    return sorted(files)


def main():
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.NamedTemporaryFile(dir=OUTPUT.parent, delete=False) as temp:
        temporary = Path(temp.name)
    try:
        with ZipFile(temporary, "w") as archive:
            for path in public_files():
                if not path.is_file() or path.resolve() != path:
                    raise ValueError("Missing or linked release input: " + str(path.relative_to(ROOT)))
                name = path.relative_to(ROOT).as_posix()
                entry = ZipInfo("AtlasFactions/" + name, (1980, 1, 1, 0, 0, 0))
                entry.create_system = 3
                entry.external_attr = (0o100755 if name == "gradlew" else 0o100644) << 16
                archive.writestr(entry, path.read_bytes(), compress_type=ZIP_DEFLATED)
        os.replace(temporary, OUTPUT)
    finally:
        if temporary.exists():
            temporary.unlink()
    print(OUTPUT.relative_to(ROOT))


if __name__ == "__main__":
    main()
