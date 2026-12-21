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
                         "docs/showcase.md", "docs/feature-toggles.md", "docs/.vitepress/theme/Showcase.vue",
                         ".github/workflows/verify.yml",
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
            for page in ("faction-dashboard", "duties", "defense-checks", "coordination", "faction-progression"):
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
                       "factionMemberLimit", "factions.join.others", "factions.join.any", "/f rename <tag>",
                       "/f achievements progress", "/f perks activate watchtower", "factions.perks.manage",
                       "ACHIEVEMENT_UNLOCKED", "PERK_ACTIVATED", "PERKS_RESET",
                       "Later commands can still run", "View only", "Feature toggles",
                       "EssentialsX 2.22.0", "adapter=essentialsx-v2", "homesTeleportCommandEssentialsIntegration",
                       "rechecks the name and location before removal", "/back cannot block a later teleport",
                       "rechecks shield access", "rechecks the tier and your permissions",
                       "suspend alt invitations", "/f alt join Ember", "without a regular roster spot",
                       "Logging out keeps the original deadline", "destinations again after warmup",
                       "The view closes if you lose access", "rechecks TNT_FILL before each transfer",
                       "checks MISSION_CONTROL when you select or cancel a mission and when the picker stops",
                       "destinations again after warmup and at landing", "lose access during a base scan",
                       "Open TNT balance views close on refresh", "vault pays only for TNT that fits",
                       "one stack per dispenser", "clears and closes on refresh if bypass ends",
                       "EssentialsX aliases /eback, /return and /ereturn", "Cancelling a nearby warp",
                       "checks both arrivals if a safe block and facing match both requests",
                       "at landing, even when you name yourself", "leaves later returns to that block protected",
                       "Lowering max-radius applies to open menus on /f reload for both loading and returning TNT",
                       "Both routes require factions.alts", "the chest is disabled or its size changes",
                       "balance views recheck VAULT before each action and on refresh",
                       "Simultaneous transfers share one balance", "across chunk boundaries",
                       "A dispenser holding 15 needs just one TNT",
                       "/f tasks assign Alex", "/f tasks rotate @east", "/f attendance checkin",
                       "/f tasks assign player:All", "clock moves backwards", "share one timestamp and save",
                       "retries the next minute", "Add <tasks> to custom contribution lore",
                       "mission and duty progress together", "newly unlocked quest starts counting on the next",
                       "saved deadline survives restarts",
                       "factions.tasks.manage", "duties.gateway", "GET /v1/attendance", "EVENT_CHECKED_IN",
                       "/f lff publish", "/f recruit open", "/f applications mine", "/f applications accept Alex",
                       "factions.recruit.manage", "/v1/applications", "APPLICATION_RECEIVED",
                       "When a faction disbands", "Only a successful invitation closes the application",
                       "use the player UUID", "reopen the new card",
                       "Recruiters can invite even with faction listings off", "leaves live listings unchanged",
                       "replace or clear outdated choices", "Invalid imported tags or founding times",
                       "For tags with spaces", "Keep the # suffix in a suggested reply",
                       "Private notes stay with the selected application",
                       "/f raids history", "/f raids stats", "/f rcontrol breach River", "/f top menu",
                       "/f top history [tag]", "/f top compare Sky", "GET /v1/raids/history",
                       "GET /v1/top/history", "BASE_BREACHED", "RAID_ENDED",
                       "Back rechecks territory and permanent faction restrictions",
                       "Atlas saves both sides together", "Incomplete reports trigger JSON backup recovery",
                       "New factions join the next scan", "the next accepted scan starts a fresh leadership interval",
                       "stay paired for those 12 minutes", "95 of 100 TNT"):
            self.assertTrue(phrase in text, f"Missing from the printable guide: {phrase}")
        for phrase in ("has no list output", "handler has no output", "An error stops the batch"):
            self.assertNotIn(phrase, text)
        toggles = (ROOT / "docs/feature-toggles.md").read_text(encoding="utf-8")
        compact = "".join(text.split())
        for key, default in re.findall(r"^\| `([\w.-]+)` \| (true|false) \|", toggles, re.MULTILINE):
            self.assertTrue(key + default in compact, f"Missing or stale toggle in the handbook: {key}")


if __name__ == "__main__":
    unittest.main()
