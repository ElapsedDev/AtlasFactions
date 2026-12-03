package com.massivecraft.factions.commands.relations;

import com.massivecraft.factions.commands.FRelationCommand;
import com.massivecraft.factions.relation.Relation;

public class CmdRelationTruce extends FRelationCommand {

    public CmdRelationTruce() {
        addAlias("truce");
        targetRelation = Relation.TRUCE;
    }
}
