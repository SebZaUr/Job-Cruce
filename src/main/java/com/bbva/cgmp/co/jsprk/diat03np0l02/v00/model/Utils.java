package com.bbva.cgmp.co.jsprk.diat03np0l02.v00.model;

import com.bbva.lrba.properties.LRBAProperties;

public class Utils {

    private static final LRBAProperties lrbaProperties = new LRBAProperties();

    public static String getPropertyPhysicalName() {
        return lrbaProperties.getDefault( Constants.PROPERTY_PHYSICAL_TARGET_NAME ,Constants.DEFAULT_PHYSICAL_TARGET_NAME);
    }

    public static String getPropertyPhysicalTantiaName() {
        return lrbaProperties.getDefault( Constants.PROPERTY_PHYSICAL_TANTIA_NAME ,Constants.DEFAULT_PHYSICAL_TANTIA_NAME);
    }

    public static String getPropertyPhysicalOracleName() {
        return lrbaProperties.getDefault( Constants.PROPERTY_PHYSICAL_ORACLE_NAME ,Constants.DEFAULT_PHYSICAL_ORACLE_NAME);
    }

    private Utils() {
    }
}
