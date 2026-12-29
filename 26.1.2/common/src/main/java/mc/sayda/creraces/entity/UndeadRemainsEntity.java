package mc.sayda.creraces.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * Remains of an undead servant, separate from normal Remains. The owner and original entity are in
 * its persistent data (creraces:owner and creraces:stored_entity) for JSON to use.
 */
public class UndeadRemainsEntity extends RemainsEntity {
    public UndeadRemainsEntity(EntityType<? extends UndeadRemainsEntity> type, Level level) {
        super(type, level);
    }
}
