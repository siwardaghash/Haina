
package model;

/**
 * Concrete Creator for the Boost Die.
 */
public final class BoostDieCreator extends DieCreator {

    @Override
    protected Die createDie() {
        return new BoostDie();
    }
}
