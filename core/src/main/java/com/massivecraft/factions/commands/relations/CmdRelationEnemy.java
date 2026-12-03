package com.massivecraft.factions.commands.relations;

import com.massivecraft.factions.commands.FRelationCommand;
import com.massivecraft.factions.relation.Relation;

public class CmdRelationEnemy extends FRelationCommand {

    public CmdRelationEnemy() {
        addAlias("enemy");
        targetRelation = Relation.ENEMY;
    }
}
