package com.massivecraft.factions.commands;

import com.mojang.brigadier.builder.ArgumentBuilder;

public interface BrigadierProvider {

    ArgumentBuilder<Object, ?> get(ArgumentBuilder<Object, ?> parent);

}
