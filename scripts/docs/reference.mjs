import { readFileSync, readdirSync, writeFileSync } from 'node:fs'
import { parse } from 'yaml'
import {
    checkGatewayDefaults, commandTable, compare, gatewayRoutes,
    permissionTable, placeholders, routes
} from './inventory.mjs'
import { checkYaml, commandExamples, inventoryPage } from './guides.mjs'

const read = file => readFileSync(file, 'utf8').replaceAll('\r\n', '\n')
const core = 'core/src/main/java/com/massivecraft/factions/'
const resource = name => parse(read('core/src/main/resources/' + name + '.yml'))
const commands = routes(read('core/src/mockTest/resources/commands.txt'))
const plugin = resource('plugin')
const matches = (source, pattern) => Array.from(source.matchAll(pattern), match => match[1])

const updates = new Map()
const inventories = new Map(['docs/commands.md', 'docs/permissions.md'].map(file => [file, inventoryPage(read(file), file)]))

const version = read('build.gradle').match(/^version = '([^']+)'/m)?.[1]
const readme = read('README.md')
const badge = /(https:\/\/img\.shields\.io\/badge\/source-)[\w.-]+(-[\da-f]{6})\b/i
if (!version || !badge.test(readme)) throw new Error('Missing source version or README badge')
const current = readme.replace(badge, (_, prefix, color) => prefix + version.replaceAll('-', '--') + color)
updates.set('README.md', current)

compare('Root command', ['factions', 'f'], [...Object.keys(plugin.commands), ...plugin.commands.factions.aliases])
const menus = resource('menus')
const configured = new Set([menus['corner-settings'].permission])
const direct = new Set()
for (const path of readdirSync(core, { recursive: true })) {
    if (!path.endsWith('.java')) continue
    for (const name of matches(read(core + path), /\.hasPermission\("(factions\.[^"]+)"\)/g)) direct.add(name)
}
const permissions = permissionTable(commands, plugin.permissions, read(core + 'structure/Permission.java'), direct, configured)
updates.set('docs/permissions.md', inventories.get('docs/permissions.md').render(permissions))
const nodes = new Set(matches(permissions, /^\| `([^`]+)` \|/gm))

const tokens = placeholders(read(core + 'integration/placeholders/ClipPlaceholderAPIManager.java'))
compare('PlaceholderAPI', tokens, matches(read('docs/placeholders.md'), /^\| `(%[^%]+%)` \|/gm))

const api = read('gateway/src/main/java/com/massivecraft/atlasgateway/GatewayApi.java')
const gateway = read('docs/gateway.md')
checkGatewayDefaults(read('gateway/src/main/java/com/massivecraft/atlasgateway/GatewayConfig.java'), gateway)
const operations = gatewayRoutes(api)
compare('HTTP operations', operations, matches(gateway, /^\| `([A-Z]+ \/v1\/[^`]+)` \|/gm))
const events = read('commons/src/main/java/com/massivecraft/factions/gateway/GatewayEvent.java')
const names = events.split('enum GatewayEvent {')[1].split('}')[0].split(',').map(name => name.trim())
const eventTable = gateway.split('| Category | Events |')[1].split('\n\n')[0]
compare('Webhook events', names, matches(eventTable, /`([A-Z_]+)`/g))

const examplesIn = commandExamples(commands)
const guides = new Map()
// Prefer the owning feature when several walkthroughs use the same command.
const preferred = {
    tasks: 'duties', attendance: 'duties',
    profile: 'recruitment', lff: 'recruitment', recruit: 'recruitment',
    applications: 'recruitment', apply: 'recruitment', recruitadmin: 'recruitment',
    raids: 'raid-timers-and-grace', top: 'faction-top',
    menu: 'faction-dashboard', contributions: 'faction-dashboard', levels: 'faction-progression',
    achievements: 'faction-progression', perks: 'faction-progression', quests: 'faction-progression',
    help: 'staff-commands', reload: 'staff-commands',
    invite: 'invitations-and-bans', kick: 'invitations-and-bans', join: 'invitations-and-bans',
    tnt: 'tnt-vault', 'tnt fill': 'tnt-fill', 'tnt menu': 'tnt-fill'
}
const defaults = { 'config.yml': resource('config'), 'factions.yml': resource('factions'), 'menus.yml': menus }
const pages = readdirSync('docs', { recursive: true })
    .map(path => path.replaceAll('\\', '/'))
    .filter(path => !path.startsWith('.') && path.endsWith('.md')).sort().map(path => 'docs/' + path)
let examples = 0
for (const file of ['README.md', ...pages]) {
    const source = inventories.get(file)?.authored ?? read(file)
    for (const name of matches(source, /`(factions\.[a-z0-9.*_-]+)`/g)) {
        if (!nodes.has(name) && !['factions.yml', 'factions.json'].includes(name)) {
            throw new Error(file + ' references unknown permission ' + name)
        }
    }
    let invoked
    try {
        invoked = examplesIn(source)
    } catch (error) {
        throw new Error(file + ' ' + error.message, { cause: error })
    }
    if (file.startsWith('docs/features/') || file === 'docs/gateway.md') {
        for (const name of invoked) {
            if (guides.has(name)) continue
            if (preferred[name] && file !== 'docs/features/' + preferred[name] + '.md') continue
            guides.set(name, file.slice('docs/'.length))
        }
    }
    for (const [, , format, text] of source.matchAll(/^(\x60{3}|~~~)(yaml|yml|json)\n([\s\S]*?)^\1\s*$/gm)) {
        try {
            if (format === 'json') {
                JSON.parse(text)
            } else {
                checkYaml(text, defaults)
            }
        } catch (error) {
            throw new Error(file + ' example ' + error.message, { cause: error })
        }
        examples++
    }
}
updates.set('docs/commands.md', inventories.get('docs/commands.md').render(commandTable(commands, guides)))
for (const [file, updated] of updates) {
    if (updated === read(file)) continue
    if (!process.argv.includes('--write')) throw new Error('Stale ' + file + '. Run npm run docs:sync and review the changes.')
    writeFileSync(file, updated)
}
console.log(commands.length, 'routes,', nodes.size, 'permission names,', new Set(tokens).size, 'placeholders,', operations.size,
    'HTTP operations,', names.length, 'events,', examples, 'configuration and JSON examples checked')
