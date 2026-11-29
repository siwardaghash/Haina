
package model;

/**
 * Concrete Creator for the UltraBoost Die.
 */
public final class UltraBoostDieCreator extends DieCreator {

    @Override
    protected Die createDie() {
        return new UltraBoostDie();
    }
}
