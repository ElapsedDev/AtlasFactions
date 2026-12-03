package com.massivecraft.factions.modules.permissions;

import com.massivecraft.factions.FPlayer;

import java.util.Map;

public interface Permissable {
    
    String replacePlaceholders(String string, FPlayer fme);
    
    String name();
    
    Map<PermissableAction, Access> getDefaultActions();

}
