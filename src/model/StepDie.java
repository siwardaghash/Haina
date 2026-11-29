
package model;

import java.util.Random;

/**
 * Standard six-sided die used for movement.
 */
public final class StepDie implements Die {

    @Override
    public int roll(Random random) {
        return random.nextInt(6) + 1;
    }
}
