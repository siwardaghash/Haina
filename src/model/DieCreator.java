
package model;

import java.util.Random;

/**
 * Abstract Creator in the Factory Method design pattern.
 *
 * Concrete creators decide which Die implementation to create.
 */
public abstract class DieCreator {

    /**
     * Factory Method: subclasses determine the concrete Die.
     */
    protected abstract Die createDie();

    /**
     * Rolls the die created by the concrete creator.
     */
    public final int roll(Random random) {
        return createDie().roll(random);
    }
}
