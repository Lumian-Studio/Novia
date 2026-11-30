package xyz.lumian.novia.api.platform.event.index;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import xyz.lumian.novia.api.platform.event.IPlatformEvent;
import xyz.lumian.novia.api.platform.event.wrapper.NativeEvent;



//**********************************************************************************************************************
public final class LivingEntityEvent
{
    //******************************************************************************************************************
    public interface DyingHandler
    {
        /// @param entity The [LivingEntity] that is dying
        /// @param source The [DamageSource] of the death event
        /// @return `true` if the event should process further handlers,
        ///         `false` if it should be cancelled and the entity should not die
        boolean handle(LivingEntity entity, DamageSource source);
    }
    
    public interface TakeDamageHandler
    {
        /// @param entity The [LivingEntity] that is receiving damage
        /// @param source The [DamageSource] of the hurt event
        /// @param amount The amount of damage that the entity is supposed to be tanking
        /// @return `true` if the event should process further handlers,
        ///         `false` if it should be cancelled and the entity should not receive damage
        boolean handle(LivingEntity entity, DamageSource source, float amount);
    }
    
    public interface AfterDamageTakenHandler
    {
        /// @param entity         The [LivingEntity] that is receiving damage
        /// @param source         The [DamageSource] of the hurt event
        /// @param originalDamage The amount of damage that the entity received originally
        /// @param newDamage      The amount of damage that the entity ACTUALLY received
        /// @param blocked        Whether the damage has been blocked (e.g. by a shield)
        void handle(LivingEntity entity, DamageSource source, float originalDamage, float newDamage, boolean blocked);
    }
    
    //******************************************************************************************************************
    /// Triggered before a [LivingEntity] dies.
    /// This event can be cancelled, upon which it will be spared for the current tick. However, it will still die next
    /// tick, unless counter-measures are taken.
    public static final IPlatformEvent<DyingHandler> DYING = NativeEvent.LIVING_ENTITY_DYING;
    
    /// Triggered before a [LivingEntity] receives damage.
    /// This even can be cancelled, upon which it will not receive damage.
    public static final IPlatformEvent<TakeDamageHandler> TAKE_DAMAGE = NativeEvent.LIVING_TAKE_DAMAGE;
    
    /// Triggered right after a [LivingEntity] received damage.
    public static final IPlatformEvent<AfterDamageTakenHandler> AFTER_DAMAGE_TAKEN = NativeEvent.LIVING_AFTER_DAMAGE;
    
    //******************************************************************************************************************
    private LivingEntityEvent() {}
}
