package com.lord.more_pups_legacy.entity;
public enum DogMode { FOLLOW, GUARD, RELAX, RETURN_TO_BED;
    public DogMode next() { return values()[(ordinal()+1)%values().length]; }
}
