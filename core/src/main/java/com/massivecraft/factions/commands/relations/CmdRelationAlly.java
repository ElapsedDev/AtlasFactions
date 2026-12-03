package com.massivecraft.factions.commands.relations;

import com.massivecraft.factions.commands.FRelationCommand;
import com.massivecraft.factions.relation.Relation;

public class CmdRelationAlly extends FRelationCommand {

    public CmdRelationAlly() {
        addAlias("ally");
        targetRelation = Relation.ALLY;
    }
}
