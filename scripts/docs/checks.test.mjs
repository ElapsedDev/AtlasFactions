import assert from 'node:assert/strict'
import { mkdtempSync, readdirSync, readFileSync, rmSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import test from 'node:test'
import { parse } from 'yaml'
import wiki from '../../docs/.vitepress/config.mjs'
import {
    checkExample, checkGatewayDefaults, commandPaths, commandTable, compare, gatewayRoutes,
    permissionTable, placeholders, routes
} from './inventory.mjs'
import { checkYaml, commandExamples, inventoryPage } from './guides.mjs'
import { checkProgressionBookmarks, checkSite } from './links.mjs'

test('preserves child aliases, permission suffixes and restrictions', () => {
    const commands = routes('money,bank | bank | member | - | - | 0..0 | locked\n' +
        'money deposit,d | bank | member | - | BANK_DEPOSIT | 1..1 | locked')
    const guides = new Map([['money', 'bank.md'], ['money deposit', 'bank.md']])
    assert.equal(commandPaths(commands).get('bank d'), 'money deposit')
    assert.match(commandTable(commands, guides), /\[`\/f money deposit`\]\(bank.md\) \| `d` \| `1\.\.1` \| member \| Faction `BANK_DEPOSIT` · tab `factions.bank`/)
    guides.delete('money deposit')
    assert.throws(() => commandTable(commands, guides), /Add a guide/)
    assert.throws(() => routes('money | bank'), /Unrecognized/)
})

test('action routes distinguish tab and console nodes from player access', () => {
    const commands = routes('disband | disband | any | LEADER | DISBAND | 0..1 | locked\n' +
        'menu | menu | member | RECRUIT | - | 0..0 | locked')
    const table = commandTable(commands, new Map([['disband', 'staff.md'], ['menu', 'dashboard.md']]))
    assert.match(table, /Faction `DISBAND` · fallback leader · tab \+ console `factions.disband`/)
    assert.match(table, /Bukkit `factions.menu` · recruit/)
})

test('only the actual route receives guide coverage, including nested aliases', () => {
    const commands = routes('money,bank | bank | member | - | - | 0..0 | locked\n' +
        'money deposit,d | bank | member | - | BANK_DEPOSIT | 1..1 | locked')
    const examples = commandExamples(commands)
    const child = examples('`/factions bank d 100`')
    assert.deepEqual([...child], ['money deposit'])
    assert.throws(() => commandTable(commands, new Map([...child].map(name => [name, 'bank.md']))), /for \/f money$/)
    assert.deepEqual([...examples('`/f bank`')], ['money'])
    assert.throws(() => examples('`/f bank d`'), /arguments/)
})

test('guide rows reject misspelled children and swapped or missing permission cells', () => {
    const examples = commandExamples(routes('check | check | member | RECRUIT | - | 0..0 | locked\n' +
        'check walls | check.walls | member | RECRUIT | - | 0..0 | locked\n' +
        'check buffers | check.buffers | member | RECRUIT | - | 0..0 | locked'))
    const row = '| Command | Bukkit permission |\n| [`/f check walls`](guide.md) | `factions.check.walls` |'
    assert.deepEqual([...examples(row)], ['check walls'])
    assert.throws(() => examples('`/f check wallz`'), /subcommand/)
    assert.throws(() => examples(row.replace('.walls', '.buffers')), /Expected factions.check.walls/)
    assert.throws(() => examples(row.replace('`factions.check.walls`', '')), /Expected factions.check.walls/)
    assert.throws(() => examples('| `/f check walls` | Requires `factions.check.buffers`. |'), /Expected factions.check.walls/)
    assert.deepEqual([...examples('`/f check` and `/f check walls`')], ['check', 'check walls'])
})

test('sync can replace removed commands and permissions without hiding stale prose', () => {
    const examples = commandExamples(routes('travel | travel | player | - | - | 0..0 | locked'))
    const before = 'See `/f travel`\n<!-- inventory -->\n`/f wild` | `factions.wild`\n<!-- end inventory -->\nEnd'
    const page = inventoryPage(before, 'commands.md')
    assert.deepEqual([...examples(page.authored)], ['travel'])
    const after = page.render('`/f travel` | `factions.travel`')
    assert.equal(after, before.replace('`/f wild` | `factions.wild`', '\n`/f travel` | `factions.travel`\n'))
    assert.equal(inventoryPage(after, 'commands.md').render('`/f travel` | `factions.travel`'), after)
    assert.throws(() => examples(inventoryPage(before + ' `/f wild`', 'commands.md').authored), /Unknown command/)
    assert.throws(() => inventoryPage(before + before, 'commands.md'), /markers/)
})

test('each Gateway onboarding path keeps key creation and approval with the leader', () => {
    for (const file of ['gateway', 'gateway-client']) {
        const guide = readFileSync('docs/' + file + '.md', 'utf8')
        assert.match(guide, /leader[\s\S]*?`POST \/v1\/keys`[\s\S]*?`\/f api read <fingerprint>`/i)
        assert.match(guide, /never approve someone else's fingerprint/i)
        assert.doesNotMatch(guide, /give (?:the |your )?(?:faction )?leader the fingerprint/i)
    }
})

test('YAML excerpts are validated against their declared file and nested section', () => {
    const defaults = { 'menus.yml': { shop: {} }, 'factions.yml': { progression: { quests: [{ target: 1 }] } } }
    checkYaml('# factions.yml > progression.quests\n- target: 12', defaults)
    assert.throws(() => checkYaml('# menus.yml\nprogression: {}', defaults), /Unknown configuration key/)
    assert.throws(() => checkYaml('# config.yml\nshop: {}', defaults), /source file/)
    assert.throws(() => checkYaml('shop: {}', defaults), /source file/)
    assert.throws(() => checkYaml('# factions.yml > progression.quest\n- target: 1', defaults), /Unknown path/)
})

test('explicit false, inherited and enum-only permissions stay distinct', () => {
    const permissions = {
        'factions.api': { default: false },
        'factions.kit': { children: { 'factions.menu': true } }
    }
    const output = permissionTable([], permissions, 'MENU("menu"),\nAPI_HOOKS("api.hooks");')
    assert.match(output, /`factions.api` \| false/)
    assert.match(output, /`factions.menu` \| — \| `factions.kit` \| child, enum/)
    assert.match(output, /`factions.api.hooks` \| — \| — \| enum/)
})

test('checks method and path, including the variable hook identifier', () => {
    const operations = gatewayRoutes('method.equals("DELETE") && path.matches("/v1/hooks/[a-f0-9-]{36}")')
    compare('routes', operations, ['DELETE /v1/hooks/<id>'])
    assert.throws(() => compare('routes', operations, ['POST /v1/hooks/<id>']), /Missing.*DELETE.*unexpected.*POST/)
    assert.throws(() => compare('events', [], []), /mismatch/)
})

test('keeps relational placeholders distinct from single-player and leaderboard values', () => {
    const tokens = placeholders('getIdentifier() { return "test"; } case "relation": public String onRequest(' +
        'placeholder.startsWith("faction_top_") case "faction_top_peak":' +
        'placeholder.startsWith("faction_value_") placeholder.startsWith("faction_position_") case "level":' +
        'private String resolveFactionValue( case "block": "faction_value_verified".equals(placeholder)')
    compare('tokens', tokens, ['%rel_test_relation%', '%test_level%', '%test_faction_value_block%',
        '%test_faction_position_1%', '%test_faction_top_peak%', '%test_faction_value_verified%'])
})

test('verifies paired Gateway defaults and empty properties', () => {
    const properties = '    enabled=true\n    allow=false\n    path='
    const table = '| Property | Default | Purpose |\n| `enabled`, `allow` | true, false | Policy |\n| `path` | empty | File |'
    checkGatewayDefaults(properties, table)
    assert.throws(() => checkGatewayDefaults(properties, table.replace('true, false', 'false, true')), /defaults mismatch/)
})

test('examples reject unknown settings, invalid nested list fields and quoted booleans', () => {
    const schema = { enabled: false, quests: [{ target: 5 }] }
    checkExample({ quests: [{ target: 3 }] }, schema, 'progression')
    assert.throws(() => checkExample({ enable: true }, schema, 'progression'), /Unknown.*enable/)
    assert.throws(() => checkExample({ enabled: 'true' }, schema, 'progression'), /Wrong type/)
    assert.throws(() => checkExample({ quests: [{ total: 1 }] }, schema, 'progression'), /Unknown.*total/)
})

test('reward examples allow optional fields from later rows and still check their names and types', () => {
    const defaults = { 'factions.yml': { progression: {
        achievements: { entries: [{ id: 'bronze' }, { id: 'gold', badge: 'Sentinel' }] },
        perks: { entries: [{ id: 'watch' }, { id: 'elite', achievement: 'gold' }] }
    } } }
    const achievement = '# factions.yml > progression.achievements.entries\n- id: angler\n  badge: Angler'
    const perk = '# factions.yml > progression.perks.entries\n- id: harbor\n  achievement: angler'
    checkYaml(achievement, defaults)
    checkYaml(perk, defaults)
    assert.throws(() => checkYaml(achievement.replace('badge:', 'badges:'), defaults), /Unknown.*badges/)
    assert.throws(() => checkYaml(perk.replace('angler', '12'), defaults), /Wrong type.*achievement/)
})

test('the README Documentation button opens the published wiki at its configured base', () => {
    const readme = readFileSync('README.md', 'utf8')
    const button = readme.match(/\[!\[Documentation\]\(([^)]+)\)\]\(([^)]+)\)/)
    assert.ok(button, 'Missing Documentation button')
    assert.match(readFileSync(button[1], 'utf8'), /<svg\b/)
    assert.equal(button[2], 'https://elapseddev.github.io' + wiki.base)
})

function screenshots(markdown) {
    const captures = new Set()
    for (const [, alt, file] of markdown.matchAll(/!\[([^\]]*)\]\((?:docs\/|\.\.\/)?(assets\/(?:showcase|gameplay)\/[\w-]+\.png)\)/g)) {
        assert.ok(alt.trim(), 'Missing screenshot description for ' + file)
        const png = readFileSync('docs/' + file)
        assert.equal(png.subarray(0, 8).toString('hex'), '89504e470d0a1a0a', file)
        assert.equal(png.readUInt32BE(16) * 2, png.readUInt32BE(20) * 3, file + ' must fit the 3:2 preview')
        captures.add(file)
    }
    return captures
}

test('each feature guide illustrates the in-game controls or response', () => {
    for (const file of readdirSync('docs/features').filter(name => name.endsWith('.md'))) {
        const captures = screenshots(readFileSync(join('docs/features', file), 'utf8'))
        assert.ok(captures.size, 'Missing in-game example for ' + file)
    }
})

test('the README previews use the full wiki captures and link to the published showcase', () => {
    const readme = readFileSync('README.md', 'utf8')
    const guide = readFileSync('docs/showcase.md', 'utf8')
    assert.ok(readme.includes('](https://elapseddev.github.io' + wiki.base + 'showcase.html)'))
    const captures = screenshots(guide)
    assert.equal(captures.size, 11)
    const previews = screenshots(readme)
    assert.equal(previews.size, 6)
    for (const file of previews) assert.ok(captures.has(file), file)
})

test('the toggle reference covers every bundled boolean setting with its file and default', () => {
    const expected = new Map()
    function collect(prefix, settings) {
        for (const [key, value] of Object.entries(settings)) {
            const path = prefix + '.' + key
            if (typeof value === 'boolean') expected.set(path, String(value))
            else if (value && typeof value === 'object' && !Array.isArray(value)) collect(path, value)
        }
    }
    for (const file of ['config.yml', 'factions.yml', 'menus.yml']) {
        collect(file, parse(readFileSync('core/src/main/resources/' + file, 'utf8')))
    }

    const documented = new Map()
    let file
    for (const line of readFileSync('docs/feature-toggles.md', 'utf8').split('\n')) {
        const row = line.match(/^\| `([\w.-]+)` \| (Default|true|false) \|/)
        if (!row) continue
        if (row[2] === 'Default') {
            file = row[1]
            continue
        }
        const key = file + '.' + row[1]
        assert.ok(!documented.has(key), 'Duplicate toggle ' + key)
        documented.set(key, row[2])
    }
    assert.deepEqual(documented, expected)
})

test('a removed progression bookmark fails even when nothing on the site links to it', () => {
    const pages = new Map([
        ['features/faction-progression.html', { ids: new Set(['faction-progression', 'faction-levels-and-quests']) }],
        ['placeholders.html', { ids: new Set(['faction-progression', 'levels-and-quests']) }]
    ])
    checkProgressionBookmarks(pages)
    for (const { ids } of pages.values()) {
        for (const id of [...ids]) {
            ids.delete(id)
            assert.throws(() => checkProgressionBookmarks(pages), /Missing bookmark/)
            ids.add(id)
        }
    }
})

test('checks relative, project-prefixed, published and fragment links on rendered HTML', t => {
    const root = mkdtempSync(join(tmpdir(), 'atlas-pages-'))
    t.after(() => rmSync(root, { recursive: true }))
    const home = join(root, 'index.html')
    writeFileSync(join(root, 'guide.html'), '<h2 id="setup">Setup</h2>')
    writeFileSync(home, '<a href="/AtlasFactions/guide.html#setup">Guide</a>')
    checkSite(root)
    for (const link of ['<a href="guide.html#gone">', '<img src="unknown.svg">', '<a href="/guide.html">',
        '<a href="https://elapseddev.github.io/AtlasFactions/guide.html#gone">']) {
        writeFileSync(home, link)
        assert.throws(() => checkSite(root), /missing/)
    }
})
