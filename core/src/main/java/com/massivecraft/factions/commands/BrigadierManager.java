package com.massivecraft.factions.commands;

import com.massivecraft.factions.FactionsPlugin;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.tree.CommandNode;
import me.lucko.commodore.Commodore;
import me.lucko.commodore.CommodoreProvider;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

public class BrigadierManager {

    public Commodore commodore;
    public LiteralArgumentBuilder<Object> brigadier = LiteralArgumentBuilder.literal("factions");

    public BrigadierManager() {
        commodore = CommodoreProvider.getCommodore(FactionsPlugin.getInstance());
    }

    public void build() {
        commodore.register(brigadier.build());

        LiteralArgumentBuilder<Object> fLiteral = LiteralArgumentBuilder.literal("f");
        for (CommandNode<Object> node : brigadier.getArguments()) fLiteral.then(node);
        commodore.register(fLiteral.build());
    }

    public void addSubCommand(FCommand subCommand) {
        for (String alias : subCommand.getAliases()) {
            LiteralArgumentBuilder<Object> literal = LiteralArgumentBuilder.literal(alias);

            if (subCommand.requirements.brigadier != null) {
                Class<? extends BrigadierProvider> brigadierProvider = subCommand.requirements.brigadier;

                try {
                    Constructor<? extends BrigadierProvider> constructor = brigadierProvider
                            .getDeclaredConstructor(subCommand.getClass());
                    brigadier.then(constructor.newInstance(subCommand).get(literal));
                } catch (Exception exception) {
                    FactionsPlugin.getInstance().getLogger().log(
                            Level.WARNING,
                            "Unable to register Brigadier provider " + brigadierProvider.getName()
                                    + " for command " + subCommand.getClass().getName()
                                    + ". Bukkit command handling remains available.",
                            exception
                    );
                }
            } else {
                List<RequiredArgumentBuilder<Object, ?>> stack = new ArrayList<>();
                for (String required : subCommand.requiredArgs) {
                    stack.add(RequiredArgumentBuilder.argument(required, StringArgumentType.word()));
                }

                for (Map.Entry<String, String> optionalEntry : subCommand.optionalArgs.entrySet()) {
                    RequiredArgumentBuilder<Object, ?> optional;

                    if (optionalEntry.getKey().equalsIgnoreCase(optionalEntry.getValue())) {
                        optional = RequiredArgumentBuilder.argument(
                                ":" + optionalEntry.getKey(),
                                StringArgumentType.word()
                        );
                    } else {
                        optional = RequiredArgumentBuilder.argument(
                                optionalEntry.getKey() + "|" + optionalEntry.getValue(),
                                StringArgumentType.word()
                        );
                    }

                    stack.add(optional);
                }

                RequiredArgumentBuilder<Object, ?> previous = null;
                for (int i = stack.size() - 1; i >= 0; i--) {
                    if (previous == null) {
                        previous = stack.get(i);
                    } else {
                        previous = stack.get(i).then(previous);
                    }
                }

                if (previous == null) {
                    brigadier.then(literal);
                } else {
                    brigadier.then(literal.then(previous));
                }
            }
        }
    }
}
