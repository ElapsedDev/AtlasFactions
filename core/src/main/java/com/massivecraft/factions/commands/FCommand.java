package com.massivecraft.factions.commands;

import com.massivecraft.factions.message.Refactor;
import com.massivecraft.factions.message.TL;
import com.massivecraft.factions.Faction;
import com.massivecraft.factions.Factions;
import com.massivecraft.factions.FactionsPlugin;
import com.massivecraft.factions.relation.Relation;
import com.massivecraft.factions.structure.Role;
import com.massivecraft.factions.util.*;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.function.BooleanSupplier;

public abstract class FCommand implements TabCompleter {

    // Command Aliases
    @Getter
    private final List<String> aliases = new ArrayList<>();

    // Information on the args
    public final List<String> requiredArgs = new ArrayList<>();
    public final LinkedHashMap<String, String> optionalArgs = new LinkedHashMap<>();

    // Requirements to execute this command
    public CommandRequirements requirements;

    // Subcommands
    public final List<FCommand> subCommands = new ArrayList<>();

    // alias (lowercase) -> subcommand
    private final Map<String, FCommand> subCommandIndex = new HashMap<>();

    private BooleanSupplier featureEnabled = () -> true;

    // Help
    public final List<String> helpLong = new ArrayList<>();
    public CommandVisibility visibility = CommandVisibility.VISIBLE;

    @Setter
    private String helpShort;

    @Getter
    private static FCommand instance;

    public FCommand() {

        instance = this;

        this.requirements = new CommandRequirements.Builder(null).build();
    }

    public FCommand getCmdAutoHelp() {
        return new CmdAutoHelp();
    }

    public abstract void perform(CommandContext context);

    public void execute(CommandContext context) {
        // Check the parent before routing so aliases and nested commands share its switch.
        if (!isFeatureEnabled()) {
            TL.GENERIC_COMMANDDISABLED.send(context.sender);
            return;
        }

        // Traverse into a matching subcommand (fast index lookup)
        if (!context.args.isEmpty()) {
            String first = context.args.get(0);
            if (first != null && !first.isEmpty()) {
                FCommand sub = getSubCommand(first);
                if (sub != null) {
                    context.args.remove(0);
                    context.commandChain.add(this);
                    sub.execute(context);
                    return;
                }
            }
        }

        if (!validCall(context)) return;
        if (!isEnabled(context)) return;

        perform(context);
    }

    // -------------------------------------------------------------------------
    // Subcommand Index
    // -------------------------------------------------------------------------

    private FCommand getSubCommand(String token) {
        return subCommandIndex.get(token.toLowerCase());
    }

    public void addAlias(List<String> aliases) {
        this.aliases.addAll(aliases);
    }

    public void addAlias(String alias) {
        this.aliases.add(alias);
    }

    public void addAlias(String... aliases) {
        this.aliases.addAll(Arrays.asList(aliases));
    }

    public boolean isFeatureEnabled() {
        return featureEnabled.getAsBoolean();
    }

    protected void addSubCommand(FCommand subCommand, BooleanSupplier enabled) {
        subCommand.featureEnabled = enabled;
        addSubCommand(subCommand);
    }

    public void addSubCommand(FCommand subCommand) {
        this.subCommands.add(subCommand);

        // Index all aliases for fast lookup
        for (String a : subCommand.aliases) {
            if (a == null) continue;
            subCommandIndex.put(a.toLowerCase(), subCommand);
        }
    }

    // -------------------------------------------------------------------------
    // Tab Completion (tree-aware + fast)
    // -------------------------------------------------------------------------

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args == null) return java.util.Collections.emptyList();

        // Spigot sometimes gives [""] for the first arg.
        if (args.length == 1 && (args[0] == null || args[0].isEmpty())) {
            return suggestSubCommands(sender, this, "");
        }

        final String prefixLower = (args.length == 0 || args[args.length - 1] == null)
                ? ""
                : args[args.length - 1].toLowerCase();

        // Walk the tree using args except the last (the one we're completing)
        FCommand node = this;
        for (int i = 0; i < args.length - 1; i++) {
            String token = args[i];
            if (token == null || token.isEmpty()) continue;

            FCommand next = node.getSubCommand(token);
            if (next == null) break;
            if (!next.isFeatureEnabled()) return Collections.emptyList();
            node = next;
        }

        // Prefer suggesting subcommands of the current node
        List<String> subs = suggestSubCommands(sender, node, prefixLower);
        if (!subs.isEmpty()) return subs;

        // Fallback to common tokens
        return suggestCommonTokens(prefixLower);
    }

    private List<String> suggestSubCommands(CommandSender sender, FCommand parent, String prefixLower) {
        final List<String> out = new ArrayList<>();

        for (FCommand sub : parent.subCommands) {
            if (!sub.isFeatureEnabled() || sub.visibility == CommandVisibility.INVISIBLE) continue;

            // playerOnly commands should not be suggested to console
            if (sub.requirements != null && sub.requirements.playerOnly && !(sender instanceof Player)) continue;

            // permission check (safe)
            if (sub.requirements != null && sub.requirements.permission != null) {
                String permNode = sub.requirements.permission.node;
                if (permNode != null && !permNode.isEmpty() && !sender.hasPermission(permNode)) continue;
            }

            for (String a : sub.aliases) {
                if (a == null) continue;
                if (prefixLower.isEmpty() || a.toLowerCase().startsWith(prefixLower)) {
                    out.add(a);
                }
            }
        }

        return out;
    }

    private List<String> suggestCommonTokens(String prefixLower) {
        final List<String> out = new ArrayList<>();

        for (Role r : Role.values()) addIfMatches(out, r.nicename, prefixLower);
        for (Relation rel : Relation.values()) addIfMatches(out, rel.nicename, prefixLower);

        for (Player p : Bukkit.getOnlinePlayers()) addIfMatches(out, p.getName(), prefixLower);

        // If this becomes heavy with a lot of factions, we can cache tags with a TTL.
        for (Faction f : Factions.getInstance().getAllFactions()) {
            addIfMatches(out, ChatColor.stripColor(f.getTag()), prefixLower);
        }

        return out;
    }

    private void addIfMatches(List<String> out, String candidate, String prefixLower) {
        if (candidate == null) return;
        if (prefixLower.isEmpty() || candidate.toLowerCase().startsWith(prefixLower)) out.add(candidate);
    }

    // -------------------------------------------------------------------------
    // Validation / Enable checks
    // -------------------------------------------------------------------------

    public boolean validCall(CommandContext context) {
        return requirements.computeRequirements(context, true) && validArgs(context);
    }

    public boolean isEnabled(CommandContext context) {
        if (FactionsPlugin.getInstance().isLocked() && requirements.disableOnLock) {
            TL.message(context.player, "Factions was locked by an admin. Please try again later.");
            return false;
        }
        return isFeatureEnabled();
    }

    public boolean validArgs(CommandContext context) {
        if (context.args.size() < this.requiredArgs.size()) {
            if (context.sender != null) {
                TL.GENERIC_ARGS_TOOFEW.send(context.player);
                TL.message(context.player, this.getUseageTemplate(context) + " &r" + this.getUsageTranslation().toString());
            }
            return false;
        }

        if (context.args.size() > this.requiredArgs.size() + this.optionalArgs.size() && this.requirements.errorOnManyArgs) {
            if (context.sender != null) {
                List<String> theToMany = context.args.subList(this.requiredArgs.size() + this.optionalArgs.size(), context.args.size());
                TL.GENERIC_ARGS_TOOMANY.send(context.player, new Refactor("<value>", TextUtil.implode(theToMany, " ")));
            }
            return false;
        }
        return true;
    }

    // -------------------------------------------------------------------------
    // Help / Usage
    // -------------------------------------------------------------------------

    public String getHelpShort() {
        return (this.helpShort == null) ? getUsageTranslation().toString() : this.helpShort;
    }

    public abstract TL getUsageTranslation();

    // -------------------------------------------------------------------------
    // Usage Templates (kept compatible with existing naming)
    // -------------------------------------------------------------------------

    public String getUseageTemplate(boolean addShortHelp) {
        return getUseageTemplate(null, addShortHelp);
    }

    public String getUseageTemplate(CommandContext context) {
        return getUseageTemplate(context, false);
    }

    public String getUseageTemplate(CommandContext context, boolean addShortHelp) {
        FactionsPlugin plugin = FactionsPlugin.getInstance();

        StringBuilder ret = new StringBuilder();
        ret.append(TL.COMMAND_USAGE_TEMPLATE_COLOR.getDefault());
        ret.append("/f ");

        // Preserve your old chain behavior
        if (context != null && context.commandChain.size() >= 2) {
            ret.append(context.commandChain.get(1).aliases.get(0)).append(" ");
        }

        if (!this.aliases.isEmpty()) {
            ret.append(this.aliases.get(0));
        }

        List<String> args = new ArrayList<>();

        for (String requiredArg : this.requiredArgs) {
            args.add("<" + requiredArg + ">");
        }

        for (Map.Entry<String, String> optionalArg : this.optionalArgs.entrySet()) {
            String val = optionalArg.getValue();
            if (val == null) val = "";
            else val = "=" + val;
            args.add("[" + optionalArg.getKey() + val + "]");
        }

        if (!args.isEmpty()) {
            ret.append(plugin.getTextUtil().parseTags(" "));
            ret.append(TextUtil.implode(args, " "));
        }

        if (addShortHelp) {
            ret.append(plugin.getTextUtil().parseTags(" "));
            ret.append(TL.COMMAND_USAGE_DESCRIPTION_COLOR.getDefault()).append(this.getHelpShort());
        }

        return ret.toString();
    }
}
