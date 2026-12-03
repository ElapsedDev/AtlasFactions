package com.massivecraft.factions.config.annotation;

import com.massivecraft.factions.config.adapter.ConfigAdapter;
import com.massivecraft.factions.config.adapter.ScalarAdapter;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface ConfigValue {

    String value();

    String file() default "config.yml";

    Class<? extends ConfigAdapter> adapter() default ScalarAdapter.class;

    boolean writeDefault() default true;
}
