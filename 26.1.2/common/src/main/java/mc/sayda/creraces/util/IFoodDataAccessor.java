package mc.sayda.creraces.util;

/** Access to food, saturation and exhaustion, implemented by FoodData. */
public interface IFoodDataAccessor {
    int creraces$getFoodLevel();

    void creraces$setFoodLevel(int food);

    float creraces$getSaturation();

    void creraces$setSaturation(float saturation);

    float creraces$getExhaustion();

    void creraces$setExhaustion(float exhaustion);

    /** Scales what was gained since {@code oldFood} and {@code oldSat}. */
    void creraces$applyFoodMultiplier(int oldFood, float oldSat, double multiplier);
}
