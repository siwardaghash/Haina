
package model;

import java.util.Random;

/**
 * Three-sided boost die used in Medium difficulty.
 */
public final class BoostDie implements Die {

    @Override
    public int roll(Random random) {
        return random.nextInt(3) + 1;
    }
}
