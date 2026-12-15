package com.cobbleserverutils.machine;

/** Added to every living entity; only an owned companion ever has stars. Kept on the entity, so a hit needs no lookup. */
public interface StarBearer {
    int cobblegacha$stars();
    /** Which state of the rules and stars the buffs on this entity were made from. */
    int cobblegacha$starRevision();
    double cobblegacha$starBase();
    void cobblegacha$stars(int stars, int revision, double base);
    /** The last hit this companion dealt, for the Star Goggles: its damage, the part from stars, and its age then. */
    float cobblegacha$hit();
    float cobblegacha$hitBonus();
    int cobblegacha$hitTick();
    void cobblegacha$hit(float damage, float bonus, int tick);
}
