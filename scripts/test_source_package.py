"""Check the public source ZIP produced by package-source.py."""
from pathlib import Path
import re
import subprocess
import unittest
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
SOURCE_ZIP = ROOT / "build/public/AtlasFactions-source.zip"


class SourcePackageTest(unittest.TestCase):
    def test_wiki_sources_ship_without_installed_dependencies_or_outputs(self):
        with ZipFile(SOURCE_ZIP) as archive:
            for name in ("package.json", "package-lock.json", "docs/index.md", "docs/.vitepress/config.mjs",
                         "docs/.vitepress/theme/Handbook.vue", "docs/assets/frontier.svg", "docs/public/crest.svg",
                         "docs/assets/install.svg", "docs/assets/documentation.svg", "docs/assets/features.svg",
                         "docs/showcase.md", "docs/.vitepress/theme/Showcase.vue", ".github/workflows/verify.yml",
                         "docs/commands.md", "docs/permissions.md", "docs/placeholders.md",
                         "scripts/docs/reference.mjs", "scripts/docs/guides.mjs", "scripts/docs/links.mjs"):
                self.assertEqual(archive.read("AtlasFactions/" + name), (ROOT / name).read_bytes())
            for name in archive.namelist():
                self.assertNotIn("node_modules", Path(name).parts)
                self.assertNotIn("/.vitepress/dist/", name)
                self.assertNotIn("/.vitepress/cache/", name)

    def test_showcase_ships_only_the_reviewed_artwork_and_gameplay_captures(self):
        folder = "docs/assets/showcase/"
        names = {"hall.svg", "dashboard.png", "territory.png", "defense.png", "quests.png", "levels.png", "top.png"}
        with ZipFile(SOURCE_ZIP) as archive:
            prefix = "AtlasFactions/" + folder
            self.assertEqual({path[len(prefix):] for path in archive.namelist() if path.startswith(prefix)}, names)
            for name in names:
                self.assertEqual(archive.read(prefix + name), (ROOT / folder / name).read_bytes())

    def test_gameplay_captures_match_the_published_guides(self):
        docs = ROOT / "docs"
        guides = [docs / "showcase.md", docs / "players.md", *(docs / "features").glob("*.md")]
        names = {name for guide in guides for name in
                 re.findall(r"assets/gameplay/([a-z0-9-]+\.png)", guide.read_text(encoding="utf-8"))}
        with ZipFile(SOURCE_ZIP) as archive:
            prefix = "AtlasFactions/docs/assets/gameplay/"
            self.assertEqual({path[len(prefix):] for path in archive.namelist() if path.startswith(prefix)}, names)
            for name in names:
                self.assertEqual(archive.read(prefix + name), (docs / "assets/gameplay" / name).read_bytes())

    def test_packaged_command_tests_have_their_inputs(self):
        with ZipFile(SOURCE_ZIP) as archive:
            self.assertIsNone(archive.testzip())
            self.assertTrue((archive.getinfo("AtlasFactions/gradlew").external_attr >> 16) & 0o111)
            path = "core/src/mockTest/resources/commands.txt"
            self.assertEqual(archive.read("AtlasFactions/" + path), (ROOT / path).read_bytes())

    def test_gateway_sources_and_deployment_files_are_included(self):
        with ZipFile(SOURCE_ZIP) as archive:
            for name in ("docs/gateway.md", "gateway/build.gradle", "gateway/deploy/compose.yaml",
                         "gateway/deploy/egg-atlasgateway.json",
                         "gateway/src/main/java/com/massivecraft/atlasgateway/AtlasGateway.java",
                         "gateway/src/test/java/com/massivecraft/atlasgateway/GatewayHttpTest.java"):
                self.assertEqual(archive.read("AtlasFactions/" + name), (ROOT / name).read_bytes())
            for name in archive.namelist():
                self.assertNotIn(Path(name).name, ("gateway.properties", "tls-password.txt"))
                self.assertFalse(Path(name).name.startswith("gateway.db"))
                self.assertNotIn(Path(name).suffix, (".key", ".p12"))

    def test_dashboard_documentation_is_included(self):
        with ZipFile(SOURCE_ZIP) as archive:
            for page in ("faction-dashboard", "defense-checks", "coordination", "faction-progression"):
                path = "docs/features/" + page + ".md"
                self.assertEqual(archive.read("AtlasFactions/" + path), (ROOT / path).read_bytes())

    def test_printable_guide_describes_the_dashboard_and_list_commands(self):
        with ZipFile(SOURCE_ZIP) as archive:
            path = "docs/AtlasFactions-Feature-Guide.pdf"
            handbook = archive.read("AtlasFactions/" + path)
            self.assertEqual(handbook, (ROOT / path).read_bytes())

        output = subprocess.check_output(["pdftotext", "-enc", "UTF-8", "-", "-"], input=handbook)
        text = " ".join(output.decode("utf-8").split())
        for phrase in ("/f menu", "/f activity", "/f playtime", "/f contributions",
                       "/f check walls", "/f check buffers", "/f checks [player]", "/f checks top",
                       "/f defense", "/f alert <message>", "/f panic", "/f alerts settings",
                       "/f rally set", "/f rally clear", "/f ping", "check-tracking", "Folia uses the action bar",
                       "/f invite list", "factions.showinvites", "/f alt list", "ALT_LIST", "ALT_KICK",
                       "/f achievements progress", "/f perks activate watchtower", "factions.perks.manage",
                       "ACHIEVEMENT_UNLOCKED", "PERK_ACTIVATED", "PERKS_RESET"):
            self.assertTrue(phrase in text, f"Missing from the printable guide: {phrase}")
        for phrase in ("has no list output", "handler has no output"):
            self.assertFalse(phrase in text, f"Outdated list instructions: {phrase}")


if __name__ == "__main__":
    unittest.main()
