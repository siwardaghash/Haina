
package model;

import java.util.Random;

/**
 * Six-sided bonus die used for UltraBoost rolls.
 */
public final class UltraBoostDie implements Die {

    @Override
    public int roll(Random random) {
        return random.nextInt(6) + 1;
    }
}
