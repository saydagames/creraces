package mc.sayda.creraces.util;

import mc.sayda.creraces.race.Race;

import javax.annotation.Nullable;

/** creraces:phasing, cached once per tick for collisions. Implemented by Player. */
public interface IPhasingPlayer {
    @Nullable
    Race.Phasing creraces$phasing();
}
