package com.magicalworld.mixin.client;

import com.magicalworld.InversionType;
import com.magicalworld.ModConfig;
import com.magicalworld.state.ClientInversionState;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;

/**
 * Improved reflection mixin for new PlayerInput system.
 * Tries getDeclaredField("input"), searches superclass, finds constructor with 7 booleans,
 * and swaps movement fields accordingly.
 */
@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin {

    @Inject(method = "tickMovement", at = @At("HEAD"), require = 0)
    private void magicalworld$preTickMovement(CallbackInfo ci) {
        if (!ModConfig.INVERT_CONTROLS_ON_MIRROR) return;
        InversionType type = ClientInversionState.getCurrent();
        if (type == null || type == InversionType.NONE) return;

        ClientPlayerEntity self = (ClientPlayerEntity) (Object) this;
        try {
            java.lang.reflect.Field inputField = null;
            try {
                inputField = ClientPlayerEntity.class.getDeclaredField("input");
            } catch (NoSuchFieldException e) {
                Class<?> superClass = ClientPlayerEntity.class.getSuperclass();
                while (superClass != null) {
                    try {
                        inputField = superClass.getDeclaredField("input");
                        break;
                    } catch (NoSuchFieldException ex) {
                        superClass = superClass.getSuperclass();
                    }
                }
            }
            if (inputField == null) return;
            inputField.setAccessible(true);
            Object inputObj = inputField.get(self);
            if (inputObj == null) return;

            // Find constructor with 7 booleans explicitly
            java.lang.reflect.Constructor<?> constructor7 = null;
            for (Constructor<?> c : inputObj.getClass().getDeclaredConstructors()) {
                Class<?>[] params = c.getParameterTypes();
                if (params.length == 7) {
                    boolean allBool = true;
                    for (Class<?> p : params) {
                        if (p != boolean.class && p != Boolean.class) {
                            allBool = false;
                            break;
                        }
                    }
                    if (allBool) {
                        constructor7 = c;
                        break;
                    }
                }
            }
            if (constructor7 == null) return;

            // Direct field swap for reliability
            Field leftField = findField(inputObj.getClass(), "left", "leftKey", "leftward");
            Field rightField = findField(inputObj.getClass(), "right", "rightKey", "rightward");
            Field forwardField = findField(inputObj.getClass(), "forward", "up", "forwardKey", "upKey");
            Field backwardField = findField(inputObj.getClass(), "backward", "back", "backKey", "downKey", "down");

            if (leftField != null && rightField != null) {
                leftField.setAccessible(true);
                rightField.setAccessible(true);
                boolean leftVal = leftField.getBoolean(inputObj);
                boolean rightVal = rightField.getBoolean(inputObj);
                if (type == InversionType.MIRROR_X || type == InversionType.TOTAL_REVERSAL) {
                    leftField.setBoolean(inputObj, rightVal);
                    rightField.setBoolean(inputObj, leftVal);
                }
            }

            if (forwardField != null && backwardField != null) {
                forwardField.setAccessible(true);
                backwardField.setAccessible(true);
                boolean forwardVal = forwardField.getBoolean(inputObj);
                boolean backwardVal = backwardField.getBoolean(inputObj);
                if (type == InversionType.MIRROR_Z || type == InversionType.TOTAL_REVERSAL) {
                    forwardField.setBoolean(inputObj, backwardVal);
                    backwardField.setBoolean(inputObj, forwardVal);
                }
            }
        } catch (Exception e) {
            // Ignore reflection errors silently
        }
    }

    private static Field findField(Class<?> clazz, String... names) {
        for (String name : names) {
            try {
                Field f = clazz.getDeclaredField(name);
                return f;
            } catch (NoSuchFieldException e) {
                // continue searching
            }
        }
        return null;
    }
}
