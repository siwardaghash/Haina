
package model;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/**
 * Tests the Factory Method dice implementations.
 */
class DieFactoryMethodTest {

    @Test
    void stepDieCreatorCreatesCorrectDie() {
        DieCreator creator = new StepDieCreator();

        assertTrue(creator.createDie() instanceof StepDie);
        assertEquals(1, creator.roll(new ScriptedRandom().push(0)));
        assertEquals(6, creator.roll(new ScriptedRandom().push(5)));
    }

    @Test
    void boostDieCreatorCreatesCorrectDie() {
        DieCreator creator = new BoostDieCreator();

        assertTrue(creator.createDie() instanceof BoostDie);
        assertEquals(1, creator.roll(new ScriptedRandom().push(0)));
        assertEquals(3, creator.roll(new ScriptedRandom().push(2)));
    }

    @Test
    void ultraBoostDieCreatorCreatesCorrectDie() {
        DieCreator creator = new UltraBoostDieCreator();

        assertTrue(creator.createDie() instanceof UltraBoostDie);
        assertEquals(1, creator.roll(new ScriptedRandom().push(0)));
        assertEquals(6, creator.roll(new ScriptedRandom().push(5)));
    }
}
