# Contributing

Start with a small change that can be tested independently. Describe the user-visible problem and the server versions or integrations involved. Omit credentials, private configuration, worlds and local API JARs from reports and patches.

## Preview the wiki

Use Node.js 22 and npm from the repository root. Only the wiki needs Node. Search runs locally in the browser. The site uses bundled assets and needs no hosted search service, analytics account or API key.

```sh
npm ci --ignore-scripts
npm run docs:dev
```

Open the local URL printed by VitePress, including `/AtlasFactions/`. For a production preview run `npm run docs:check` and then `npm run docs:preview`. The static site is written to `docs/.vitepress/dist/`. The checks never publish it. The theme serves Geist locally from `@fontsource-variable/geist`. Keep `geist-license.txt` (SIL Open Font License 1.1) with the built site.

## Publish the wiki

In the public AtlasFactions repository, open [Settings → Pages](https://github.com/ElapsedDev/AtlasFactions/settings/pages)
and select **GitHub Actions** under **Build and deployment → Source**. If the `github-pages`
environment restricts deployments, allow `main`.

Each push to `main` publishes [the wiki](https://elapseddev.github.io/AtlasFactions/) after the
documentation checks pass. Only `docs/.vitepress/dist/` is uploaded. The separate deployment
job uses GitHub's built-in credentials. Pull requests, forks and other branches only run checks.

To publish the current version again, open [Verify Modern distribution and wiki](https://github.com/ElapsedDev/AtlasFactions/actions/workflows/verify.yml),
choose **Run workflow**, select `main` and run it. The deployment job links to the published site.

## Keep guides in sync

- Edit the Markdown under `docs/`. Add a new guide to [the table of contents](SUMMARY.md), which also drives the VitePress sidebar, and the public file list in `scripts/package-source.py`. Use relative Markdown links so guides work on GitHub too.
- For the [showcase](showcase.md), capture the running plugin in a test world with sample players. Keep chat, coordinates and tooltips free of private data. Use unedited 3:2 PNGs in `docs/assets/showcase/`, describe each image in its alt text and record the server version and optional settings. Keep illustrations separate from gameplay.
- For command changes, update the reviewed routing inventory with its [registration test](testing.md#command-and-gameplay-tests). Run `npm run docs:sync` to refresh the source version badge and the command and permission tables, then review the diff. Keep explanatory text outside the generated sections.
- Check placeholder names, Gateway routes and event names against the implementation. Include an example of each command, including parent commands that open help. Use sanitized YAML examples and label the first line with the owning file, such as `# menus.yml`. For a nested excerpt, include the path as in `# factions.yml > progression.quests`. Label diagrams and screenshots accurately.
- Run `npm run docs:check`. This runs the checker tests, compares the source inventories, validates examples, builds the site and checks local links, fragments and assets. Review the affected pages in both themes and on a narrow screen.

## Verify a code change

Use [JDK 21 and the Gradle wrapper](dependencies.md). Run `./gradlew checkModern` for public dependencies. For a complete release with the three Legacy inputs run `./gradlew clean releaseCheck`. With the separately supplied optional API files, also run `./gradlew -Patlas.localAdapters=true clean releaseCheck`.

Follow the [Java style guide](STYLE.md) and [architecture decisions](decisions/README.md). Add a regression test for changed behavior. Update the relevant guide and [changelog](https://github.com/ElapsedDev/AtlasFactions/blob/main/CHANGELOG.md).

Update [API documentation](core-api.md) and signature tests together for public contract changes. Include migration coverage for [storage changes](storage.md). Document new asynchronous work in [threading](threading.md). Compatibility claims require testing the exact server build. Keep the [license](https://github.com/ElapsedDev/AtlasFactions/blob/main/LICENSE) and [attribution notices](https://github.com/ElapsedDev/AtlasFactions/blob/main/notices/README.md) with redistributed copies.
