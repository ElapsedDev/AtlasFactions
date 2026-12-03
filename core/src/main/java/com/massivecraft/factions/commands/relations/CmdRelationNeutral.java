package com.massivecraft.factions.commands.relations;

import com.massivecraft.factions.commands.FRelationCommand;
import com.massivecraft.factions.relation.Relation;

public class CmdRelationNeutral extends FRelationCommand {

    public CmdRelationNeutral() {
        addAlias("neutral");
        targetRelation = Relation.NEUTRAL;
    }
}
